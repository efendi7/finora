package com.finora.budget.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BudgetSummaryResponse(
    UUID id,
    UUID categoryId,
    String categoryName,
    BigDecimal amountLimit,
    BigDecimal spent,
    BigDecimal remaining,
    double percentageUsed,
    String status
) {}
