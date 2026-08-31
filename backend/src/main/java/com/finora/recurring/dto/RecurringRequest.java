package com.finora.recurring.dto;

import com.finora.recurring.Frequency;
import com.finora.transaction.TransactionType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecurringRequest(
    @NotNull(message = "Account ID wajib diisi")
    UUID accountId,

    @NotNull(message = "Category ID wajib diisi")
    UUID categoryId,

    @NotNull(message = "Tipe transaksi wajib diisi")
    TransactionType type,

    @NotNull(message = "Jumlah transaksi wajib diisi")
    @DecimalMin(value = "0.01", message = "Jumlah transaksi minimal 0.01")
    BigDecimal amount,

    @Size(max = 255, message = "Deskripsi maksimal 255 karakter")
    String description,

    @NotNull(message = "Frekuensi wajib diisi")
    Frequency frequency,

    @Min(value = 1, message = "Tanggal bulan minimal 1")
    @Max(value = 31, message = "Tanggal bulan maksimal 31")
    Integer dayOfMonth,

    LocalDate endDate
) {}
