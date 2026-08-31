package com.finora.category.dto;

import com.finora.category.CategoryType;
import java.util.UUID;

public record CategoryResponse(
    UUID id,
    UUID userId,
    String name,
    CategoryType type,
    String icon,
    boolean isDefault
) {}
