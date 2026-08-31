package com.finora.common.security;

import com.finora.common.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

/**
 * Bertanggung jawab untuk generate dan validate JWT.
 * Tidak berinteraksi dengan database — murni token operations.
 *
 * Subject token adalah userId (UUID) sebagai String.
 * Tidak menyimpan data sensitif lain di dalam token.
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties jwtProperties;

    /**
     * Generate JWT untuk userId yang diberikan.
     *
     * @param userId UUID user yang sudah terautentikasi
     * @return signed JWT string
     */
    public String generateToken(UUID userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.expirationMs());

        return Jwts.builder()
                .subject(userId.toString())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Extract userId dari token yang sudah divalidasi.
     *
     * @param token JWT string
     * @return UUID user dari subject claim
     * @throws JwtException jika token invalid atau expired
     */
    public UUID extractUserId(String token) {
        String subject = parseClaims(token).getSubject();
        return UUID.fromString(subject);
    }

    /**
     * Validasi token: signature + expiry.
     *
     * @param token JWT string
     * @return true jika valid, false jika invalid/expired
     */
    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private Claims parseClaims(String token) {
        // JJWT 0.12.x: Jwts.parser() (bukan parserBuilder()), parseSignedClaims() (bukan parseClaimsJws())
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtProperties.secret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
