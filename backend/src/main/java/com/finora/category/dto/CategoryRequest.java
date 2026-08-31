package com.finora.category.dto;

import com.finora.category.CategoryType;
import jakarta.validation.constraints.*;

public record CategoryRequest(
    @NotBlank(message = "Nama kategori wajib diisi")
    @Size(max = 100, message = "Nama kategori maksimal 100 karakter")
    String name,

    @NotNull(message = "Tipe kategori wajib dipilih")
    CategoryType type,

    @Size(max = 50, message = "Icon maksimal 50 karakter")
    String icon
) {}
