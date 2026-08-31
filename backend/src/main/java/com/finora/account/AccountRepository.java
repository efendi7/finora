package com.finora.account;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByIdAndUserId(UUID id, UUID userId);

    List<Account> findAllByUserId(UUID userId);

    @Query(value = "SELECT COUNT(*) FROM transactions WHERE account_id = :accountId", nativeQuery = true)
    long countTransactionsByAccountId(@Param("accountId") UUID accountId);
}
