package com.recargapay.walletservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Data Transfer Object for deposit requests.
 * 
 * Contains the amount to deposit and an optional reference ID for idempotency.
 * Validation constraints ensure the amount is positive and within acceptable precision.
 */
public class DepositRequest {

    /**
     * The amount to deposit into the wallet.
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
     * Optional description for the deposit.
     */
    @Size(max = 500, message = "Description must be at most 500 characters")
    private String description;

    /**
     * Default constructor for JSON deserialization.
     */
    public DepositRequest() {
    }

    /**
     * Constructs a new DepositRequest with the specified amount.
     * 
     * @param amount the amount to deposit
     */
    public DepositRequest(BigDecimal amount) {
        this.amount = amount;
    }

    /**
     * Constructs a new DepositRequest with amount and reference ID.
     * 
     * @param amount the amount to deposit
     * @param referenceId the external reference ID
     */
    public DepositRequest(BigDecimal amount, String referenceId) {
        this.amount = amount;
        this.referenceId = referenceId;
    }

    // Getters and Setters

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
