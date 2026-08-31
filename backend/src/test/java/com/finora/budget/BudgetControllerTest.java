package com.finora.budget;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finora.common.config.SecurityConfig;
import com.finora.common.config.WebMvcConfig;
import com.finora.common.exception.DuplicateBudgetException;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.common.security.CurrentUserArgumentResolver;
import com.finora.common.security.JwtAuthFilter;
import com.finora.common.security.JwtService;
import com.finora.budget.dto.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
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

@WebMvcTest(BudgetController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, CurrentUserArgumentResolver.class, WebMvcConfig.class})
class BudgetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BudgetService budgetService;

    @MockBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken getMockAuth(UUID userId) {
        return new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
    }

    @Test
    void should_createBudget_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        BudgetRequest request = new BudgetRequest(catId, BigDecimal.valueOf(1500000));
        BudgetResponse response = new BudgetResponse(UUID.randomUUID(), userId, catId, BigDecimal.valueOf(1500000), "MONTHLY", LocalDate.now(), LocalDate.now(), Instant.now());

        when(budgetService.createBudget(eq(userId), any(BudgetRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/budgets")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Budget berhasil dibuat"))
                .andExpect(jsonPath("$.data.amountLimit").value(1500000));
    }

    @Test
    void should_returnBadRequest_when_createBudgetRequestInvalid() throws Exception {
        UUID userId = UUID.randomUUID();
        // Null categoryId, invalid amountLimit
        BudgetRequest request = new BudgetRequest(null, BigDecimal.valueOf(-100));

        mockMvc.perform(post("/v1/budgets")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.categoryId").exists())
                .andExpect(jsonPath("$.data.amountLimit").exists());
    }

    @Test
    void should_returnConflict_when_duplicateBudget() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        BudgetRequest request = new BudgetRequest(catId, BigDecimal.valueOf(1500000));

        when(budgetService.createBudget(eq(userId), any(BudgetRequest.class)))
                .thenThrow(new DuplicateBudgetException("Budget untuk kategori ini di periode berjalan sudah ada"));

        mockMvc.perform(post("/v1/budgets")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Budget untuk kategori ini di periode berjalan sudah ada"));
    }

    @Test
    void should_getAllBudgets_when_authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        BudgetResponse response = new BudgetResponse(UUID.randomUUID(), userId, catId, BigDecimal.valueOf(1500000), "MONTHLY", LocalDate.now(), LocalDate.now(), Instant.now());

        when(budgetService.getAllBudgets(eq(userId), any())).thenReturn(List.of(response));

        mockMvc.perform(get("/v1/budgets")
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].amountLimit").value(1500000));
    }

    @Test
    void should_getBudgetSummary_when_authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        BudgetSummaryResponse summary = new BudgetSummaryResponse(UUID.randomUUID(), UUID.randomUUID(), "Makanan", BigDecimal.valueOf(1500000), BigDecimal.valueOf(300000), BigDecimal.valueOf(1200000), 20.0, "normal");

        when(budgetService.getBudgetSummary(userId)).thenReturn(List.of(summary));

        mockMvc.perform(get("/v1/budgets/summary")
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].categoryName").value("Makanan"))
                .andExpect(jsonPath("$.data[0].spent").value(300000));
    }

    @Test
    void should_getBudgetById_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        BudgetSummaryResponse summary = new BudgetSummaryResponse(budgetId, UUID.randomUUID(), "Makanan", BigDecimal.valueOf(1500000), BigDecimal.valueOf(300000), BigDecimal.valueOf(1200000), 20.0, "normal");

        when(budgetService.getBudgetById(userId, budgetId)).thenReturn(summary);

        mockMvc.perform(get("/v1/budgets/{id}", budgetId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(budgetId.toString()));
    }

    @Test
    void should_returnNotFound_when_budgetNotExistOrNotOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();

        when(budgetService.getBudgetById(userId, budgetId))
                .thenThrow(new ResourceNotFoundException("Budget tidak ditemukan"));

        mockMvc.perform(get("/v1/budgets/{id}", budgetId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Budget tidak ditemukan"));
    }

    @Test
    void should_updateBudget_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        BudgetRequest request = new BudgetRequest(catId, BigDecimal.valueOf(2000000));
        BudgetResponse response = new BudgetResponse(budgetId, userId, catId, BigDecimal.valueOf(2000000), "MONTHLY", LocalDate.now(), LocalDate.now(), Instant.now());

        when(budgetService.updateBudget(eq(userId), eq(budgetId), any(BudgetRequest.class))).thenReturn(response);

        mockMvc.perform(put("/v1/budgets/{id}", budgetId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Budget diperbarui"))
                .andExpect(jsonPath("$.data.amountLimit").value(2000000));
    }

    @Test
    void should_deleteBudget_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();

        doNothing().when(budgetService).deleteBudget(userId, budgetId);

        mockMvc.perform(delete("/v1/budgets/{id}", budgetId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Budget berhasil dihapus"));

        verify(budgetService).deleteBudget(userId, budgetId);
    }
}
