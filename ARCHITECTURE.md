# ARCHITECTURE.md — Finora

Dokumen ini mendefinisikan struktur layer, pattern, dan aturan komunikasi antar-layer di backend Finora.

---

## 1. Layered Architecture

```
Controller  →  Application Service  →  Repository  →  Database
     ↓                  ↓
    DTO              Domain/Entity
     ↓                  ↓
  Mapper  ←────────────┘
```

**Aturan arah dependency (WAJIB):**
- Controller **hanya** boleh manggil Service. Tidak boleh manggil Repository langsung.
- Service **tidak boleh** tau apapun soal HTTP (no `HttpServletRequest`, no `@RequestParam` di service).
- Entity **tidak boleh** keluar dari Service layer. Yang keluar ke Controller/Client selalu DTO.
- Repository **hanya** berisi query, tidak ada business logic di dalamnya.

---

## 2. Package Structure per Fitur (feature-based, bukan layer-based)

```
src/main/java/com/finora/
├── account/
│   ├── AccountController.java
│   ├── AccountService.java
│   ├── AccountRepository.java
│   ├── Account.java                 (entity)
│   ├── dto/
│   │   ├── AccountRequest.java      (record)
│   │   ├── AccountResponse.java     (record)
│   │   └── AccountMapper.java       (MapStruct interface)
│   └── AccountType.java             (enum)
│
├── transaction/
│   ├── TransactionController.java
│   ├── TransactionService.java
│   ├── TransactionRepository.java
│   ├── Transaction.java
│   ├── dto/
│   └── TransactionType.java
│
├── ... (pattern sama untuk category, budget, recurring, forecast, gamification, auth)
│
└── common/
    ├── dto/
    │   ├── ApiResponse.java
    │   └── PageResponse.java
    ├── exception/
    │   ├── GlobalExceptionHandler.java
    │   ├── ResourceNotFoundException.java
    │   ├── InsufficientBalanceException.java
    │   └── BusinessRuleException.java
    ├── config/
    │   ├── SecurityConfig.java
    │   ├── OpenApiConfig.java
    │   └── SchedulerConfig.java
    └── security/
        ├── JwtService.java
        ├── JwtAuthFilter.java
        └── CurrentUser.java          (helper ambil user dari SecurityContext)
```

**Kenapa feature-based, bukan layer-based (`controllers/`, `services/`, `repositories/` terpisah):** karena lebih gampang dikasih ke agent per-task — cukup kasih 1 folder fitur, gak perlu buka banyak folder buat 1 context.

---

## 3. Response Wrapper Standar

Semua endpoint HARUS mengembalikan bentuk ini:

```java
public record ApiResponse<T>(
    boolean success,
    T data,
    String message,
    Instant timestamp
) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> success(T data, String message) {
        return new ApiResponse<>(true, data, message, Instant.now());
    }

    public static ApiResponse<Void> error(String message) {
        return new ApiResponse<>(false, null, message, Instant.now());
    }
}
```

Untuk list dengan pagination, bungkus data dengan `PageResponse<T>`:

```java
public record PageResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {}
```

---

## 4. Exception Handling

Satu `GlobalExceptionHandler` (`@RestControllerAdvice`) untuk semua exception. Jangan bikin try-catch manual di Controller/Service untuk hal yang bisa di-handle global.

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ApiResponse<Void>> handleInsufficientBalance(InsufficientBalanceException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {
        // kumpulkan semua field error jadi map field -> message
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        // log full stack trace, return generic message ke client (jangan leak internal detail)
    }
}
```

Custom exception naming: `{Konteks}Exception`, extend `RuntimeException`, taruh di `common/exception/`.

---

## 5. DTO & Mapper Pattern

- Request/Response DTO **selalu `record`**, bukan class biasa.
- Mapping Entity ↔ DTO pakai **MapStruct** (`@Mapper(componentModel = "spring")`), jangan manual mapping berulang-ulang di service.
- Validasi taruh di Request DTO pakai anotasi Jakarta Validation.

Contoh:

```java
public record AccountRequest(
    @NotBlank String name,
    @NotNull AccountType accountType,
    @NotNull @DecimalMin("0.0") BigDecimal initialBalance
) {}

public record AccountResponse(
    UUID id,
    String name,
    AccountType accountType,
    BigDecimal balance,
    String currency,
    Instant createdAt
) {}

@Mapper(componentModel = "spring")
public interface AccountMapper {
    AccountResponse toResponse(Account account);
}
```

---

## 6. Service Layer Pattern

- **Concrete class**, bukan interface + implementation, kecuali ada kebutuhan polymorphism yang jelas (contoh valid: strategy berbeda untuk tiap tipe forecast).
- Constructor injection (pakai Lombok `@RequiredArgsConstructor` boleh, tapi field harus `private final`).
- Method service menerima/mengembalikan DTO atau primitive, bukan Entity, kecuali dipanggil dari service lain di package yang sama.
- Transaksi finansial (perubahan saldo) WAJIB `@Transactional` di level Service, bukan di Controller.

```java
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final TransactionMapper mapper;

    @Transactional
    public TransactionResponse createExpense(UUID userId, TransactionRequest request) {
        Account account = accountRepository.findByIdAndUserId(request.accountId(), userId)
            .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        if (account.getBalance().compareTo(request.amount()) < 0) {
            throw new InsufficientBalanceException("Saldo tidak cukup");
        }

        account.setBalance(account.getBalance().subtract(request.amount()));
        // simpan transaction, repository.save otomatis flush karena masih dalam transaction
        ...
    }
}
```

---

## 7. Security Layer (ringkas — detail di implementasi nanti)

- Stateless JWT, bukan session-based.
- `JwtAuthFilter` extract user dari token, taruh di `SecurityContext`.
- Controller ambil current user lewat helper `CurrentUser` (bukan parsing token manual di tiap controller).
- Semua endpoint selain `/auth/**` wajib authenticated by default (deny by default, whitelist eksplisit untuk endpoint publik).
- Setiap query yang scoped ke user **wajib** filter `user_id` di level repository (`findByIdAndUserId`, bukan `findById` lalu cek manual) untuk mencegah IDOR (user A akses data user B lewat tebak ID).

---

## 8. Scheduler (untuk Recurring Transaction)

```java
@Component
@RequiredArgsConstructor
public class RecurringTransactionScheduler {

    @Scheduled(cron = "0 0 1 * * *") // jam 1 pagi setiap hari
    public void processRecurringTransactions() {
        // ambil semua recurring_transactions WHERE next_run_date <= today AND is_active = true
        // generate transaction baru
        // update next_run_date sesuai frequency
    }
}
```

Aturan: logic generate transaksi dari recurring HARUS lewat `TransactionService` yang sama dengan yang dipakai endpoint manual — jangan duplikasi logic insert transaksi.

---

## 9. Testing Expectation per Layer

| Layer | Jenis test | Tools |
|---|---|---|
| Service | Unit test, mock repository | JUnit 5 + Mockito |
| Repository | Integration test dengan DB nyata | Testcontainers (PostgreSQL) |
| Controller | Slice test | `@WebMvcTest` + MockMvc |
| End-to-end kritis (transfer, budget alert) | Integration test full context | `@SpringBootTest` + Testcontainers |

Minimal requirement Fase 1: **setiap Service wajib punya unit test untuk happy path + minimal 1 edge case** (contoh: saldo tidak cukup, resource tidak ditemukan).