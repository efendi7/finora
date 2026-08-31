package com.finora.budget.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BudgetResponse(
    UUID id,
    UUID userId,
    UUID categoryId,
    BigDecimal amountLimit,
    String period,
    LocalDate periodStart,
    LocalDate periodEnd,
    Instant createdAt
) {}
