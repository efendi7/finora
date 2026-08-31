package com.finora.transaction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    @Query("SELECT t FROM Transaction t WHERE t.accountId IN :accountIds " +
           "AND (:accountId IS NULL OR t.accountId = :accountId) " +
           "AND (:categoryId IS NULL OR t.categoryId = :categoryId) " +
           "AND (:type IS NULL OR t.type = :type) " +
           "AND (cast(:startDate as timestamp) IS NULL OR t.transactionDate >= :startDate) " +
           "AND (cast(:endDate as timestamp) IS NULL OR t.transactionDate <= :endDate)")
    Page<Transaction> findAllFiltered(
            @Param("accountIds") List<UUID> accountIds,
            @Param("accountId") UUID accountId,
            @Param("categoryId") UUID categoryId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    Optional<Transaction> findByIdAndAccountIdIn(UUID id, List<UUID> accountIds);
}
