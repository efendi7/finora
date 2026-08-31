package com.finora.recurring.dto;

import com.finora.recurring.Frequency;
import com.finora.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecurringResponse(
    UUID id,
    UUID userId,
    UUID accountId,
    UUID categoryId,
    TransactionType type,
    BigDecimal amount,
    String description,
    Frequency frequency,
    Integer dayOfMonth,
    LocalDate nextRunDate,
    LocalDate endDate,
    boolean isActive
) {}
