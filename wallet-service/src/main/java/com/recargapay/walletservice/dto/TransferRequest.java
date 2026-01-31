package com.recargapay.walletservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Data Transfer Object for transfer requests.
 * 
 * Contains the source wallet, destination wallet, amount, and optional
 * reference ID for idempotency. Validation constraints ensure all required
 * fields are provided and the amount is positive.
 */
public class TransferRequest {

    /**
     * The ID of the wallet from which funds will be transferred.
     */
    @NotNull(message = "Source wallet ID is required")
    private UUID fromWalletId;

    /**
     * The ID of the wallet to which funds will be transferred.
     */
    @NotNull(message = "Destination wallet ID is required")
    private UUID toWalletId;

    /**
     * The amount to transfer between wallets.
     * Must be positive and have at most 4 decimal places.
     */
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0001", message = "Amount must be greater than zero")
    @Digits(integer = 15, fraction = 4, message = "Amount must have at most 15 integer digits and 4 decimal places")
    private BigDecimal amount;

    /**
     * Optional external reference ID for idempotency.
     * If provided, duplicate requests with the same reference ID will be rejected.
     */
    @Size(max = 255, message = "Reference ID must be at most 255 characters")
    private String referenceId;

    /**
     * Optional description for the transfer.
     */
    @Size(max = 500, message = "Description must be at most 500 characters")
    private String description;

    /**
     * Default constructor for JSON deserialization.
     */
    public TransferRequest() {
    }

    /**
     * Constructs a new TransferRequest with the required fields.
     * 
     * @param fromWalletId the source wallet ID
     * @param toWalletId the destination wallet ID
     * @param amount the amount to transfer
     */
    public TransferRequest(UUID fromWalletId, UUID toWalletId, BigDecimal amount) {
        this.fromWalletId = fromWalletId;
        this.toWalletId = toWalletId;
        this.amount = amount;
    }

    // Getters and Setters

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
}
