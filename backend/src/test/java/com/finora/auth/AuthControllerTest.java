package com.finora.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finora.auth.dto.AuthResponse;
import com.finora.auth.dto.LoginRequest;
import com.finora.auth.dto.RegisterRequest;
import com.finora.auth.dto.UserResponse;
import com.finora.common.config.SecurityConfig;
import com.finora.common.config.WebMvcConfig;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.InvalidCredentialsException;
import com.finora.common.security.CurrentUserArgumentResolver;
import com.finora.common.security.JwtAuthFilter;
import com.finora.common.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, CurrentUserArgumentResolver.class, WebMvcConfig.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtService jwtService;

    // =========================================================================
    // REGISTER
    // =========================================================================

    @Test
    void should_registerUser_when_requestValid() throws Exception {
        RegisterRequest request = new RegisterRequest("Fendi", "fendi@example.com", "secret123a");
        UUID userId = UUID.randomUUID();
        UserResponse response = new UserResponse(userId, "Fendi", "fendi@example.com");

        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Registrasi berhasil"))
                .andExpect(jsonPath("$.data.id").value(userId.toString()))
                .andExpect(jsonPath("$.data.fullName").value("Fendi"))
                .andExpect(jsonPath("$.data.email").value("fendi@example.com"));
    }

    @Test
    void should_returnBadRequest_when_registerRequestInvalid() throws Exception {
        // Nama blank, email format salah, password kurang dari 8 karakter
        RegisterRequest request = new RegisterRequest("", "invalid-email", "short");

        mockMvc.perform(post("/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.fullName").exists())
                .andExpect(jsonPath("$.data.email").exists())
                .andExpect(jsonPath("$.data.password").exists());
    }

    @Test
    void should_returnConflict_when_emailAlreadyRegistered() throws Exception {
        RegisterRequest request = new RegisterRequest("Fendi", "fendi@example.com", "secret123a");

        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new BusinessRuleException("Email sudah terdaftar"));

        mockMvc.perform(post("/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Email sudah terdaftar"));
    }

    // =========================================================================
    // LOGIN
    // =========================================================================

    @Test
    void should_login_when_credentialsValid() throws Exception {
        LoginRequest request = new LoginRequest("fendi@example.com", "secret123a");
        UUID userId = UUID.randomUUID();
        UserResponse userResponse = new UserResponse(userId, "Fendi", "fendi@example.com");
        AuthResponse response = AuthResponse.of("jwt.token.here", userResponse);

        when(authService.login(any(LoginRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Login berhasil"))
                .andExpect(jsonPath("$.data.accessToken").value("jwt.token.here"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(3600))
                .andExpect(jsonPath("$.data.user.id").value(userId.toString()));
    }

    @Test
    void should_returnUnauthorized_when_loginCredentialsWrong() throws Exception {
        LoginRequest request = new LoginRequest("fendi@example.com", "wrongpass");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new InvalidCredentialsException("Email atau password salah"));

        mockMvc.perform(post("/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Email atau password salah"));
    }

    // =========================================================================
    // GET ME
    // =========================================================================

    @Test
    void should_getUserProfile_when_authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse response = new UserResponse(userId, "Fendi", "fendi@example.com");

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());

        when(authService.getMe(userId)).thenReturn(response);

        mockMvc.perform(get("/v1/auth/me")
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(userId.toString()))
                .andExpect(jsonPath("$.data.fullName").value("Fendi"))
                .andExpect(jsonPath("$.data.email").value("fendi@example.com"));
    }

    @Test
    void should_returnUnauthorized_when_getMeWithoutToken() throws Exception {
        mockMvc.perform(get("/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }
}
