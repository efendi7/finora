package com.finora.transaction;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finora.common.config.SecurityConfig;
import com.finora.common.config.WebMvcConfig;
import com.finora.common.exception.InsufficientBalanceException;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.common.security.CurrentUserArgumentResolver;
import com.finora.common.security.JwtAuthFilter;
import com.finora.common.security.JwtService;
import com.finora.transaction.dto.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

@WebMvcTest(TransactionController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, CurrentUserArgumentResolver.class, WebMvcConfig.class})
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TransactionService transactionService;

    @MockBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken getMockAuth(UUID userId) {
        return new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
    }

    @Test
    void should_createTransaction_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        TransactionRequest request = new TransactionRequest(accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(400), LocalDateTime.now().minusHours(1), "Makan");
        TransactionResponse response = new TransactionResponse(UUID.randomUUID(), accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(400), "Makan", LocalDateTime.now().minusHours(1), null);

        when(transactionService.createTransaction(eq(userId), any(TransactionRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/transactions")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Transaksi berhasil dicatat"))
                .andExpect(jsonPath("$.data.amount").value(400))
                .andExpect(jsonPath("$.data.type").value("EXPENSE"));
    }

    @Test
    void should_returnBadRequest_when_createTransactionRequestInvalid() throws Exception {
        UUID userId = UUID.randomUUID();
        TransactionRequest request = new TransactionRequest(null, null, null, null, BigDecimal.valueOf(-10), LocalDateTime.now().plusDays(1), "Invalid");

        mockMvc.perform(post("/v1/transactions")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.accountId").exists())
                .andExpect(jsonPath("$.data.type").exists())
                .andExpect(jsonPath("$.data.amount").exists())
                .andExpect(jsonPath("$.data.transactionDate").exists());
    }

    @Test
    void should_returnUnprocessableEntity_when_insufficientBalance() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        TransactionRequest request = new TransactionRequest(accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(4000), LocalDateTime.now().minusHours(1), "Makan");

        when(transactionService.createTransaction(eq(userId), any(TransactionRequest.class)))
                .thenThrow(new InsufficientBalanceException("Saldo tidak cukup"));

        mockMvc.perform(post("/v1/transactions")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Saldo tidak cukup"));
    }

    @Test
    void should_getAllTransactions_when_authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        TransactionResponse response = new TransactionResponse(UUID.randomUUID(), accId, null, null, TransactionType.INCOME, BigDecimal.valueOf(500), "Gaji", LocalDateTime.now(), null);
        Page<TransactionResponse> page = new PageImpl<>(List.of(response));

        when(transactionService.getAllTransactions(eq(userId), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/v1/transactions")
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].amount").value(500))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void should_getTransactionById_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        TransactionResponse response = new TransactionResponse(txId, UUID.randomUUID(), null, null, TransactionType.INCOME, BigDecimal.valueOf(500), "Gaji", LocalDateTime.now(), null);

        when(transactionService.getTransactionById(userId, txId)).thenReturn(response);

        mockMvc.perform(get("/v1/transactions/{id}", txId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(txId.toString()));
    }

    @Test
    void should_returnNotFound_when_getTransactionNotOwnedOrNotExist() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();

        when(transactionService.getTransactionById(userId, txId))
                .thenThrow(new ResourceNotFoundException("Transaksi tidak ditemukan"));

        mockMvc.perform(get("/v1/transactions/{id}", txId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Transaksi tidak ditemukan"));
    }

    @Test
    void should_updateTransaction_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        TransactionRequest request = new TransactionRequest(accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(500), LocalDateTime.now().minusHours(1), "Makan");
        TransactionResponse response = new TransactionResponse(txId, accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(500), "Makan", LocalDateTime.now().minusHours(1), null);

        when(transactionService.updateTransaction(eq(userId), eq(txId), any(TransactionRequest.class))).thenReturn(response);

        mockMvc.perform(put("/v1/transactions/{id}", txId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Transaksi diperbarui"))
                .andExpect(jsonPath("$.data.amount").value(500));
    }

    @Test
    void should_deleteTransaction_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();

        doNothing().when(transactionService).deleteTransaction(userId, txId);

        mockMvc.perform(delete("/v1/transactions/{id}", txId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Transaksi berhasil dihapus"));

        verify(transactionService).deleteTransaction(userId, txId);
    }
}
