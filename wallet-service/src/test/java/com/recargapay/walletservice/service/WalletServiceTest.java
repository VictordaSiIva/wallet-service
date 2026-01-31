package com.recargapay.walletservice.service;

import com.recargapay.walletservice.dto.*;
import com.recargapay.walletservice.exception.*;
import com.recargapay.walletservice.model.Transaction;
import com.recargapay.walletservice.model.TransactionType;
import com.recargapay.walletservice.model.Wallet;
import com.recargapay.walletservice.repository.TransactionRepository;
import com.recargapay.walletservice.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for WalletService.
 * 
 * These tests verify the business logic of the wallet service in isolation,
 * using mocks for repository dependencies. Each test case focuses on a
 * specific scenario and validates both the expected behavior and edge cases.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private WalletService walletService;

    private UUID walletId;
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        walletId = UUID.randomUUID();
        wallet = new Wallet("user-123");
        wallet.setId(walletId);
        wallet.setCreatedAt(Instant.now());
        wallet.setUpdatedAt(Instant.now());
    }

    @Nested
    @DisplayName("Create Wallet Tests")
    class CreateWalletTests {

        @Test
        @DisplayName("Should create wallet successfully for new user")
        void shouldCreateWalletSuccessfully() {
            // Arrange
            CreateWalletRequest request = new CreateWalletRequest("user-123");
            when(walletRepository.existsByUserId("user-123")).thenReturn(false);
            when(walletRepository.save(any(Wallet.class))).thenReturn(wallet);

            // Act
            WalletResponse response = walletService.createWallet(request);

            // Assert
            assertNotNull(response);
            assertEquals(walletId, response.getId());
            assertEquals("user-123", response.getUserId());
            assertEquals(BigDecimal.ZERO, response.getBalance());
            verify(walletRepository).save(any(Wallet.class));
        }

        @Test
        @DisplayName("Should throw DuplicateWalletException when wallet already exists")
        void shouldThrowDuplicateWalletException() {
            // Arrange
            CreateWalletRequest request = new CreateWalletRequest("user-123");
            when(walletRepository.existsByUserId("user-123")).thenReturn(true);

            // Act & Assert
            DuplicateWalletException exception = assertThrows(
                    DuplicateWalletException.class,
                    () -> walletService.createWallet(request)
            );
            assertEquals("user-123", exception.getUserId());
            verify(walletRepository, never()).save(any(Wallet.class));
        }
    }

    @Nested
    @DisplayName("Get Balance Tests")
    class GetBalanceTests {

        @Test
        @DisplayName("Should return current balance successfully")
        void shouldReturnCurrentBalance() {
            // Arrange
            BigDecimal expectedBalance = new BigDecimal("100.00");
            when(walletRepository.existsById(walletId)).thenReturn(true);
            when(transactionRepository.calculateBalance(walletId)).thenReturn(expectedBalance);

            // Act
            BalanceResponse response = walletService.getBalance(walletId);

            // Assert
            assertNotNull(response);
            assertEquals(walletId, response.getWalletId());
            assertEquals(expectedBalance, response.getBalance());
            assertFalse(response.isHistorical());
        }

        @Test
        @DisplayName("Should return historical balance at specific timestamp")
        void shouldReturnHistoricalBalance() {
            // Arrange
            BigDecimal expectedBalance = new BigDecimal("75.00");
            Instant timestamp = Instant.parse("2026-01-15T10:00:00Z");
            when(walletRepository.existsById(walletId)).thenReturn(true);
            when(transactionRepository.calculateBalanceAtTimestamp(walletId, timestamp))
                    .thenReturn(expectedBalance);

            // Act
            BalanceResponse response = walletService.getHistoricalBalance(walletId, timestamp);

            // Assert
            assertNotNull(response);
            assertEquals(walletId, response.getWalletId());
            assertEquals(expectedBalance, response.getBalance());
            assertTrue(response.isHistorical());
            assertEquals(timestamp, response.getAsOf());
        }

        @Test
        @DisplayName("Should throw WalletNotFoundException when wallet does not exist")
        void shouldThrowWalletNotFoundException() {
            // Arrange
            when(walletRepository.existsById(walletId)).thenReturn(false);

            // Act & Assert
            WalletNotFoundException exception = assertThrows(
                    WalletNotFoundException.class,
                    () -> walletService.getBalance(walletId)
            );
            assertEquals(walletId, exception.getWalletId());
        }
    }

    @Nested
    @DisplayName("Deposit Tests")
    class DepositTests {

        @Test
        @DisplayName("Should deposit funds successfully")
        void shouldDepositSuccessfully() {
            // Arrange
            BigDecimal depositAmount = new BigDecimal("50.00");
            BigDecimal currentBalance = new BigDecimal("100.00");
            BigDecimal expectedNewBalance = new BigDecimal("150.00");
            
            DepositRequest request = new DepositRequest(depositAmount);
            
            when(walletRepository.findByIdWithLock(walletId)).thenReturn(Optional.of(wallet));
            when(transactionRepository.calculateBalance(walletId)).thenReturn(currentBalance);
            when(transactionRepository.existsByReferenceId(any())).thenReturn(false);
            
            Transaction savedTransaction = createTransaction(wallet, depositAmount, 
                    TransactionType.DEPOSIT, expectedNewBalance);
            when(transactionRepository.save(any(Transaction.class))).thenReturn(savedTransaction);

            // Act
            TransactionResponse response = walletService.deposit(walletId, request);

            // Assert
            assertNotNull(response);
            assertEquals(TransactionType.DEPOSIT, response.getType());
            assertEquals(depositAmount, response.getAmount());
            assertEquals(expectedNewBalance, response.getBalanceAfter());
            
            ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository).save(transactionCaptor.capture());
            Transaction capturedTransaction = transactionCaptor.getValue();
            assertEquals(depositAmount, capturedTransaction.getAmount());
            assertEquals(TransactionType.DEPOSIT, capturedTransaction.getType());
        }

        @Test
        @DisplayName("Should throw InvalidAmountException for zero amount")
        void shouldThrowInvalidAmountExceptionForZeroAmount() {
            // Arrange
            DepositRequest request = new DepositRequest(BigDecimal.ZERO);

            // Act & Assert
            InvalidAmountException exception = assertThrows(
                    InvalidAmountException.class,
                    () -> walletService.deposit(walletId, request)
            );
            assertEquals(BigDecimal.ZERO, exception.getAmount());
        }

        @Test
        @DisplayName("Should throw InvalidAmountException for negative amount")
        void shouldThrowInvalidAmountExceptionForNegativeAmount() {
            // Arrange
            DepositRequest request = new DepositRequest(new BigDecimal("-10.00"));

            // Act & Assert
            assertThrows(InvalidAmountException.class, 
                    () -> walletService.deposit(walletId, request));
        }

        @Test
        @DisplayName("Should throw DuplicateTransactionException for duplicate reference ID")
        void shouldThrowDuplicateTransactionException() {
            // Arrange
            DepositRequest request = new DepositRequest(new BigDecimal("50.00"), "ref-123");
            when(transactionRepository.existsByReferenceId("ref-123")).thenReturn(true);

            // Act & Assert
            DuplicateTransactionException exception = assertThrows(
                    DuplicateTransactionException.class,
                    () -> walletService.deposit(walletId, request)
            );
            assertEquals("ref-123", exception.getReferenceId());
        }
    }

    @Nested
    @DisplayName("Withdrawal Tests")
    class WithdrawalTests {

        @Test
        @DisplayName("Should withdraw funds successfully")
        void shouldWithdrawSuccessfully() {
            // Arrange
            BigDecimal withdrawAmount = new BigDecimal("30.00");
            BigDecimal currentBalance = new BigDecimal("100.00");
            BigDecimal expectedNewBalance = new BigDecimal("70.00");
            
            WithdrawRequest request = new WithdrawRequest(withdrawAmount);
            
            when(walletRepository.findByIdWithLock(walletId)).thenReturn(Optional.of(wallet));
            when(transactionRepository.calculateBalance(walletId)).thenReturn(currentBalance);
            
            Transaction savedTransaction = createTransaction(wallet, withdrawAmount.negate(), 
                    TransactionType.WITHDRAWAL, expectedNewBalance);
            when(transactionRepository.save(any(Transaction.class))).thenReturn(savedTransaction);

            // Act
            TransactionResponse response = walletService.withdraw(walletId, request);

            // Assert
            assertNotNull(response);
            assertEquals(TransactionType.WITHDRAWAL, response.getType());
            assertEquals(withdrawAmount.negate(), response.getAmount());
            assertEquals(expectedNewBalance, response.getBalanceAfter());
        }

        @Test
        @DisplayName("Should throw InsufficientFundsException when balance is insufficient")
        void shouldThrowInsufficientFundsException() {
            // Arrange
            BigDecimal withdrawAmount = new BigDecimal("150.00");
            BigDecimal currentBalance = new BigDecimal("100.00");
            
            WithdrawRequest request = new WithdrawRequest(withdrawAmount);
            
            when(walletRepository.findByIdWithLock(walletId)).thenReturn(Optional.of(wallet));
            when(transactionRepository.calculateBalance(walletId)).thenReturn(currentBalance);

            // Act & Assert
            InsufficientFundsException exception = assertThrows(
                    InsufficientFundsException.class,
                    () -> walletService.withdraw(walletId, request)
            );
            assertEquals(walletId, exception.getWalletId());
            assertEquals(withdrawAmount, exception.getRequestedAmount());
            assertEquals(currentBalance, exception.getAvailableBalance());
        }

        @Test
        @DisplayName("Should allow withdrawal of exact balance")
        void shouldAllowWithdrawalOfExactBalance() {
            // Arrange
            BigDecimal withdrawAmount = new BigDecimal("100.00");
            BigDecimal currentBalance = new BigDecimal("100.00");
            
            WithdrawRequest request = new WithdrawRequest(withdrawAmount);
            
            when(walletRepository.findByIdWithLock(walletId)).thenReturn(Optional.of(wallet));
            when(transactionRepository.calculateBalance(walletId)).thenReturn(currentBalance);
            
            Transaction savedTransaction = createTransaction(wallet, withdrawAmount.negate(), 
                    TransactionType.WITHDRAWAL, BigDecimal.ZERO);
            when(transactionRepository.save(any(Transaction.class))).thenReturn(savedTransaction);

            // Act
            TransactionResponse response = walletService.withdraw(walletId, request);

            // Assert
            assertNotNull(response);
            assertEquals(BigDecimal.ZERO, response.getBalanceAfter());
        }
    }

    @Nested
    @DisplayName("Transfer Tests")
    class TransferTests {

        private UUID toWalletId;
        private Wallet toWallet;

        @BeforeEach
        void setUpTransfer() {
            toWalletId = UUID.randomUUID();
            toWallet = new Wallet("user-456");
            toWallet.setId(toWalletId);
            toWallet.setCreatedAt(Instant.now());
            toWallet.setUpdatedAt(Instant.now());
        }

        @Test
        @DisplayName("Should transfer funds successfully between wallets")
        void shouldTransferSuccessfully() {
            // Arrange
            BigDecimal transferAmount = new BigDecimal("25.00");
            BigDecimal fromBalance = new BigDecimal("100.00");
            BigDecimal toBalance = new BigDecimal("50.00");
            
            TransferRequest request = new TransferRequest(walletId, toWalletId, transferAmount);
            
            // Determine lock order
            UUID firstId = walletId.compareTo(toWalletId) < 0 ? walletId : toWalletId;
            UUID secondId = walletId.compareTo(toWalletId) < 0 ? toWalletId : walletId;
            Wallet firstWallet = firstId.equals(walletId) ? wallet : toWallet;
            Wallet secondWallet = secondId.equals(walletId) ? wallet : toWallet;
            
            when(walletRepository.findByIdWithLock(firstId)).thenReturn(Optional.of(firstWallet));
            when(walletRepository.findByIdWithLock(secondId)).thenReturn(Optional.of(secondWallet));
            when(transactionRepository.calculateBalance(walletId)).thenReturn(fromBalance);
            when(transactionRepository.calculateBalance(toWalletId)).thenReturn(toBalance);
            
            Transaction outTransaction = createTransaction(wallet, transferAmount.negate(), 
                    TransactionType.TRANSFER_OUT, fromBalance.subtract(transferAmount));
            Transaction inTransaction = createTransaction(toWallet, transferAmount, 
                    TransactionType.TRANSFER_IN, toBalance.add(transferAmount));
            
            when(transactionRepository.save(any(Transaction.class)))
                    .thenReturn(outTransaction)
                    .thenReturn(inTransaction)
                    .thenReturn(outTransaction);

            // Act
            TransferResponse response = walletService.transfer(request);

            // Assert
            assertNotNull(response);
            assertEquals(walletId, response.getFromWalletId());
            assertEquals(toWalletId, response.getToWalletId());
            assertEquals(transferAmount, response.getAmount());
            assertEquals(new BigDecimal("75.00"), response.getFromWalletBalanceAfter());
            assertEquals(new BigDecimal("75.00"), response.getToWalletBalanceAfter());
            
            verify(transactionRepository, times(3)).save(any(Transaction.class));
        }

        @Test
        @DisplayName("Should throw SameWalletTransferException when transferring to same wallet")
        void shouldThrowSameWalletTransferException() {
            // Arrange
            TransferRequest request = new TransferRequest(walletId, walletId, new BigDecimal("25.00"));

            // Act & Assert
            SameWalletTransferException exception = assertThrows(
                    SameWalletTransferException.class,
                    () -> walletService.transfer(request)
            );
            assertEquals(walletId, exception.getWalletId());
        }

        @Test
        @DisplayName("Should throw InsufficientFundsException when source wallet has insufficient funds")
        void shouldThrowInsufficientFundsForTransfer() {
            // Arrange
            BigDecimal transferAmount = new BigDecimal("200.00");
            BigDecimal fromBalance = new BigDecimal("100.00");
            
            TransferRequest request = new TransferRequest(walletId, toWalletId, transferAmount);
            
            UUID firstId = walletId.compareTo(toWalletId) < 0 ? walletId : toWalletId;
            UUID secondId = walletId.compareTo(toWalletId) < 0 ? toWalletId : walletId;
            Wallet firstWallet = firstId.equals(walletId) ? wallet : toWallet;
            Wallet secondWallet = secondId.equals(walletId) ? wallet : toWallet;
            
            when(walletRepository.findByIdWithLock(firstId)).thenReturn(Optional.of(firstWallet));
            when(walletRepository.findByIdWithLock(secondId)).thenReturn(Optional.of(secondWallet));
            when(transactionRepository.calculateBalance(walletId)).thenReturn(fromBalance);

            // Act & Assert
            InsufficientFundsException exception = assertThrows(
                    InsufficientFundsException.class,
                    () -> walletService.transfer(request)
            );
            assertEquals(walletId, exception.getWalletId());
        }

        @Test
        @DisplayName("Should throw WalletNotFoundException when source wallet does not exist")
        void shouldThrowWalletNotFoundForSourceWallet() {
            // Arrange
            TransferRequest request = new TransferRequest(walletId, toWalletId, new BigDecimal("25.00"));
            
            UUID firstId = walletId.compareTo(toWalletId) < 0 ? walletId : toWalletId;
            
            when(walletRepository.findByIdWithLock(firstId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(WalletNotFoundException.class, () -> walletService.transfer(request));
        }
    }

    /**
     * Helper method to create a transaction for testing.
     */
    private Transaction createTransaction(Wallet wallet, BigDecimal amount, 
                                          TransactionType type, BigDecimal balanceAfter) {
        Transaction transaction = new Transaction();
        transaction.setId(UUID.randomUUID());
        transaction.setWallet(wallet);
        transaction.setAmount(amount);
        transaction.setType(type);
        transaction.setBalanceAfter(balanceAfter);
        transaction.setReferenceId(UUID.randomUUID().toString());
        transaction.setTimestamp(Instant.now());
        return transaction;
    }
}
