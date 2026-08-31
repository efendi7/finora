package com.finora.recurring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finora.common.config.SecurityConfig;
import com.finora.common.config.WebMvcConfig;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.common.security.CurrentUserArgumentResolver;
import com.finora.common.security.JwtAuthFilter;
import com.finora.common.security.JwtService;
import com.finora.transaction.TransactionType;
import com.finora.recurring.dto.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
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

@WebMvcTest(RecurringTransactionController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, CurrentUserArgumentResolver.class, WebMvcConfig.class})
class RecurringTransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RecurringTransactionService recurringTransactionService;

    @MockBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken getMockAuth(UUID userId) {
        return new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
    }

    @Test
    void should_createRecurring_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        
        RecurringRequest request = new RecurringRequest(
                accId, catId, TransactionType.EXPENSE, BigDecimal.valueOf(150000), 
                "Sewa", Frequency.MONTHLY, 5, null
        );
        
        RecurringResponse response = new RecurringResponse(
                UUID.randomUUID(), userId, accId, catId, TransactionType.EXPENSE, 
                BigDecimal.valueOf(150000), "Sewa", Frequency.MONTHLY, 5, 
                LocalDate.now(), null, true
        );

        when(recurringTransactionService.createRecurring(eq(userId), any(RecurringRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/recurring-transactions")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Recurring transaction berhasil dijadwalkan"))
                .andExpect(jsonPath("$.data.amount").value(150000));
    }

    @Test
    void should_returnBadRequest_when_createRecurringRequestInvalid() throws Exception {
        UUID userId = UUID.randomUUID();
        // Null accountId, negative amount, dayOfMonth out of bounds
        RecurringRequest request = new RecurringRequest(
                null, null, null, BigDecimal.valueOf(-100), 
                "Invalid", null, 40, null
        );

        mockMvc.perform(post("/v1/recurring-transactions")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.accountId").exists())
                .andExpect(jsonPath("$.data.amount").exists())
                .andExpect(jsonPath("$.data.dayOfMonth").exists())
                .andExpect(jsonPath("$.data.frequency").exists());
    }

    @Test
    void should_getAllRecurring_when_authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        
        RecurringResponse response = new RecurringResponse(
                UUID.randomUUID(), userId, accId, catId, TransactionType.EXPENSE, 
                BigDecimal.valueOf(150000), "Sewa", Frequency.MONTHLY, 5, 
                LocalDate.now(), null, true
        );

        when(recurringTransactionService.getAllRecurring(userId)).thenReturn(List.of(response));

        mockMvc.perform(get("/v1/recurring-transactions")
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].amount").value(150000));
    }

    @Test
    void should_getRecurringById_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        
        RecurringResponse response = new RecurringResponse(
                recId, userId, UUID.randomUUID(), UUID.randomUUID(), TransactionType.EXPENSE, 
                BigDecimal.valueOf(150000), "Sewa", Frequency.MONTHLY, 5, 
                LocalDate.now(), null, true
        );

        when(recurringTransactionService.getRecurringById(userId, recId)).thenReturn(response);

        mockMvc.perform(get("/v1/recurring-transactions/{id}", recId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(recId.toString()));
    }

    @Test
    void should_returnNotFound_when_recurringNotExistOrNotOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();

        when(recurringTransactionService.getRecurringById(userId, recId))
                .thenThrow(new ResourceNotFoundException("Recurring transaction tidak ditemukan"));

        mockMvc.perform(get("/v1/recurring-transactions/{id}", recId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Recurring transaction tidak ditemukan"));
    }

    @Test
    void should_updateRecurring_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        
        RecurringRequest request = new RecurringRequest(
                accId, catId, TransactionType.EXPENSE, BigDecimal.valueOf(250000), 
                "Sewa Kos", Frequency.MONTHLY, 10, null
        );
        
        RecurringResponse response = new RecurringResponse(
                recId, userId, accId, catId, TransactionType.EXPENSE, 
                BigDecimal.valueOf(250000), "Sewa Kos", Frequency.MONTHLY, 10, 
                LocalDate.now(), null, true
        );

        when(recurringTransactionService.updateRecurring(eq(userId), eq(recId), any(RecurringRequest.class))).thenReturn(response);

        mockMvc.perform(put("/v1/recurring-transactions/{id}", recId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Recurring transaction diperbarui"))
                .andExpect(jsonPath("$.data.amount").value(250000));
    }

    @Test
    void should_deleteRecurring_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();

        doNothing().when(recurringTransactionService).deleteRecurring(userId, recId);

        mockMvc.perform(delete("/v1/recurring-transactions/{id}", recId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Recurring transaction berhasil dihapus"));

        verify(recurringTransactionService).deleteRecurring(userId, recId);
    }

    @Test
    void should_toggleRecurring_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        
        RecurringResponse response = new RecurringResponse(
                recId, userId, UUID.randomUUID(), UUID.randomUUID(), TransactionType.EXPENSE, 
                BigDecimal.valueOf(150000), "Sewa", Frequency.MONTHLY, 5, 
                LocalDate.now(), null, false // Toggled to inactive
        );

        when(recurringTransactionService.toggleRecurring(userId, recId)).thenReturn(response);

        mockMvc.perform(patch("/v1/recurring-transactions/{id}/toggle", recId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Recurring transaction dinonaktifkan"))
                .andExpect(jsonPath("$.data.isActive").value(false));

        verify(recurringTransactionService).toggleRecurring(userId, recId);
    }
}
