package com.finora.recurring;

import com.finora.common.dto.ApiResponse;
import com.finora.common.security.CurrentUser;
import com.finora.recurring.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/recurring-transactions")
@RequiredArgsConstructor
public class RecurringTransactionController {

    private final RecurringTransactionService recurringTransactionService;

    @PostMapping
    public ResponseEntity<ApiResponse<RecurringResponse>> create(
            @Valid @RequestBody RecurringRequest request,
            @CurrentUser UUID userId) {
        RecurringResponse response = recurringTransactionService.createRecurring(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Recurring transaction berhasil dijadwalkan"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<RecurringResponse>>> getAll(
            @CurrentUser UUID userId) {
        List<RecurringResponse> responses = recurringTransactionService.getAllRecurring(userId);
        return ResponseEntity.ok(ApiResponse.success(responses));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RecurringResponse>> getById(
            @PathVariable UUID id,
            @CurrentUser UUID userId) {
        RecurringResponse response = recurringTransactionService.getRecurringById(userId, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<RecurringResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody RecurringRequest request,
            @CurrentUser UUID userId) {
        RecurringResponse response = recurringTransactionService.updateRecurring(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Recurring transaction diperbarui"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @CurrentUser UUID userId) {
        recurringTransactionService.deleteRecurring(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Recurring transaction berhasil dihapus"));
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ApiResponse<RecurringResponse>> toggle(
            @PathVariable UUID id,
            @CurrentUser UUID userId) {
        RecurringResponse response = recurringTransactionService.toggleRecurring(userId, id);
        String statusMsg = response.isActive() ? "Recurring transaction diaktifkan kembali" : "Recurring transaction dinonaktifkan";
        return ResponseEntity.ok(ApiResponse.success(response, statusMsg));
    }
}
