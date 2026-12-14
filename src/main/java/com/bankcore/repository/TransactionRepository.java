package com.bankcore.repository;

import com.bankcore.entity.Transaction;
import com.bankcore.entity.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByReferenceId(String referenceId);

    @Query("""
            SELECT t FROM Transaction t
            JOIN FETCH t.account a
            WHERE a.customer.id = :customerId
              AND (:accountId IS NULL OR a.id = :accountId)
              AND (:type IS NULL OR t.transactionType = :type)
              AND (:fromDate IS NULL OR t.createdAt >= :fromDate)
              AND (:toDate IS NULL OR t.createdAt <= :toDate)
              AND (:ref IS NULL OR :ref = '' OR LOWER(t.referenceId) LIKE LOWER(CONCAT('%', :ref, '%')))
            ORDER BY t.createdAt DESC
            """)
    List<Transaction> searchCustomerTransactions(
            @Param("customerId") Long customerId,
            @Param("accountId") Long accountId,
            @Param("type") TransactionType type,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("ref") String ref
    );

    @Query("""
            SELECT t FROM Transaction t
            JOIN FETCH t.account a
            JOIN FETCH a.customer c
            WHERE (:type IS NULL OR t.transactionType = :type)
              AND (:ref IS NULL OR :ref = '' OR LOWER(t.referenceId) LIKE LOWER(CONCAT('%', :ref, '%')))
            ORDER BY t.createdAt DESC
            """)
    List<Transaction> searchAllTransactions(
            @Param("type") TransactionType type,
            @Param("ref") String ref
    );

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.status = 'SUCCESS'")
    BigDecimal sumTotalTransactionVolume();

    @Query("""
            SELECT t.transactionType, COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.account.customer.id = :customerId
              AND t.createdAt >= :since
              AND t.status = 'SUCCESS'
            GROUP BY t.transactionType
            """)
    List<Object[]> summarizeByTypeForCustomerSince(
            @Param("customerId") Long customerId,
            @Param("since") Instant since
    );
}
