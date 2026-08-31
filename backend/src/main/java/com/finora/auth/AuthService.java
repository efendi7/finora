package com.finora.auth;

import com.finora.auth.dto.*;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.InvalidCredentialsException;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.common.security.JwtService;
import com.finora.gamification.UserStreak;
import com.finora.gamification.UserStreakRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service untuk fitur Auth: register, login, me.
 *
 * Business rules (auth.md bagian 4):
 *   - Email disimpan dalam lowercase (case-insensitive unique)
 *   - Password di-hash BCrypt sebelum disimpan
 *   - Pesan error login digeneralisasi untuk mencegah user enumeration
 *   - Register otomatis membuat row user_streaks (gamifikasi)
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String GENERIC_LOGIN_ERROR = "Email atau password salah";

    private final UserRepository userRepository;
    private final UserStreakRepository userStreakRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Registrasi user baru.
     *
     * @param request data registrasi (fullName, email, password)
     * @return UserResponse tanpa field password
     * @throws BusinessRuleException jika email sudah terdaftar (409)
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Email sudah terdaftar");
        }

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .build();

        User saved = userRepository.save(user);

        // Buat row user_streaks awal (auth.md bagian 4 & 7)
        UserStreak streak = UserStreak.builder()
                .userId(saved.getId())
                .currentStreak(0)
                .longestStreak(0)
                .lastLoggedDate(null)
                .build();
        userStreakRepository.save(streak);

        return toUserResponse(saved);
    }

    /**
     * Login user.
     * Pesan error sengaja generik — tidak membedakan "email tidak ada" vs "password salah".
     *
     * @param request kredensial login (email, password)
     * @return AuthResponse berisi JWT token dan data user
     * @throws InvalidCredentialsException jika kredensial tidak valid (401)
     */
    public AuthResponse login(LoginRequest request) {
        String email = request.email().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException(GENERIC_LOGIN_ERROR));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException(GENERIC_LOGIN_ERROR);
        }

        String token = jwtService.generateToken(user.getId());
        return AuthResponse.of(token, toUserResponse(user));
    }

    /**
     * Ambil data user yang sedang login berdasarkan userId dari token.
     *
     * @param userId UUID dari SecurityContext (di-inject via @CurrentUser)
     * @return UserResponse tanpa field password
     * @throws ResourceNotFoundException jika user tidak ditemukan (seharusnya tidak terjadi kalau token valid)
     */
    public UserResponse getMe(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        return toUserResponse(user);
    }

    // -------------------------------------------------------------------------

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail());
    }
}
