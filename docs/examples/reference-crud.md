# reference-crud.md — Contoh Pattern CRUD Lengkap (Account)

File ini adalah **contoh konkret** 1 module CRUD lengkap dari Controller sampai Test. Agent WAJIB mengikuti pattern persis seperti ini untuk fitur lain (Category, Budget, dll) — ganti nama domain, logic tetap ikut struktur yang sama.

Domain contoh: **Account**

---

## 1. Entity

```java
package com.finora.account;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false)
    private AccountType accountType;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal balance;

    @Column(nullable = false)
    private String currency;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
```

```java
package com.finora.account;

public enum AccountType {
    BANK, EWALLET, CASH
}
```

---

## 2. DTO

```java
package com.finora.account.dto;

import com.finora.account.AccountType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AccountRequest(
    @NotBlank(message = "Nama akun wajib diisi")
    String name,

    @NotNull(message = "Tipe akun wajib dipilih")
    AccountType accountType,

    @NotNull
    @DecimalMin(value = "0.0", message = "Saldo awal tidak boleh negatif")
    BigDecimal initialBalance
) {}
```

```java
package com.finora.account.dto;

import com.finora.account.AccountType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
    UUID id,
    String name,
    AccountType accountType,
    BigDecimal balance,
    String currency,
    Instant createdAt
) {}
```

---

## 3. Mapper

```java
package com.finora.account.dto;

import com.finora.account.Account;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AccountMapper {
    AccountResponse toResponse(Account account);
}
```

---

## 4. Repository

```java
package com.finora.account;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByIdAndUserId(UUID id, UUID userId);

    List<Account> findAllByUserId(UUID userId);
}
```

---

## 5. Service

```java
package com.finora.account;

import com.finora.account.dto.*;
import com.finora.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;

    @Transactional
    public AccountResponse createAccount(UUID userId, AccountRequest request) {
        Account account = Account.builder()
            .userId(userId)
            .name(request.name())
            .accountType(request.accountType())
            .balance(request.initialBalance())
            .currency("IDR")
            .build();

        Account saved = accountRepository.save(account);
        return accountMapper.toResponse(saved);
    }

    public List<AccountResponse> getAllAccounts(UUID userId) {
        return accountRepository.findAllByUserId(userId).stream()
            .map(accountMapper::toResponse)
            .toList();
    }

    public AccountResponse getAccountById(UUID userId, UUID accountId) {
        Account account = findOwnedAccountOrThrow(userId, accountId);
        return accountMapper.toResponse(account);
    }

    @Transactional
    public AccountResponse updateAccount(UUID userId, UUID accountId, AccountRequest request) {
        Account account = findOwnedAccountOrThrow(userId, accountId);
        account.setName(request.name());
        account.setAccountType(request.accountType());
        // balance TIDAK diupdate lewat endpoint ini — balance hanya berubah lewat transaksi
        return accountMapper.toResponse(account);
    }

    @Transactional
    public void deleteAccount(UUID userId, UUID accountId) {
        Account account = findOwnedAccountOrThrow(userId, accountId);
        accountRepository.delete(account);
    }

    private Account findOwnedAccountOrThrow(UUID userId, UUID accountId) {
        return accountRepository.findByIdAndUserId(accountId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Account tidak ditemukan"));
    }
}
```

---

## 6. Controller

```java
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
@RequestMapping("/api/v1/accounts")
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
        return ResponseEntity.ok(ApiResponse.success(accountService.getAllAccounts(userId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountResponse>> getById(
            @PathVariable UUID id, @CurrentUser UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(accountService.getAccountById(userId, id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody AccountRequest request,
            @CurrentUser UUID userId) {
        return ResponseEntity.ok(
            ApiResponse.success(accountService.updateAccount(userId, id, request), "Account diperbarui"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @CurrentUser UUID userId) {
        accountService.deleteAccount(userId, id);
        return ResponseEntity.noContent().build();
    }
}
```

---

## 7. Test (Service layer)

```java
package com.finora.account;

import com.finora.account.dto.*;
import com.finora.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private AccountMapper accountMapper;
    @InjectMocks private AccountService accountService;

    @Test
    void should_createAccount_when_requestValid() {
        UUID userId = UUID.randomUUID();
        AccountRequest request = new AccountRequest("BCA", AccountType.BANK, BigDecimal.valueOf(500000));
        Account savedAccount = Account.builder().id(UUID.randomUUID()).userId(userId).name("BCA").build();
        AccountResponse expectedResponse = new AccountResponse(
            savedAccount.getId(), "BCA", AccountType.BANK, BigDecimal.valueOf(500000), "IDR", null);

        when(accountRepository.save(any())).thenReturn(savedAccount);
        when(accountMapper.toResponse(savedAccount)).thenReturn(expectedResponse);

        AccountResponse result = accountService.createAccount(userId, request);

        assertThat(result.name()).isEqualTo("BCA");
    }

    @Test
    void should_throwResourceNotFoundException_when_accountNotOwnedByUser() {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountById(userId, accountId))
            .isInstanceOf(ResourceNotFoundException.class);
    }
}
```

---

## Cara pakai file ini

Kalau membuat fitur baru (misal `Budget`), ikuti persis 7 langkah di atas dengan urutan yang sama:
```
1. Entity + enum terkait
2. DTO (Request + Response)
3. Mapper (MapStruct)
4. Repository
5. Service (dengan @Transactional di mana perlu)
6. Controller (tipis, cuma delegasi ke service)
7. Test service layer (happy path + minimal 1 edge case)
```

Ganti nama domain, sesuaikan field & business rule sesuai `docs/features/{nama-fitur}.md`, tapi **struktur dan pattern tetap sama** seperti contoh ini.