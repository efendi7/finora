package com.finora.account.dto;

import com.finora.account.AccountType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
    UUID id,
    String name,
    AccountType accountType,
    BigDecimal balance,
    String currency,
    Instant createdAt
) {}
