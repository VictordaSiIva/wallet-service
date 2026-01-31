package com.recargapay.walletservice.exception;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Exception thrown when a wallet has insufficient funds for an operation.
 * 
 * This exception is thrown when attempting to withdraw or transfer an amount
 * that exceeds the available balance in the wallet. It includes details about
 * the attempted amount and current balance for debugging and user feedback.
 */
public class InsufficientFundsException extends RuntimeException {

    private final UUID walletId;
    private final BigDecimal requestedAmount;
    private final BigDecimal availableBalance;

    /**
     * Constructs a new InsufficientFundsException with full details.
     * 
     * @param walletId the ID of the wallet with insufficient funds
     * @param requestedAmount the amount that was requested
     * @param availableBalance the current available balance
     */
    public InsufficientFundsException(UUID walletId, BigDecimal requestedAmount, BigDecimal availableBalance) {
        super(String.format(
                "Insufficient funds in wallet %s: requested %.4f but only %.4f available",
                walletId, requestedAmount, availableBalance));
        this.walletId = walletId;
        this.requestedAmount = requestedAmount;
        this.availableBalance = availableBalance;
    }

    /**
     * Returns the ID of the wallet with insufficient funds.
     * 
     * @return the wallet ID
     */
    public UUID getWalletId() {
        return walletId;
    }

    /**
     * Returns the amount that was requested.
     * 
     * @return the requested amount
     */
    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    /**
     * Returns the available balance at the time of the exception.
     * 
     * @return the available balance
     */
    public BigDecimal getAvailableBalance() {
        return availableBalance;
    }
}
