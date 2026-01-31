package com.recargapay.walletservice.exception;

import java.math.BigDecimal;

/**
 * Exception thrown when an invalid amount is provided for a financial operation.
 * 
 * This exception is thrown when the amount is null, negative, or zero
 * for operations that require a positive amount (deposits, withdrawals, transfers).
 */
public class InvalidAmountException extends RuntimeException {

    private final BigDecimal amount;

    /**
     * Constructs a new InvalidAmountException with the invalid amount.
     * 
     * @param amount the invalid amount that was provided
     */
    public InvalidAmountException(BigDecimal amount) {
        super(String.format("Invalid amount: %s. Amount must be positive.", amount));
        this.amount = amount;
    }

    /**
     * Constructs a new InvalidAmountException with a custom message.
     * 
     * @param message the detail message
     * @param amount the invalid amount
     */
    public InvalidAmountException(String message, BigDecimal amount) {
        super(message);
        this.amount = amount;
    }

    /**
     * Returns the invalid amount that caused the exception.
     * 
     * @return the invalid amount
     */
    public BigDecimal getAmount() {
        return amount;
    }
}
