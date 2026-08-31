package com.finora.auth.dto;

import jakarta.validation.constraints.*;

/**
 * Request body untuk POST /auth/register.
 * Validasi sesuai auth.md bagian 5 dan API_SPEC.md.
 */
public record RegisterRequest(

        @NotBlank(message = "Nama lengkap wajib diisi")
        @Size(max = 255, message = "Nama lengkap maksimal 255 karakter")
        String fullName,

        @NotBlank(message = "Email wajib diisi")
        @Email(message = "Format email tidak valid")
        String email,

        /**
         * Validasi password: minimal 8 karakter, minimal 1 huruf dan 1 angka.
         * Regex: (?=.*[A-Za-z]) → minimal 1 huruf, (?=.*\d) → minimal 1 angka
         */
        @NotBlank(message = "Password wajib diisi")
        @Size(min = 8, message = "Password minimal 8 karakter")
        @Pattern(
                regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                message = "Password harus mengandung minimal 1 huruf dan 1 angka"
        )
        String password

) {}
