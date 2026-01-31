package com.recargapay.walletservice.repository;

import com.recargapay.walletservice.model.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for Wallet entity operations.
 * 
 * Provides standard CRUD operations through JpaRepository inheritance,
 * plus custom query methods for specific business requirements.
 * 
 * Key features:
 * - Pessimistic locking support for concurrent transaction safety
 * - User ID lookup for wallet retrieval by external user identifier
 */
@Repository
public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    /**
     * Finds a wallet by its ID with a pessimistic write lock.
     * 
     * This method acquires an exclusive lock on the wallet row in the database,
     * preventing other transactions from reading or modifying it until the
     * current transaction completes. This is essential for maintaining
     * consistency during balance-modifying operations (deposits, withdrawals,
     * transfers).
     * 
     * @param id the wallet's unique identifier
     * @return an Optional containing the locked wallet if found, empty otherwise
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :id")
    Optional<Wallet> findByIdWithLock(@Param("id") UUID id);

    /**
     * Finds a wallet by the external user ID.
     * 
     * @param userId the external user identifier
     * @return an Optional containing the wallet if found, empty otherwise
     */
    Optional<Wallet> findByUserId(String userId);

    /**
     * Checks if a wallet exists for the given user ID.
     * 
     * @param userId the external user identifier
     * @return true if a wallet exists for this user, false otherwise
     */
    boolean existsByUserId(String userId);
}
