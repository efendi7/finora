package com.finora.budget;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetRepository extends JpaRepository<Budget, UUID> {
    Optional<Budget> findByUserIdAndCategoryIdAndPeriodStart(UUID userId, UUID categoryId, LocalDate periodStart);
    List<Budget> findAllByUserIdAndPeriodStart(UUID userId, LocalDate periodStart);
    Optional<Budget> findByIdAndUserId(UUID id, UUID userId);
}
