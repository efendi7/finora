package com.finora.account;

import com.finora.account.dto.*;
import com.finora.common.dto.ApiResponse;
import com.finora.common.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<ApiResponse<AccountResponse>> create(
            @Valid @RequestBody AccountRequest request,
            @CurrentUser UUID userId) {
        AccountResponse response = accountService.createAccount(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Account berhasil dibuat"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getAll(@CurrentUser UUID userId) {
        List<AccountResponse> response = accountService.getAllAccounts(userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountResponse>> getById(
            @PathVariable UUID id,
            @CurrentUser UUID userId) {
        AccountResponse response = accountService.getAccountById(userId, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody AccountRequest request,
            @CurrentUser UUID userId) {
        AccountResponse response = accountService.updateAccount(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Account diperbarui"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @CurrentUser UUID userId) {
        accountService.deleteAccount(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Account berhasil dihapus"));
    }
}
