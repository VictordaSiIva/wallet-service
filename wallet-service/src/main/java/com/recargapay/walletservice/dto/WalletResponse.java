package com.recargapay.walletservice.dto;

import com.recargapay.walletservice.model.Wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Data Transfer Object for wallet information responses.
 * 
 * Contains the wallet details including the current balance.
 * This DTO is used for responses to wallet creation and retrieval requests.
 */
public class WalletResponse {

    private UUID id;
    private String userId;
    private BigDecimal balance;
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Default constructor for JSON serialization.
     */
    public WalletResponse() {
    }

    /**
     * Constructs a WalletResponse from a Wallet entity and its balance.
     * 
     * @param wallet the wallet entity
     * @param balance the current balance of the wallet
     */
    public WalletResponse(Wallet wallet, BigDecimal balance) {
        this.id = wallet.getId();
        this.userId = wallet.getUserId();
        this.balance = balance;
        this.createdAt = wallet.getCreatedAt();
        this.updatedAt = wallet.getUpdatedAt();
    }

    /**
     * Static factory method to create a WalletResponse from a Wallet entity.
     * 
     * @param wallet the wallet entity
     * @param balance the current balance
     * @return a new WalletResponse instance
     */
    public static WalletResponse fromEntity(Wallet wallet, BigDecimal balance) {
        return new WalletResponse(wallet, balance);
    }

    // Getters and Setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
