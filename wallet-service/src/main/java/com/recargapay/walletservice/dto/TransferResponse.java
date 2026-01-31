package com.recargapay.walletservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Data Transfer Object for transfer operation responses.
 * 
 * Contains details about both sides of the transfer transaction,
 * including the resulting balances for both wallets.
 */
public class TransferResponse {

    private UUID transferId;
    private UUID fromWalletId;
    private UUID toWalletId;
    private BigDecimal amount;
    private BigDecimal fromWalletBalanceAfter;
    private BigDecimal toWalletBalanceAfter;
    private String referenceId;
    private Instant timestamp;

    /**
     * Default constructor for JSON serialization.
     */
    public TransferResponse() {
    }

    /**
     * Constructs a TransferResponse with all details.
     * 
     * @param transferId unique identifier for this transfer
     * @param fromWalletId source wallet ID
     * @param toWalletId destination wallet ID
     * @param amount transfer amount
     * @param fromWalletBalanceAfter source wallet balance after transfer
     * @param toWalletBalanceAfter destination wallet balance after transfer
     * @param referenceId external reference ID
     * @param timestamp when the transfer occurred
     */
    public TransferResponse(UUID transferId, UUID fromWalletId, UUID toWalletId, 
                           BigDecimal amount, BigDecimal fromWalletBalanceAfter, 
                           BigDecimal toWalletBalanceAfter, String referenceId, 
                           Instant timestamp) {
        this.transferId = transferId;
        this.fromWalletId = fromWalletId;
        this.toWalletId = toWalletId;
        this.amount = amount;
        this.fromWalletBalanceAfter = fromWalletBalanceAfter;
        this.toWalletBalanceAfter = toWalletBalanceAfter;
        this.referenceId = referenceId;
        this.timestamp = timestamp;
    }

    // Getters and Setters

    public UUID getTransferId() {
        return transferId;
    }

    public void setTransferId(UUID transferId) {
        this.transferId = transferId;
    }

    public UUID getFromWalletId() {
        return fromWalletId;
    }

    public void setFromWalletId(UUID fromWalletId) {
        this.fromWalletId = fromWalletId;
    }

    public UUID getToWalletId() {
        return toWalletId;
    }

    public void setToWalletId(UUID toWalletId) {
        this.toWalletId = toWalletId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getFromWalletBalanceAfter() {
        return fromWalletBalanceAfter;
    }

    public void setFromWalletBalanceAfter(BigDecimal fromWalletBalanceAfter) {
        this.fromWalletBalanceAfter = fromWalletBalanceAfter;
    }

    public BigDecimal getToWalletBalanceAfter() {
        return toWalletBalanceAfter;
    }

    public void setToWalletBalanceAfter(BigDecimal toWalletBalanceAfter) {
        this.toWalletBalanceAfter = toWalletBalanceAfter;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
