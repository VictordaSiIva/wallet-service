package com.recargapay.walletservice.exception;

/**
 * Exception thrown when attempting to process a transaction with a reference ID
 * that has already been used.
 * 
 * This exception supports idempotency by preventing duplicate transaction
 * processing. When a client retries a request with the same reference ID,
 * this exception indicates that the transaction was already processed.
 */
public class DuplicateTransactionException extends RuntimeException {

    private final String referenceId;

    /**
     * Constructs a new DuplicateTransactionException for the specified reference ID.
     * 
     * @param referenceId the reference ID that was already used
     */
    public DuplicateTransactionException(String referenceId) {
        super(String.format("Transaction with reference ID '%s' has already been processed", referenceId));
        this.referenceId = referenceId;
    }

    /**
     * Returns the duplicate reference ID.
     * 
     * @return the reference ID
     */
    public String getReferenceId() {
        return referenceId;
    }
}
