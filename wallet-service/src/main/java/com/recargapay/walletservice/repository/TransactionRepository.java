package com.recargapay.walletservice.repository;

import com.recargapay.walletservice.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for Transaction entity operations.
 * 
 * Provides methods for querying transaction history and calculating
 * wallet balances. The balance calculation is done by summing transaction
 * amounts, following the Event Sourcing pattern where state is derived
 * from events.
 * 
 * Key features:
 * - Current balance calculation via sum of all transactions
 * - Historical balance calculation at any point in time
 * - Transaction history retrieval with pagination support
 * - Reference ID lookup for idempotency checks
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    /**
     * Calculates the current balance of a wallet by summing all transaction amounts.
     * 
     * This is the primary method for retrieving the current balance. Since we
     * don't store balance as a mutable field, we calculate it dynamically from
     * the transaction history, ensuring full consistency and auditability.
     * 
     * @param walletId the wallet's unique identifier
     * @return the current balance, or BigDecimal.ZERO if no transactions exist
     */
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.wallet.id = :walletId")
    BigDecimal calculateBalance(@Param("walletId") UUID walletId);

    /**
     * Calculates the balance of a wallet at a specific point in time.
     * 
     * This method supports the historical balance requirement by summing
     * only transactions that occurred at or before the specified timestamp.
     * Essential for auditing and reconciliation purposes.
     * 
     * @param walletId the wallet's unique identifier
     * @param timestamp the point in time for which to calculate the balance
     * @return the balance at the specified time, or BigDecimal.ZERO if no transactions exist
     */
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.wallet.id = :walletId AND t.timestamp <= :timestamp")
    BigDecimal calculateBalanceAtTimestamp(@Param("walletId") UUID walletId, 
                                           @Param("timestamp") Instant timestamp);

    /**
     * Retrieves the most recent transaction for a wallet.
     * 
     * Useful for getting the current balance from the balanceAfter field
     * as an optimization, though the sum-based calculation remains authoritative.
     * 
     * @param walletId the wallet's unique identifier
     * @return an Optional containing the most recent transaction if any exist
     */
    @Query("SELECT t FROM Transaction t WHERE t.wallet.id = :walletId " +
           "ORDER BY t.timestamp DESC LIMIT 1")
    Optional<Transaction> findLatestByWalletId(@Param("walletId") UUID walletId);

    /**
     * Retrieves all transactions for a wallet, ordered by timestamp descending.
     * 
     * @param walletId the wallet's unique identifier
     * @return a list of all transactions for the wallet
     */
    List<Transaction> findByWalletIdOrderByTimestampDesc(UUID walletId);

    /**
     * Retrieves transactions for a wallet with pagination support.
     * 
     * @param walletId the wallet's unique identifier
     * @param pageable pagination parameters
     * @return a page of transactions
     */
    Page<Transaction> findByWalletIdOrderByTimestampDesc(UUID walletId, Pageable pageable);

    /**
     * Retrieves transactions for a wallet within a specific time range.
     * 
     * Useful for generating statements or reports for a specific period.
     * 
     * @param walletId the wallet's unique identifier
     * @param startTime the start of the time range (inclusive)
     * @param endTime the end of the time range (inclusive)
     * @return a list of transactions within the specified range
     */
    @Query("SELECT t FROM Transaction t WHERE t.wallet.id = :walletId " +
           "AND t.timestamp >= :startTime AND t.timestamp <= :endTime " +
           "ORDER BY t.timestamp DESC")
    List<Transaction> findByWalletIdAndTimestampBetween(
            @Param("walletId") UUID walletId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    /**
     * Finds a transaction by its reference ID.
     * 
     * Used for idempotency checks to prevent duplicate transaction processing.
     * 
     * @param referenceId the external reference identifier
     * @return an Optional containing the transaction if found
     */
    Optional<Transaction> findByReferenceId(String referenceId);

    /**
     * Checks if a transaction with the given reference ID already exists.
     * 
     * @param referenceId the external reference identifier
     * @return true if a transaction with this reference ID exists
     */
    boolean existsByReferenceId(String referenceId);

    /**
     * Counts the total number of transactions for a wallet.
     * 
     * @param walletId the wallet's unique identifier
     * @return the count of transactions
     */
    long countByWalletId(UUID walletId);
}
