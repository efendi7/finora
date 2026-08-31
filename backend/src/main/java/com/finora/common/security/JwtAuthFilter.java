package com.finora.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.UUID;

/**
 * Filter yang berjalan sekali per request.
 * Alur:
 *   1. Baca header Authorization: Bearer <token>
 *   2. Validasi token via JwtService
 *   3. Jika valid, set Authentication di SecurityContext
 *   4. Lanjutkan filter chain
 *
 * Filter ini TIDAK melempar exception — token invalid/tidak ada
 * hanya diabaikan dan request tetap dilanjutkan tanpa auth.
 * Spring Security akan menolak request yang butuh auth di SecurityConfig.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String token = extractToken(request);

        if (token != null && jwtService.isTokenValid(token)) {
            try {
                UUID userId = jwtService.extractUserId(token);

                // Set authentication ke SecurityContext.
                // Principal berisi userId (UUID) — bukan UserDetails object.
                // Controller mengambil userId via @CurrentUser annotation.
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userId,
                                null,
                                Collections.emptyList()  // authorities — roles belum diimplementasi di Fase 1
                        );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (Exception e) {
                // Token valid secara signature tapi ada error lain (misal UUID malformed).
                // Log warning, lanjutkan tanpa auth — Security layer yang akan handle.
                log.warn("Failed to set user authentication from JWT: {}", e.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extract token dari header Authorization.
     *
     * @return token string tanpa prefix "Bearer ", atau null jika tidak ada/invalid format
     */
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}
