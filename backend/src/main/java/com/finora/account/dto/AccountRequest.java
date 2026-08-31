package com.finora.account.dto;

import com.finora.account.AccountType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AccountRequest(
    @NotBlank(message = "Nama akun wajib diisi")
    @Size(max = 100, message = "Nama akun maksimal 100 karakter")
    String name,

    @NotNull(message = "Tipe akun wajib dipilih")
    AccountType accountType,

    @NotNull(message = "Saldo awal wajib diisi")
    @DecimalMin(value = "0.0", message = "Saldo awal tidak boleh negatif")
    BigDecimal initialBalance
) {}
