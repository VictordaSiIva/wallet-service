package com.recargapay.walletservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Data Transfer Object for balance query responses.
 * 
 * Contains the wallet balance along with metadata about when the balance
 * was calculated. For historical balance queries, includes the timestamp
 * at which the balance was calculated.
 */
public class BalanceResponse {

    private UUID walletId;
    private BigDecimal balance;
    private Instant asOf;
    private boolean isHistorical;

    /**
     * Default constructor for JSON serialization.
     */
    public BalanceResponse() {
    }

    /**
     * Constructs a BalanceResponse for a current balance query.
     * 
     * @param walletId the wallet ID
     * @param balance the current balance
     */
    public BalanceResponse(UUID walletId, BigDecimal balance) {
        this.walletId = walletId;
        this.balance = balance;
        this.asOf = Instant.now();
        this.isHistorical = false;
    }

    /**
     * Constructs a BalanceResponse for a historical balance query.
     * 
     * @param walletId the wallet ID
     * @param balance the balance at the specified time
     * @param asOf the timestamp for which the balance was calculated
     */
    public BalanceResponse(UUID walletId, BigDecimal balance, Instant asOf) {
        this.walletId = walletId;
        this.balance = balance;
        this.asOf = asOf;
        this.isHistorical = true;
    }

    /**
     * Static factory method for current balance response.
     * 
     * @param walletId the wallet ID
     * @param balance the current balance
     * @return a new BalanceResponse instance
     */
    public static BalanceResponse current(UUID walletId, BigDecimal balance) {
        return new BalanceResponse(walletId, balance);
    }

    /**
     * Static factory method for historical balance response.
     * 
     * @param walletId the wallet ID
     * @param balance the historical balance
     * @param asOf the timestamp for which the balance was calculated
     * @return a new BalanceResponse instance
     */
    public static BalanceResponse historical(UUID walletId, BigDecimal balance, Instant asOf) {
        return new BalanceResponse(walletId, balance, asOf);
    }

    // Getters and Setters

    public UUID getWalletId() {
        return walletId;
    }

    public void setWalletId(UUID walletId) {
        this.walletId = walletId;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public Instant getAsOf() {
        return asOf;
    }

    public void setAsOf(Instant asOf) {
        this.asOf = asOf;
    }

    public boolean isHistorical() {
        return isHistorical;
    }

    public void setHistorical(boolean historical) {
        isHistorical = historical;
    }
}
