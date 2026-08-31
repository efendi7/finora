package com.finora.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    Optional<Category> findByIdAndUserId(UUID id, UUID userId);

    List<Category> findAllByUserIdOrIsDefaultTrue(UUID userId);

    boolean existsByUserIdAndNameIgnoreCaseAndType(UUID userId, String name, CategoryType type);

    boolean existsByUserIdIsNullAndNameIgnoreCaseAndType(String name, CategoryType type);

    @Query(value = "SELECT COUNT(*) FROM transactions WHERE category_id = :categoryId", nativeQuery = true)
    long countTransactionsByCategoryId(@Param("categoryId") UUID categoryId);

    @Query(value = "SELECT COUNT(*) FROM budgets WHERE category_id = :categoryId", nativeQuery = true)
    long countBudgetsByCategoryId(@Param("categoryId") UUID categoryId);

    @Query(value = "SELECT COUNT(*) FROM recurring_transactions WHERE category_id = :categoryId", nativeQuery = true)
    long countRecurringTransactionsByCategoryId(@Param("categoryId") UUID categoryId);
}
