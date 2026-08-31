package com.finora.account;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finora.account.dto.*;
import com.finora.common.config.SecurityConfig;
import com.finora.common.config.WebMvcConfig;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.ResourceNotFoundException;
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

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, CurrentUserArgumentResolver.class, WebMvcConfig.class})
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AccountService accountService;

    @MockBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken getMockAuth(UUID userId) {
        return new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
    }

    @Test
    void should_createAccount_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        AccountRequest request = new AccountRequest("BCA", AccountType.BANK, BigDecimal.valueOf(500000));
        AccountResponse response = new AccountResponse(UUID.randomUUID(), "BCA", AccountType.BANK, BigDecimal.valueOf(500000), "IDR", null);

        when(accountService.createAccount(eq(userId), any(AccountRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/accounts")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Account berhasil dibuat"))
                .andExpect(jsonPath("$.data.name").value("BCA"))
                .andExpect(jsonPath("$.data.balance").value(500000));
    }

    @Test
    void should_returnBadRequest_when_createAccountRequestInvalid() throws Exception {
        UUID userId = UUID.randomUUID();
        AccountRequest request = new AccountRequest("", null, BigDecimal.valueOf(-100));

        mockMvc.perform(post("/v1/accounts")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.name").exists())
                .andExpect(jsonPath("$.data.accountType").exists())
                .andExpect(jsonPath("$.data.initialBalance").exists());
    }

    @Test
    void should_returnUnauthorized_when_createAccountWithoutToken() throws Exception {
        AccountRequest request = new AccountRequest("BCA", AccountType.BANK, BigDecimal.valueOf(500000));

        mockMvc.perform(post("/v1/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void should_getAllAccounts_when_authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        AccountResponse accountResponse = new AccountResponse(UUID.randomUUID(), "BCA", AccountType.BANK, BigDecimal.valueOf(500000), "IDR", null);

        when(accountService.getAllAccounts(userId)).thenReturn(List.of(accountResponse));

        mockMvc.perform(get("/v1/accounts")
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].name").value("BCA"))
                .andExpect(jsonPath("$.data[0].balance").value(500000));
    }

    @Test
    void should_getAccountById_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        AccountResponse accountResponse = new AccountResponse(accountId, "BCA", AccountType.BANK, BigDecimal.valueOf(500000), "IDR", null);

        when(accountService.getAccountById(userId, accountId)).thenReturn(accountResponse);

        mockMvc.perform(get("/v1/accounts/{id}", accountId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(accountId.toString()))
                .andExpect(jsonPath("$.data.name").value("BCA"));
    }

    @Test
    void should_returnNotFound_when_getAccountNotOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        when(accountService.getAccountById(userId, accountId))
                .thenThrow(new ResourceNotFoundException("Account tidak ditemukan"));

        mockMvc.perform(get("/v1/accounts/{id}", accountId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Account tidak ditemukan"));
    }

    @Test
    void should_updateAccount_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        AccountRequest request = new AccountRequest("BCA Baru", AccountType.BANK, BigDecimal.valueOf(500000));
        AccountResponse response = new AccountResponse(accountId, "BCA Baru", AccountType.BANK, BigDecimal.valueOf(500000), "IDR", null);

        when(accountService.updateAccount(eq(userId), eq(accountId), any(AccountRequest.class))).thenReturn(response);

        mockMvc.perform(put("/v1/accounts/{id}", accountId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Account diperbarui"))
                .andExpect(jsonPath("$.data.name").value("BCA Baru"));
    }

    @Test
    void should_deleteAccount_when_authenticatedAndNoTransactions() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        doNothing().when(accountService).deleteAccount(userId, accountId);

        mockMvc.perform(delete("/v1/accounts/{id}", accountId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Account berhasil dihapus"));

        verify(accountService).deleteAccount(userId, accountId);
    }

    @Test
    void should_returnConflict_when_deleteAccountWithTransactions() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        doThrow(new BusinessRuleException("Account tidak bisa dihapus karena memiliki transaksi terkait. Silakan bersihkan transaksi terlebih dahulu."))
                .when(accountService).deleteAccount(userId, accountId);

        mockMvc.perform(delete("/v1/accounts/{id}", accountId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Account tidak bisa dihapus karena memiliki transaksi terkait. Silakan bersihkan transaksi terlebih dahulu."));
    }
}
