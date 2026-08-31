package com.finora.auth.dto;

/**
 * Response body untuk POST /auth/login.
 * Sesuai API_SPEC.md: accessToken, tokenType, expiresIn, user.
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserResponse user
) {
    /**
     * Factory method dengan tokenType default "Bearer" dan expiresIn 3600 detik.
     */
    public static AuthResponse of(String accessToken, UserResponse user) {
        return new AuthResponse(accessToken, "Bearer", 3600L, user);
    }
}
