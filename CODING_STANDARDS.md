# CODING_STANDARDS.md — Finora

Aturan teknis penulisan kode. Berlaku untuk semua fitur, semua layer.

---

## 1. Konvensi Umum

- Java 21, gunakan fitur modern secukupnya: `record`, `var` (untuk lokal variable yang tipe-nya jelas dari konteks), pattern matching `switch` kalau relevan.
- Satu class = satu tanggung jawab. Kalau service class > ±200 baris, pertimbangkan pecah jadi helper/sub-service.
- Bahasa penamaan (class, method, variable): **Inggris**. Komentar/dokumentasi boleh Indonesia.
- Package name: lowercase, tanpa underscore (`transaction`, bukan `Transaction` atau `transactions_module`).

---

## 2. DTO

- **Selalu `record`**, tidak pernah class biasa untuk Request/Response DTO.
- Penamaan: `{Domain}Request`, `{Domain}Response`. Kalau ada variasi, spesifik: `AccountCreateRequest`, `AccountUpdateRequest` (jangan generic `AccountDto` menampung banyak use case beda).
- Validasi taruh di DTO, bukan manual di Service:

```java
public record TransactionRequest(
    @NotNull UUID accountId,
    UUID categoryId,
    @NotNull TransactionType type,
    @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
    @Size(max = 255) String description,
    @NotNull @PastOrPresent LocalDateTime transactionDate
) {}
```

- Nested/related object di response: gunakan DTO ringkas (summary), jangan embed full response object lain kecuali memang perlu.

---

## 3. Entity

- Lombok yang boleh dipakai: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder`.
- **JANGAN pakai `@Data`** di Entity — bahaya karena auto-generate `equals()`/`hashCode()`/`toString()` yang bisa infinite loop di relasi bidirectional dan expose data sensitif di log.
- ID selalu `UUID`, generate pakai `@GeneratedValue(strategy = GenerationType.UUID)` atau set manual di service sebelum save (pilih salah satu, konsisten di semua entity — default: biarkan Hibernate generate).
- Relasi: default **`FetchType.LAZY`** untuk `@ManyToOne`/`@OneToOne`, jangan `EAGER` kecuali ada alasan performa spesifik.
- Uang: `BigDecimal`, kolom `@Column(precision = 19, scale = 2)`.
- Setiap entity: `createdAt` (`@CreationTimestamp`), `updatedAt` (`@UpdateTimestamp`) kecuali entity yang memang immutable-log (misal audit log Fase 2).

```java
@Entity
@Table(name = "accounts")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String name;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal balance;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
```

---

## 4. Service

- Naming: `{Domain}Service` (concrete class, bukan interface+impl — lihat `ARCHITECTURE.md` bagian 6).
- Method naming jelas dan berbasis aksi: `createAccount`, `getAccountById`, `transferBetweenAccounts` — bukan generic `process()` atau `handle()`.
- Semua method service yang scoped ke user WAJIB menerima `userId` sebagai parameter eksplisit (jangan ambil dari `SecurityContext` di dalam service — itu tanggung jawab controller/helper `CurrentUser`).
- Lempar custom exception yang spesifik (`ResourceNotFoundException`, `InsufficientBalanceException`), jangan generic `RuntimeException("error")`.

---

## 5. Controller

- Endpoint pattern REST standar: `/api/v1/{resource}` (plural), method HTTP sesuai aksi (`GET`, `POST`, `PUT`/`PATCH`, `DELETE`).
- Controller **tipis** — cuma terima request, panggil 1 method service, bungkus hasil ke `ApiResponse`, return. Tidak ada logic di controller.
- Selalu return `ResponseEntity<ApiResponse<T>>` dengan HTTP status yang tepat (`201` untuk create, `200` untuk get/update, `204` untuk delete tanpa body).

```java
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
            .body(ApiResponse.success(response, "Account created"));
    }
}
```

---

## 6. Repository

- Extend `JpaRepository<Entity, UUID>`.
- Query method scoped-user selalu eksplisit include `userId`: `findByIdAndUserId(UUID id, UUID userId)` — jangan `findById` lalu cek kepemilikan manual di service (rawan lupa, rawan IDOR).
- Query kompleks (join, aggregation untuk forecast/report) pakai `@Query` dengan JPQL, atau native query kalau JPQL tidak cukup — taruh alasan pakai native query di komentar.

---

## 7. Enum

- Semua enum domain (`AccountType`, `TransactionType`, `RecurringFrequency`, dll) taruh di package fitur masing-masing, bukan folder `common/enums` terpusat.
- Simpan ke DB sebagai `STRING` (`@Enumerated(EnumType.STRING)`), **jangan `ORDINAL`** (rawan geser makna kalau enum berubah urutan).

---

## 8. Testing

- Nama test method: `should_{expectedBehavior}_when_{condition}`, contoh: `should_throwException_when_balanceInsufficient`.
- Struktur test: Arrange-Act-Assert, dipisah dengan baris kosong (tanpa perlu komentar `// arrange` dst kalau sudah jelas).
- Mock hanya dependency eksternal (repository, service lain), jangan mock objek value/DTO.

---

## 9. Yang Dilarang

```
❌ System.out.println() untuk debugging — pakai logger (SLF4J)
❌ Magic number/string — pakai constant atau enum
❌ Catch generic Exception lalu diabaikan (empty catch block)
❌ Business logic di Controller
❌ Query N+1 (perhatikan fetch join kalau butuh relasi di list endpoint)
❌ Hardcode config (URL, secret, dll) — selalu lewat application.yml + environment variable
❌ Double/float untuk representasi uang
```
