package com.recargapay.walletservice.exception;

import java.util.UUID;

/**
 * Exception thrown when attempting to transfer funds to the same wallet.
 * 
 * A transfer operation requires two distinct wallets: a source and a destination.
 * This exception prevents illogical operations where a user tries to transfer
 * money to themselves.
 */
public class SameWalletTransferException extends RuntimeException {

    private final UUID walletId;

    /**
     * Constructs a new SameWalletTransferException for the specified wallet.
     * 
     * @param walletId the ID of the wallet involved in the invalid transfer
     */
    public SameWalletTransferException(UUID walletId) {
        super(String.format("Cannot transfer funds to the same wallet: %s", walletId));
        this.walletId = walletId;
    }

    /**
     * Returns the ID of the wallet involved in the invalid transfer.
     * 
     * @return the wallet ID
     */
    public UUID getWalletId() {
        return walletId;
    }
}
