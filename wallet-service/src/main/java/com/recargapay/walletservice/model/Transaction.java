package com.recargapay.walletservice.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing a financial transaction in the wallet system.
 * 
 * Transactions are immutable records that capture every monetary operation
 * performed on a wallet. This design follows the Event Sourcing pattern,
 * where the current state (balance) is derived from the sum of all events
 * (transactions) rather than being stored directly.
 * 
 * Key design decisions:
 * - Transactions are never modified or deleted (immutable audit trail)
 * - Positive amounts represent credits (deposits, incoming transfers)
 * - Negative amounts represent debits (withdrawals, outgoing transfers)
 * - Each transaction has a unique reference ID for external correlation
 */
@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_transaction_wallet_id", columnList = "wallet_id"),
    @Index(name = "idx_transaction_wallet_timestamp", columnList = "wallet_id, timestamp"),
    @Index(name = "idx_transaction_reference_id", columnList = "referenceId"),
    @Index(name = "idx_transaction_related_transaction", columnList = "relatedTransactionId")
})
public class Transaction {

    /**
     * Unique identifier for the transaction.
     * Generated automatically using UUID strategy.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Reference to the wallet this transaction belongs to.
     * Uses lazy loading to optimize performance.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    /**
     * The monetary amount of the transaction.
     * Positive values represent credits, negative values represent debits.
     * Uses BigDecimal for precise financial calculations.
     */
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    /**
     * The type of transaction (DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT).
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    /**
     * The balance of the wallet after this transaction was applied.
     * Stored for performance optimization in balance queries.
     */
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balanceAfter;

    /**
     * External reference ID for correlation with other systems.
     * Useful for idempotency checks and external auditing.
     */
    @Column(nullable = false, unique = true)
    private String referenceId;

    /**
     * Optional description or notes about the transaction.
     */
    @Column(length = 500)
    private String description;

    /**
     * Reference to a related transaction (e.g., the counterpart in a transfer).
     * For transfers, this links the TRANSFER_OUT to the corresponding TRANSFER_IN.
     */
    @Column(name = "relatedTransactionId")
    private UUID relatedTransactionId;

    /**
     * Timestamp when the transaction was created.
     * This is the authoritative timestamp for historical balance calculations.
     */
    @Column(nullable = false, updatable = false)
    private Instant timestamp;

    /**
     * Default constructor required by JPA.
     */
    public Transaction() {
    }

    /**
     * Creates a new transaction with the specified details.
     * 
     * @param wallet the wallet this transaction belongs to
     * @param amount the monetary amount (positive for credits, negative for debits)
     * @param type the type of transaction
     * @param balanceAfter the wallet balance after this transaction
     * @param referenceId external reference ID for correlation
     * @param description optional description of the transaction
     */
    public Transaction(Wallet wallet, BigDecimal amount, TransactionType type, 
                       BigDecimal balanceAfter, String referenceId, String description) {
        this.wallet = wallet;
        this.amount = amount;
        this.type = type;
        this.balanceAfter = balanceAfter;
        this.referenceId = referenceId;
        this.description = description;
    }

    /**
     * Lifecycle callback executed before persisting a new transaction.
     * Sets the timestamp to the current instant.
     */
    @PrePersist
    protected void onCreate() {
        this.timestamp = Instant.now();
    }

    // Getters and Setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public void setWallet(Wallet wallet) {
        this.wallet = wallet;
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

    @Override
    public String toString() {
        return "Transaction{" +
                "id=" + id +
                ", walletId=" + (wallet != null ? wallet.getId() : null) +
                ", amount=" + amount +
                ", type=" + type +
                ", balanceAfter=" + balanceAfter +
                ", referenceId='" + referenceId + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
