package com.finora.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binding untuk properti app.jwt.* di application.yml.
 * Dipakai oleh JwtService — jangan hardcode secret/expiry di kode.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        long expirationMs,
        long refreshExpirationMs
) {}
