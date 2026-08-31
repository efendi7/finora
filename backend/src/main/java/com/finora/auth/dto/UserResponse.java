package com.finora.auth.dto;

import java.util.UUID;

/**
 * Response body untuk register dan /auth/me.
 * Tidak memuat password dalam bentuk apapun (auth.md bagian 4).
 */
public record UserResponse(
        UUID id,
        String fullName,
        String email
) {}
