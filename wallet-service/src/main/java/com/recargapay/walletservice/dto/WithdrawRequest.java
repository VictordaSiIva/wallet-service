package com.recargapay.walletservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Data Transfer Object for withdrawal requests.
 * 
 * Contains the amount to withdraw and an optional reference ID for idempotency.
 * Validation constraints ensure the amount is positive and within acceptable precision.
 */
public class WithdrawRequest {

    /**
     * The amount to withdraw from the wallet.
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
     * Optional description for the withdrawal.
     */
    @Size(max = 500, message = "Description must be at most 500 characters")
    private String description;

    /**
     * Default constructor for JSON deserialization.
     */
    public WithdrawRequest() {
    }

    /**
     * Constructs a new WithdrawRequest with the specified amount.
     * 
     * @param amount the amount to withdraw
     */
    public WithdrawRequest(BigDecimal amount) {
        this.amount = amount;
    }

    /**
     * Constructs a new WithdrawRequest with amount and reference ID.
     * 
     * @param amount the amount to withdraw
     * @param referenceId the external reference ID
     */
    public WithdrawRequest(BigDecimal amount, String referenceId) {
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
