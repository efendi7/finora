package com.finora.budget;

import com.finora.common.dto.ApiResponse;
import com.finora.common.security.CurrentUser;
import com.finora.budget.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;

    @PostMapping
    public ResponseEntity<ApiResponse<BudgetResponse>> create(
            @Valid @RequestBody BudgetRequest request,
            @CurrentUser UUID userId) {
        BudgetResponse response = budgetService.createBudget(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Budget berhasil dibuat"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BudgetResponse>>> getAll(
            @RequestParam(required = false) String period,
            @CurrentUser UUID userId) {
        List<BudgetResponse> budgets = budgetService.getAllBudgets(userId, period);
        return ResponseEntity.ok(ApiResponse.success(budgets));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<List<BudgetSummaryResponse>>> getSummary(
            @CurrentUser UUID userId) {
        List<BudgetSummaryResponse> summary = budgetService.getBudgetSummary(userId);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BudgetSummaryResponse>> getById(
            @PathVariable UUID id,
            @CurrentUser UUID userId) {
        BudgetSummaryResponse response = budgetService.getBudgetById(userId, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BudgetResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody BudgetRequest request,
            @CurrentUser UUID userId) {
        BudgetResponse response = budgetService.updateBudget(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Budget diperbarui"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @CurrentUser UUID userId) {
        budgetService.deleteBudget(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Budget berhasil dihapus"));
    }
}
