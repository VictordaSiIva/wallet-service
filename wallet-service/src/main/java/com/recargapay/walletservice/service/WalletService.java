package com.recargapay.walletservice.service;

import com.recargapay.walletservice.dto.*;
import com.recargapay.walletservice.exception.*;
import com.recargapay.walletservice.model.Transaction;
import com.recargapay.walletservice.model.TransactionType;
import com.recargapay.walletservice.model.Wallet;
import com.recargapay.walletservice.repository.TransactionRepository;
import com.recargapay.walletservice.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service layer for wallet operations.
 * 
 * This service implements the core business logic for the wallet system,
 * including wallet creation, deposits, withdrawals, transfers, and balance
 * queries. All monetary operations are executed within database transactions
 * to ensure ACID compliance.
 * 
 * Key design decisions:
 * 
 * 1. Pessimistic Locking: All balance-modifying operations acquire a pessimistic
 *    write lock on the wallet row to prevent concurrent modifications. This ensures
 *    that operations like withdrawals cannot result in negative balances due to
 *    race conditions.
 * 
 * 2. Event Sourcing for Balance: The balance is not stored as a mutable field.
 *    Instead, it is calculated by summing all transactions. This provides a
 *    complete audit trail and enables historical balance queries.
 * 
 * 3. Idempotency: Operations accept an optional reference ID. If a transaction
 *    with the same reference ID already exists, a DuplicateTransactionException
 *    is thrown, preventing duplicate processing of the same request.
 * 
 * 4. Ordered Locking for Transfers: When transferring between two wallets,
 *    locks are acquired in a consistent order (by wallet ID) to prevent deadlocks.
 */
@Service
public class WalletService {

    private static final Logger logger = LoggerFactory.getLogger(WalletService.class);

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    /**
     * Constructs a new WalletService with the required dependencies.
     * 
     * @param walletRepository repository for wallet operations
     * @param transactionRepository repository for transaction operations
     */
    public WalletService(WalletRepository walletRepository, TransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    /**
     * Creates a new wallet for the specified user.
     * 
     * Each user can have only one wallet. Attempting to create a second wallet
     * for the same user will result in a DuplicateWalletException.
     * 
     * @param request the wallet creation request containing the user ID
     * @return the created wallet with initial zero balance
     * @throws DuplicateWalletException if a wallet already exists for this user
     */
    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        logger.info("Creating wallet for user: {}", request.getUserId());

        if (walletRepository.existsByUserId(request.getUserId())) {
            throw new DuplicateWalletException(request.getUserId());
        }

        Wallet wallet = new Wallet(request.getUserId());
        wallet = walletRepository.save(wallet);

        logger.info("Wallet created successfully: {}", wallet.getId());
        return WalletResponse.fromEntity(wallet, BigDecimal.ZERO);
    }

    /**
     * Retrieves a wallet by its ID.
     * 
     * @param walletId the wallet's unique identifier
     * @return the wallet with its current balance
     * @throws WalletNotFoundException if the wallet does not exist
     */
    @Transactional(readOnly = true)
    public WalletResponse getWallet(UUID walletId) {
        logger.debug("Retrieving wallet: {}", walletId);

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        BigDecimal balance = transactionRepository.calculateBalance(walletId);
        return WalletResponse.fromEntity(wallet, balance);
    }

    /**
     * Retrieves the current balance of a wallet.
     * 
     * @param walletId the wallet's unique identifier
     * @return the current balance
     * @throws WalletNotFoundException if the wallet does not exist
     */
    @Transactional(readOnly = true)
    public BalanceResponse getBalance(UUID walletId) {
        logger.debug("Getting balance for wallet: {}", walletId);

        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException(walletId);
        }

        BigDecimal balance = transactionRepository.calculateBalance(walletId);
        return BalanceResponse.current(walletId, balance);
    }

    /**
     * Retrieves the balance of a wallet at a specific point in time.
     * 
     * This method calculates the balance by summing all transactions that
     * occurred at or before the specified timestamp.
     * 
     * @param walletId the wallet's unique identifier
     * @param timestamp the point in time for which to calculate the balance
     * @return the historical balance
     * @throws WalletNotFoundException if the wallet does not exist
     */
    @Transactional(readOnly = true)
    public BalanceResponse getHistoricalBalance(UUID walletId, Instant timestamp) {
        logger.debug("Getting historical balance for wallet {} at {}", walletId, timestamp);

        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException(walletId);
        }

        BigDecimal balance = transactionRepository.calculateBalanceAtTimestamp(walletId, timestamp);
        return BalanceResponse.historical(walletId, balance, timestamp);
    }

    /**
     * Deposits funds into a wallet.
     * 
     * This operation acquires a pessimistic lock on the wallet to ensure
     * thread-safe balance updates. The deposit is recorded as a transaction
     * with a positive amount.
     * 
     * @param walletId the wallet's unique identifier
     * @param request the deposit request containing the amount
     * @return the transaction details including the new balance
     * @throws WalletNotFoundException if the wallet does not exist
     * @throws InvalidAmountException if the amount is not positive
     * @throws DuplicateTransactionException if a transaction with the same reference ID exists
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public TransactionResponse deposit(UUID walletId, DepositRequest request) {
        logger.info("Processing deposit of {} to wallet {}", request.getAmount(), walletId);

        validateAmount(request.getAmount());
        String referenceId = generateOrValidateReferenceId(request.getReferenceId());

        // Acquire lock on wallet
        Wallet wallet = walletRepository.findByIdWithLock(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        // Calculate current balance and new balance
        BigDecimal currentBalance = transactionRepository.calculateBalance(walletId);
        BigDecimal newBalance = currentBalance.add(request.getAmount());

        // Create and save transaction
        Transaction transaction = new Transaction(
                wallet,
                request.getAmount(),
                TransactionType.DEPOSIT,
                newBalance,
                referenceId,
                request.getDescription()
        );
        transaction = transactionRepository.save(transaction);

        logger.info("Deposit completed. Transaction ID: {}, New balance: {}", 
                transaction.getId(), newBalance);
        return TransactionResponse.fromEntity(transaction);
    }

    /**
     * Withdraws funds from a wallet.
     * 
     * This operation acquires a pessimistic lock on the wallet to ensure
     * thread-safe balance updates. The withdrawal is recorded as a transaction
     * with a negative amount.
     * 
     * @param walletId the wallet's unique identifier
     * @param request the withdrawal request containing the amount
     * @return the transaction details including the new balance
     * @throws WalletNotFoundException if the wallet does not exist
     * @throws InvalidAmountException if the amount is not positive
     * @throws InsufficientFundsException if the wallet has insufficient funds
     * @throws DuplicateTransactionException if a transaction with the same reference ID exists
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public TransactionResponse withdraw(UUID walletId, WithdrawRequest request) {
        logger.info("Processing withdrawal of {} from wallet {}", request.getAmount(), walletId);

        validateAmount(request.getAmount());
        String referenceId = generateOrValidateReferenceId(request.getReferenceId());

        // Acquire lock on wallet
        Wallet wallet = walletRepository.findByIdWithLock(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        // Calculate current balance and validate sufficient funds
        BigDecimal currentBalance = transactionRepository.calculateBalance(walletId);
        if (currentBalance.compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException(walletId, request.getAmount(), currentBalance);
        }

        BigDecimal newBalance = currentBalance.subtract(request.getAmount());

        // Create and save transaction (negative amount for withdrawal)
        Transaction transaction = new Transaction(
                wallet,
                request.getAmount().negate(),
                TransactionType.WITHDRAWAL,
                newBalance,
                referenceId,
                request.getDescription()
        );
        transaction = transactionRepository.save(transaction);

        logger.info("Withdrawal completed. Transaction ID: {}, New balance: {}", 
                transaction.getId(), newBalance);
        return TransactionResponse.fromEntity(transaction);
    }

    /**
     * Transfers funds between two wallets.
     * 
     * This operation is atomic: either both the debit from the source wallet
     * and the credit to the destination wallet succeed, or neither does.
     * 
     * To prevent deadlocks, locks are acquired in a consistent order based
     * on wallet IDs (lower ID first).
     * 
     * @param request the transfer request containing source, destination, and amount
     * @return the transfer details including both wallets' new balances
     * @throws WalletNotFoundException if either wallet does not exist
     * @throws InvalidAmountException if the amount is not positive
     * @throws InsufficientFundsException if the source wallet has insufficient funds
     * @throws SameWalletTransferException if source and destination are the same
     * @throws DuplicateTransactionException if a transaction with the same reference ID exists
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public TransferResponse transfer(TransferRequest request) {
        logger.info("Processing transfer of {} from wallet {} to wallet {}", 
                request.getAmount(), request.getFromWalletId(), request.getToWalletId());

        validateAmount(request.getAmount());

        // Validate that source and destination are different
        if (request.getFromWalletId().equals(request.getToWalletId())) {
            throw new SameWalletTransferException(request.getFromWalletId());
        }

        String referenceId = generateOrValidateReferenceId(request.getReferenceId());

        // Acquire locks in consistent order to prevent deadlocks
        // Lock the wallet with the smaller UUID first
        UUID firstLockId, secondLockId;
        if (request.getFromWalletId().compareTo(request.getToWalletId()) < 0) {
            firstLockId = request.getFromWalletId();
            secondLockId = request.getToWalletId();
        } else {
            firstLockId = request.getToWalletId();
            secondLockId = request.getFromWalletId();
        }

        Wallet firstWallet = walletRepository.findByIdWithLock(firstLockId)
                .orElseThrow(() -> new WalletNotFoundException(firstLockId));
        Wallet secondWallet = walletRepository.findByIdWithLock(secondLockId)
                .orElseThrow(() -> new WalletNotFoundException(secondLockId));

        // Determine which is source and which is destination
        Wallet fromWallet = request.getFromWalletId().equals(firstLockId) ? firstWallet : secondWallet;
        Wallet toWallet = request.getToWalletId().equals(firstLockId) ? firstWallet : secondWallet;

        // Validate sufficient funds in source wallet
        BigDecimal fromBalance = transactionRepository.calculateBalance(fromWallet.getId());
        if (fromBalance.compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException(fromWallet.getId(), request.getAmount(), fromBalance);
        }

        // Calculate new balances
        BigDecimal newFromBalance = fromBalance.subtract(request.getAmount());
        BigDecimal toBalance = transactionRepository.calculateBalance(toWallet.getId());
        BigDecimal newToBalance = toBalance.add(request.getAmount());

        // Create outgoing transaction (debit)
        Transaction outTransaction = new Transaction(
                fromWallet,
                request.getAmount().negate(),
                TransactionType.TRANSFER_OUT,
                newFromBalance,
                referenceId + "-OUT",
                request.getDescription()
        );
        outTransaction = transactionRepository.save(outTransaction);

        // Create incoming transaction (credit)
        Transaction inTransaction = new Transaction(
                toWallet,
                request.getAmount(),
                TransactionType.TRANSFER_IN,
                newToBalance,
                referenceId + "-IN",
                request.getDescription()
        );
        inTransaction.setRelatedTransactionId(outTransaction.getId());
        inTransaction = transactionRepository.save(inTransaction);

        // Link the outgoing transaction to the incoming one
        outTransaction.setRelatedTransactionId(inTransaction.getId());
        transactionRepository.save(outTransaction);

        logger.info("Transfer completed. From wallet {} (new balance: {}), To wallet {} (new balance: {})",
                fromWallet.getId(), newFromBalance, toWallet.getId(), newToBalance);

        return new TransferResponse(
                outTransaction.getId(),
                fromWallet.getId(),
                toWallet.getId(),
                request.getAmount(),
                newFromBalance,
                newToBalance,
                referenceId,
                outTransaction.getTimestamp()
        );
    }

    /**
     * Retrieves the transaction history for a wallet.
     * 
     * @param walletId the wallet's unique identifier
     * @return list of all transactions for the wallet, ordered by timestamp descending
     * @throws WalletNotFoundException if the wallet does not exist
     */
    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionHistory(UUID walletId) {
        logger.debug("Getting transaction history for wallet: {}", walletId);

        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException(walletId);
        }

        return transactionRepository.findByWalletIdOrderByTimestampDesc(walletId)
                .stream()
                .map(TransactionResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Validates that the amount is positive.
     * 
     * @param amount the amount to validate
     * @throws InvalidAmountException if the amount is null, zero, or negative
     */
    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(amount);
        }
    }

    /**
     * Generates a unique reference ID or validates that the provided one is not a duplicate.
     * 
     * @param referenceId the provided reference ID, or null to generate one
     * @return the reference ID to use
     * @throws DuplicateTransactionException if the provided reference ID already exists
     */
    private String generateOrValidateReferenceId(String referenceId) {
        if (referenceId == null || referenceId.isBlank()) {
            return UUID.randomUUID().toString();
        }

        if (transactionRepository.existsByReferenceId(referenceId)) {
            throw new DuplicateTransactionException(referenceId);
        }

        return referenceId;
    }
}
