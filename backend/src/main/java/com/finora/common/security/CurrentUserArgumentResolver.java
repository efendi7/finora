package com.finora.common.security;

import org.springframework.core.MethodParameter;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.UUID;

/**
 * Resolver untuk annotation {@link CurrentUser}.
 * Mengambil principal (UUID) dari SecurityContext dan meng-inject-nya
 * ke parameter controller yang dianotasi {@code @CurrentUser UUID userId}.
 *
 * Cara kerja:
 *   - JwtAuthFilter sudah menaruh userId (UUID) sebagai principal di SecurityContext
 *   - Resolver ini hanya mengambilnya kembali
 *
 * Catatan: kalau endpoint diakses tanpa auth dan SecurityContext kosong,
 * resolver mengembalikan null. Controller yang membutuhkan auth tidak akan
 * sampai ke sini karena SecurityConfig sudah reject duluan (401).
 */
@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && UUID.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            @NonNull MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            @NonNull NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UUID) {
            return principal;
        }
        return null;
    }
}
