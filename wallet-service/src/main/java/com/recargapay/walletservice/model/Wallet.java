package com.recargapay.walletservice.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing a user's wallet.
 * 
 * A wallet is a container for monetary funds belonging to a specific user.
 * The actual balance is not stored directly in this entity; instead, it is
 * calculated dynamically from the sum of all associated transactions.
 * This design ensures full traceability and auditability of all operations.
 * 
 * The wallet uses optimistic locking via the version field to handle
 * concurrent modifications safely.
 */
@Entity
@Table(name = "wallets", indexes = {
    @Index(name = "idx_wallet_user_id", columnList = "userId")
})
public class Wallet {

    /**
     * Unique identifier for the wallet.
     * Generated automatically using UUID strategy.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * External user identifier that owns this wallet.
     * This allows integration with external user management systems.
     */
    @Column(nullable = false, unique = true)
    private String userId;

    /**
     * Timestamp when the wallet was created.
     * Set automatically on entity creation.
     */
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Timestamp of the last update to this wallet.
     * Updated automatically on each modification.
     */
    @Column(nullable = false)
    private Instant updatedAt;

    /**
     * Version field for optimistic locking.
     * Prevents lost updates in concurrent scenarios.
     */
    @Version
    private Long version;

    /**
     * Default constructor required by JPA.
     */
    public Wallet() {
    }

    /**
     * Creates a new wallet for the specified user.
     * 
     * @param userId the external identifier of the user who owns this wallet
     */
    public Wallet(String userId) {
        this.userId = userId;
    }

    /**
     * Lifecycle callback executed before persisting a new wallet.
     * Sets the creation and update timestamps.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    /**
     * Lifecycle callback executed before updating an existing wallet.
     * Updates the modification timestamp.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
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

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    @Override
    public String toString() {
        return "Wallet{" +
                "id=" + id +
                ", userId='" + userId + '\'' +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                ", version=" + version +
                '}';
    }
}
