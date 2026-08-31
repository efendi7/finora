package com.finora.budget.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record BudgetRequest(
    @NotNull(message = "Category ID wajib diisi")
    UUID categoryId,

    @NotNull(message = "Amount limit wajib diisi")
    @DecimalMin(value = "0.01", message = "Limit budget minimal 0.01")
    BigDecimal amountLimit
) {}
