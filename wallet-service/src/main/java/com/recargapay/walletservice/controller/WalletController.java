package com.recargapay.walletservice.controller;

import com.recargapay.walletservice.dto.*;
import com.recargapay.walletservice.service.WalletService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for wallet operations.
 * 
 * This controller exposes the wallet service functionality through a RESTful API.
 * All endpoints follow REST best practices, using appropriate HTTP methods and
 * status codes.
 * 
 * API Endpoints:
 * 
 * POST   /api/v1/wallets                      - Create a new wallet
 * GET    /api/v1/wallets/{walletId}           - Get wallet details
 * GET    /api/v1/wallets/{walletId}/balance   - Get current or historical balance
 * POST   /api/v1/wallets/{walletId}/deposits  - Deposit funds
 * POST   /api/v1/wallets/{walletId}/withdrawals - Withdraw funds
 * GET    /api/v1/wallets/{walletId}/transactions - Get transaction history
 * POST   /api/v1/transfers                    - Transfer funds between wallets
 */
@RestController
@RequestMapping("/api/v1")
public class WalletController {

    private static final Logger logger = LoggerFactory.getLogger(WalletController.class);

    private final WalletService walletService;

    /**
     * Constructs a new WalletController with the required dependencies.
     * 
     * @param walletService the wallet service for business logic
     */
    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    /**
     * Creates a new wallet for a user.
     * 
     * @param request the wallet creation request containing the user ID
     * @return the created wallet with HTTP 201 Created status
     */
    @PostMapping("/wallets")
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        logger.info("Received request to create wallet for user: {}", request.getUserId());
        WalletResponse response = walletService.createWallet(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieves a wallet by its ID.
     * 
     * @param walletId the wallet's unique identifier
     * @return the wallet details with current balance
     */
    @GetMapping("/wallets/{walletId}")
    public ResponseEntity<WalletResponse> getWallet(@PathVariable UUID walletId) {
        logger.debug("Received request to get wallet: {}", walletId);
        WalletResponse response = walletService.getWallet(walletId);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves the balance of a wallet.
     * 
     * If the 'at' query parameter is provided, returns the historical balance
     * at that specific point in time. Otherwise, returns the current balance.
     * 
     * @param walletId the wallet's unique identifier
     * @param at optional timestamp for historical balance query (ISO-8601 format)
     * @return the balance (current or historical)
     */
    @GetMapping("/wallets/{walletId}/balance")
    public ResponseEntity<BalanceResponse> getBalance(
            @PathVariable UUID walletId,
            @RequestParam(required = false) Instant at) {
        
        if (at != null) {
            logger.debug("Received request for historical balance of wallet {} at {}", walletId, at);
            BalanceResponse response = walletService.getHistoricalBalance(walletId, at);
            return ResponseEntity.ok(response);
        } else {
            logger.debug("Received request for current balance of wallet: {}", walletId);
            BalanceResponse response = walletService.getBalance(walletId);
            return ResponseEntity.ok(response);
        }
    }

    /**
     * Deposits funds into a wallet.
     * 
     * @param walletId the wallet's unique identifier
     * @param request the deposit request containing the amount
     * @return the transaction details with the new balance
     */
    @PostMapping("/wallets/{walletId}/deposits")
    public ResponseEntity<TransactionResponse> deposit(
            @PathVariable UUID walletId,
            @Valid @RequestBody DepositRequest request) {
        
        logger.info("Received deposit request for wallet {}: amount={}", walletId, request.getAmount());
        TransactionResponse response = walletService.deposit(walletId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Withdraws funds from a wallet.
     * 
     * @param walletId the wallet's unique identifier
     * @param request the withdrawal request containing the amount
     * @return the transaction details with the new balance
     */
    @PostMapping("/wallets/{walletId}/withdrawals")
    public ResponseEntity<TransactionResponse> withdraw(
            @PathVariable UUID walletId,
            @Valid @RequestBody WithdrawRequest request) {
        
        logger.info("Received withdrawal request for wallet {}: amount={}", walletId, request.getAmount());
        TransactionResponse response = walletService.withdraw(walletId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves the transaction history for a wallet.
     * 
     * @param walletId the wallet's unique identifier
     * @return list of all transactions for the wallet
     */
    @GetMapping("/wallets/{walletId}/transactions")
    public ResponseEntity<List<TransactionResponse>> getTransactionHistory(@PathVariable UUID walletId) {
        logger.debug("Received request for transaction history of wallet: {}", walletId);
        List<TransactionResponse> response = walletService.getTransactionHistory(walletId);
        return ResponseEntity.ok(response);
    }

    /**
     * Transfers funds between two wallets.
     * 
     * @param request the transfer request containing source, destination, and amount
     * @return the transfer details including both wallets' new balances
     */
    @PostMapping("/transfers")
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
        logger.info("Received transfer request: from={}, to={}, amount={}", 
                request.getFromWalletId(), request.getToWalletId(), request.getAmount());
        TransferResponse response = walletService.transfer(request);
        return ResponseEntity.ok(response);
    }
}
