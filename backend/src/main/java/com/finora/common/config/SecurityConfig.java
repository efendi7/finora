package com.finora.common.config;

import com.finora.common.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Konfigurasi Spring Security 6.x.
 *
 * Prinsip:
 *   - Stateless JWT — tidak ada session, tidak ada cookie auth
 *   - Deny by default — semua endpoint butuh autentikasi
 *   - Whitelist eksplisit hanya untuk /v1/auth/**
 *   - 401 dikembalikan sebagai JSON-friendly (HttpStatusEntryPoint), bukan redirect ke /login
 *
 * Menggunakan Spring Security 6.x API:
 *   - SecurityFilterChain bean (bukan extend WebSecurityConfigurerAdapter yang sudah dihapus)
 *   - http.authorizeHttpRequests() (bukan authorizeRequests() yang deprecated)
 *   - csrf().disable() lewat AbstractHttpConfigurer::disable (lambda style 6.x)
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    /**
     * Whitelist path publik yang tidak membutuhkan autentikasi.
     * Semua path lain otomatis membutuhkan token valid.
     *
     * Catatan: context-path /api sudah dikonfigurasikan di application.yml,
     * sehingga pattern di sini relatif terhadap /api.
     */
    private static final String[] PUBLIC_PATHS = {
            "/v1/auth/register",
            "/v1/auth/login",
            // Springdoc — hanya aktif di dev profile, tapi whitelist di semua env agar tidak 401
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF — tidak relevan untuk stateless REST API
            .csrf(AbstractHttpConfigurer::disable)

            // Stateless session — Spring Security tidak membuat/menggunakan HttpSession
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // 401 dikembalikan langsung (tanpa redirect ke /login)
            // Penting: tanpa ini Spring Security akan redirect ke /login yang tidak ada
            .exceptionHandling(ex ->
                ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            )

            // Aturan akses: deny by default, whitelist publik eksplisit
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_PATHS).permitAll()
                .anyRequest().authenticated()
            )

            // Sisipkan JWT filter sebelum UsernamePasswordAuthenticationFilter
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * BCrypt password encoder.
     * Dipakai oleh AuthService untuk hash dan verify password.
     * Diekspos sebagai Bean agar bisa di-inject tanpa circular dependency.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
