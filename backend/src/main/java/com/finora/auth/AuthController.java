package com.finora.auth;

import com.finora.auth.dto.AuthResponse;
import com.finora.auth.dto.LoginRequest;
import com.finora.auth.dto.RegisterRequest;
import com.finora.auth.dto.UserResponse;
import com.finora.common.dto.ApiResponse;
import com.finora.common.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller untuk mengelola autentikasi: register, login, me.
 */
@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Endpoint untuk registrasi user baru.
     * POST /api/v1/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Registrasi berhasil"));
    }

    /**
     * Endpoint untuk login user.
     * POST /api/v1/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response, "Login berhasil"));
    }

    /**
     * Endpoint untuk mengambil data profil user yang sedang login.
     * GET /api/v1/auth/me
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getMe(@CurrentUser UUID userId) {
        UserResponse response = authService.getMe(userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
