package com.finora.auth;

import com.finora.auth.dto.*;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.InvalidCredentialsException;
import com.finora.common.security.JwtService;
import com.finora.gamification.UserStreak;
import com.finora.gamification.UserStreakRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit test AuthService.
 * Semua dependency di-mock — tidak ada koneksi DB.
 * Skenario sesuai auth.md bagian 9 (Test Scenario).
 *
 * Catatan "akses tanpa token" adalah concern SecurityConfig/JwtAuthFilter,
 * bukan AuthService — diuji lewat @WebMvcTest slice test terpisah.
 * Test ini mencakup skenario yang bisa diuji di service layer.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserStreakRepository userStreakRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;

    @InjectMocks private AuthService authService;

    // =========================================================================
    // REGISTER — Happy Path
    // =========================================================================

    @Test
    void should_registerUser_when_requestValid() {
        // Arrange
        RegisterRequest request = new RegisterRequest("Fendi", "Fendi@Example.com", "secret1");

        User savedUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Fendi")
                .email("fendi@example.com")
                .passwordHash("hashed")
                .build();

        when(userRepository.existsByEmail("fendi@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret1")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(userStreakRepository.save(any(UserStreak.class))).thenReturn(new UserStreak());

        // Act
        UserResponse response = authService.register(request);

        // Assert — response tidak boleh punya password
        assertThat(response.email()).isEqualTo("fendi@example.com");
        assertThat(response.fullName()).isEqualTo("Fendi");
        assertThat(response.id()).isEqualTo(savedUser.getId());
    }

    @Test
    void should_saveLowercaseEmail_when_registering() {
        // Email masuk uppercase, harus disimpan lowercase (auth.md bagian 4)
        RegisterRequest request = new RegisterRequest("Fendi", "FENDI@EXAMPLE.COM", "secret1");

        when(userRepository.existsByEmail("fendi@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(userStreakRepository.save(any())).thenReturn(new UserStreak());

        authService.register(request);

        // Capture User yang di-save dan verifikasi email lowercase
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("fendi@example.com");
    }

    @Test
    void should_hashPassword_when_registering() {
        // Password harus di-hash, bukan disimpan plain text (auth.md bagian 4)
        RegisterRequest request = new RegisterRequest("Fendi", "fendi@example.com", "secret1");

        when(userRepository.existsByEmail("fendi@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret1")).thenReturn("bcrypt_hashed_value");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(userStreakRepository.save(any())).thenReturn(new UserStreak());

        authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("bcrypt_hashed_value");
        assertThat(userCaptor.getValue().getPasswordHash()).doesNotContain("secret1");
    }

    @Test
    void should_createUserStreakRow_when_registerSucceeds() {
        // auth.md bagian 7: registrasi otomatis buat row user_streaks (streak=0)
        RegisterRequest request = new RegisterRequest("Fendi", "fendi@example.com", "secret1");
        UUID savedUserId = UUID.randomUUID();

        when(userRepository.existsByEmail("fendi@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(savedUserId);
            return u;
        });
        when(userStreakRepository.save(any())).thenReturn(new UserStreak());

        authService.register(request);

        ArgumentCaptor<UserStreak> streakCaptor = ArgumentCaptor.forClass(UserStreak.class);
        verify(userStreakRepository).save(streakCaptor.capture());
        assertThat(streakCaptor.getValue().getUserId()).isEqualTo(savedUserId);
        assertThat(streakCaptor.getValue().getCurrentStreak()).isEqualTo(0);
        assertThat(streakCaptor.getValue().getLongestStreak()).isEqualTo(0);
        assertThat(streakCaptor.getValue().getLastLoggedDate()).isNull();
    }

    // =========================================================================
    // REGISTER — Edge Case: email duplikat
    // =========================================================================

    @Test
    void should_throwBusinessRuleException_when_emailAlreadyExists() {
        // auth.md: email duplikat → 409
        RegisterRequest request = new RegisterRequest("Fendi", "fendi@example.com", "secret1");

        when(userRepository.existsByEmail("fendi@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Email sudah terdaftar");

        verify(userRepository, never()).save(any());
        verify(userStreakRepository, never()).save(any());
    }

    // =========================================================================
    // LOGIN — Happy Path
    // =========================================================================

    @Test
    void should_returnAuthResponse_when_credentialsValid() {
        // auth.md: login dengan kredensial benar → dapat token valid
        LoginRequest request = new LoginRequest("fendi@example.com", "secret1");
        UUID userId = UUID.randomUUID();

        User user = User.builder()
                .id(userId)
                .email("fendi@example.com")
                .fullName("Fendi")
                .passwordHash("hashed")
                .build();

        when(userRepository.findByEmail("fendi@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret1", "hashed")).thenReturn(true);
        when(jwtService.generateToken(userId)).thenReturn("jwt.token.here");

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("jwt.token.here");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.user().email()).isEqualTo("fendi@example.com");
    }

    // =========================================================================
    // LOGIN — Edge Case: email tidak terdaftar
    // =========================================================================

    @Test
    void should_throwInvalidCredentialsException_when_emailNotFound() {
        // auth.md: pesan error GENERIK — tidak bocorkan "email tidak ada"
        LoginRequest request = new LoginRequest("tidakada@example.com", "secret1");

        when(userRepository.findByEmail("tidakada@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Email atau password salah");  // pesan generik
    }

    // =========================================================================
    // LOGIN — Edge Case: password salah
    // =========================================================================

    @Test
    void should_throwInvalidCredentialsException_when_passwordWrong() {
        // auth.md: pesan error harus SAMA PERSIS dengan kasus email tidak ada
        LoginRequest request = new LoginRequest("fendi@example.com", "wrongpassword");

        User user = User.builder()
                .id(UUID.randomUUID())
                .email("fendi@example.com")
                .passwordHash("hashed")
                .build();

        when(userRepository.findByEmail("fendi@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpassword", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Email atau password salah");  // sama persis dengan kasus email tidak ada
    }

    @Test
    void should_returnSameErrorMessage_for_emailNotFound_and_wrongPassword() {
        // Memverifikasi user enumeration prevention: kedua kasus punya pesan yang identik
        LoginRequest wrongEmail = new LoginRequest("ghost@example.com", "anypass");
        LoginRequest wrongPass  = new LoginRequest("fendi@example.com", "wrong");

        User user = User.builder()
                .id(UUID.randomUUID())
                .email("fendi@example.com")
                .passwordHash("hashed")
                .build();

        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("fendi@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        String messageWhenEmailNotFound = null;
        String messageWhenWrongPassword = null;

        try { authService.login(wrongEmail); } catch (InvalidCredentialsException e) { messageWhenEmailNotFound = e.getMessage(); }
        try { authService.login(wrongPass);  } catch (InvalidCredentialsException e) { messageWhenWrongPassword = e.getMessage(); }

        assertThat(messageWhenEmailNotFound).isNotNull();
        assertThat(messageWhenEmailNotFound).isEqualTo(messageWhenWrongPassword);
    }
}
