package com.finora.transaction.dto;

import com.finora.transaction.TransactionType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record TransactionRequest(
    @NotNull(message = "Account ID wajib diisi")
    UUID accountId,

    UUID categoryId,

    UUID targetAccountId,

    @NotNull(message = "Tipe transaksi wajib diisi")
    TransactionType type,

    @NotNull(message = "Jumlah transaksi wajib diisi")
    @DecimalMin(value = "0.01", message = "Jumlah transaksi minimal 0.01")
    BigDecimal amount,

    @NotNull(message = "Tanggal transaksi wajib diisi")
    @PastOrPresent(message = "Tanggal transaksi tidak boleh di masa depan")
    LocalDateTime transactionDate,

    @Size(max = 255, message = "Deskripsi maksimal 255 karakter")
    String description
) {}
