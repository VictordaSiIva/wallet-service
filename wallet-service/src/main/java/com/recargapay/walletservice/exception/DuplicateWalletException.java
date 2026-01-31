package com.recargapay.walletservice.exception;

/**
 * Exception thrown when attempting to create a wallet for a user who already has one.
 * 
 * This exception enforces the business rule that each user can have only one wallet.
 * It prevents duplicate wallet creation and maintains data integrity.
 */
public class DuplicateWalletException extends RuntimeException {

    private final String userId;

    /**
     * Constructs a new DuplicateWalletException for the specified user.
     * 
     * @param userId the ID of the user who already has a wallet
     */
    public DuplicateWalletException(String userId) {
        super(String.format("A wallet already exists for user: %s", userId));
        this.userId = userId;
    }

    /**
     * Returns the ID of the user who already has a wallet.
     * 
     * @return the user ID
     */
    public String getUserId() {
        return userId;
    }
}
