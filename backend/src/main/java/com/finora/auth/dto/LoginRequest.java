package com.finora.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Request body untuk POST /auth/login.
 * Validasi password di login: NotBlank saja (auth.md bagian 5 — jangan validasi kompleksitas ulang).
 */
public record LoginRequest(

        @NotBlank(message = "Email wajib diisi")
        @Email(message = "Format email tidak valid")
        String email,

        @NotBlank(message = "Password wajib diisi")
        String password

) {}
