package com.recargapay.walletservice.dto;

import com.recargapay.walletservice.model.Transaction;
import com.recargapay.walletservice.model.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Data Transfer Object for transaction information responses.
 * 
 * Contains the details of a completed transaction, including the resulting
 * balance. This DTO is used for responses to deposit, withdrawal, and
 * transfer operations.
 */
public class TransactionResponse {

    private UUID id;
    private UUID walletId;
    private BigDecimal amount;
    private TransactionType type;
    private BigDecimal balanceAfter;
    private String referenceId;
    private String description;
    private UUID relatedTransactionId;
    private Instant timestamp;

    /**
     * Default constructor for JSON serialization.
     */
    public TransactionResponse() {
    }

    /**
     * Constructs a TransactionResponse from a Transaction entity.
     * 
     * @param transaction the transaction entity
     */
    public TransactionResponse(Transaction transaction) {
        this.id = transaction.getId();
        this.walletId = transaction.getWallet().getId();
        this.amount = transaction.getAmount();
        this.type = transaction.getType();
        this.balanceAfter = transaction.getBalanceAfter();
        this.referenceId = transaction.getReferenceId();
        this.description = transaction.getDescription();
        this.relatedTransactionId = transaction.getRelatedTransactionId();
        this.timestamp = transaction.getTimestamp();
    }

    /**
     * Static factory method to create a TransactionResponse from a Transaction entity.
     * 
     * @param transaction the transaction entity
     * @return a new TransactionResponse instance
     */
    public static TransactionResponse fromEntity(Transaction transaction) {
        return new TransactionResponse(transaction);
    }

    // Getters and Setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getWalletId() {
        return walletId;
    }

    public void setWalletId(UUID walletId) {
        this.walletId = walletId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UUID getRelatedTransactionId() {
        return relatedTransactionId;
    }

    public void setRelatedTransactionId(UUID relatedTransactionId) {
        this.relatedTransactionId = relatedTransactionId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
