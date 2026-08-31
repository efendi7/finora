package com.finora.common.security;

import java.lang.annotation.*;

/**
 * Annotation untuk inject userId (UUID) dari SecurityContext ke parameter Controller.
 *
 * Dipakai bersama {@link CurrentUserArgumentResolver} yang otomatis mengambil
 * principal dari SecurityContext — controller tidak perlu parsing token manual.
 *
 * Contoh penggunaan di Controller:
 * <pre>
 *     {@literal @}GetMapping("/me")
 *     public ResponseEntity<ApiResponse<UserResponse>> getMe(@CurrentUser UUID userId) {
 *         ...
 *     }
 * </pre>
 *
 * Principal yang di-inject adalah UUID (bukan UserDetails), sesuai dengan
 * yang di-set oleh {@link JwtAuthFilter}.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CurrentUser {
}
