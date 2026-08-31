package com.finora.transaction.dto;

import com.finora.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record TransactionResponse(
    UUID id,
    UUID accountId,
    UUID categoryId,
    UUID transferPairId,
    TransactionType type,
    BigDecimal amount,
    String description,
    LocalDateTime transactionDate,
    Instant createdAt
) {}
