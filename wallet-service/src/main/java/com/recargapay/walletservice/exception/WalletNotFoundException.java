package com.recargapay.walletservice.exception;

import java.util.UUID;

/**
 * Exception thrown when a requested wallet cannot be found in the system.
 * 
 * This exception is typically thrown when attempting to perform operations
 * on a wallet that does not exist, such as deposits, withdrawals, or
 * balance queries with an invalid wallet ID.
 */
public class WalletNotFoundException extends RuntimeException {

    private final UUID walletId;

    /**
     * Constructs a new WalletNotFoundException with the specified wallet ID.
     * 
     * @param walletId the ID of the wallet that was not found
     */
    public WalletNotFoundException(UUID walletId) {
        super(String.format("Wallet not found with ID: %s", walletId));
        this.walletId = walletId;
    }

    /**
     * Constructs a new WalletNotFoundException with a custom message.
     * 
     * @param message the detail message
     */
    public WalletNotFoundException(String message) {
        super(message);
        this.walletId = null;
    }

    /**
     * Returns the ID of the wallet that was not found.
     * 
     * @return the wallet ID, or null if not specified
     */
    public UUID getWalletId() {
        return walletId;
    }
}
