# CLAUDE.md — Finora Backend

Dokumen ini adalah **kontrak utama** antara developer dan AI coding agent.
Agent WAJIB membaca file ini di awal setiap sesi sebelum melakukan perubahan apapun.

File ini hanya berisi **aturan dan index**. Detail teknis ada di file terpisah (lihat bagian "Peta Dokumentasi").

---

## 1. Tentang Project

**Nama:** Finora — Personal Finance & Cashflow Intelligence Platform
**Tujuan:** Aplikasi manajemen keuangan pribadi (multi-account, transaksi, budget, recurring transaction, cashflow forecast) dengan sentuhan gamifikasi ringan.

**Scope saat ini: FASE 1 saja.**
Jangan implementasi fitur di luar daftar berikut kecuali diminta eksplisit:

```
Auth (register, login, JWT)
Account (multi-account, transfer antar-account)
Transaction (income, expense, transfer)
Category (predefined + custom)
Budget (per kategori, per bulan, dengan alert)
Recurring Transaction (scheduled auto-generate)
Cashflow Forecast (proyeksi saldo 7/14/30 hari)
Gamifikasi ringan (streak mencatat harian, badge sederhana)
```

**JANGAN implementasi dulu** (masuk Fase 2, tunggu instruksi eksplisit):
```
Double-entry ledger
Idempotency key
Audit trail
Debt payoff simulator (Snowball/Avalanche)
Financial health score
Optimistic/pessimistic locking lanjutan
```

---

## 2. Tech Stack (FIXED — jangan diganti tanpa persetujuan)

| Layer | Teknologi |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3.x |
| Build tool | Maven |
| Database | PostgreSQL 16 |
| Migration | Flyway |
| ORM | Spring Data JPA (Hibernate) |
| Security | Spring Security + JWT |
| Validation | Jakarta Bean Validation |
| Testing | JUnit 5, Mockito, Testcontainers |
| Docs | springdoc-openapi |
| Scheduler | Spring `@Scheduled` |
| Mapper | MapStruct (bukan manual mapping, bukan ModelMapper) |

Agent **tidak boleh** menambah dependency baru tanpa menyebutkan alasan eksplisit ke developer terlebih dahulu.

---

## 3. Tools & Skill yang Terpasang

| Tool | Fungsi | Wajib dipakai kapan |
|---|---|---|
| **context7** (MCP) | Ambil dokumentasi resmi versi terbaru untuk Spring Boot, library Java, dependency lain | SEBELUM menulis kode yang pakai API/library yang jarang dipakai, atau kalau ragu apakah suatu method/annotation masih valid di versi yang dipakai project ini. Jangan asal generate dari memori training kalau ada context7 tersedia — ini mencegah halusinasi versi API. |
| **ui-ux-pro-max** (skill) | Constraint desain UI biar tidak generik/AI slop | SETIAP kali mengerjakan task frontend/UI. Dipakai BERSAMA `DESIGN.md` — `DESIGN.md` adalah identitas visual project ini, skill ini adalah "taste" umum. `DESIGN.md` menang kalau ada konflik aturan. |

Aturan pemakaian context7: kalau agent tidak yakin soal signature method, annotation, atau config terbaru dari Spring Boot/library terkait, **cek context7 dulu** sebelum menulis kode — jangan menebak dari training data yang bisa saja outdated.

---

## 4. Absolute Rules

Aturan ini berlaku di semua layer, semua fitur, tanpa pengecualian:

1. **Jangan expose Entity langsung ke Controller.** Selalu lewat DTO (`record`).
2. **Constructor injection wajib.** Jangan pakai `@Autowired` di field.
3. **Service konkret, bukan interface+impl**, kecuali ada kebutuhan polymorphism yang jelas (misal strategy pattern untuk forecast).
4. **Semua write operation ke saldo/akun wajib `@Transactional`.**
5. **Jangan pakai `ddl-auto: update`.** Semua perubahan schema lewat Flyway migration.
6. **Response API selalu pakai wrapper `ApiResponse<T>`** (lihat ARCHITECTURE.md).
7. **Validasi input di DTO** (`@NotNull`, `@Valid`, dll), bukan manual if-else di service.
8. **Jangan generate fitur di luar scope Fase 1** meskipun "kelihatan mudah ditambahkan".
9. **Setiap fitur baru wajib ada unit test service layer minimal.**
10. **Jangan ubah keputusan arsitektur yang sudah difinalkan** tanpa alasan eksplisit — cek `DECISIONS.md` kalau ragu.
11. **Uang/nominal selalu pakai `BigDecimal`**, jangan `double`/`float`.
12. **Semua tanggal/waktu pakai `Instant` atau `LocalDateTime` sesuai konteks** (transaksi historis: `LocalDateTime` dengan timezone Asia/Jakarta; audit/system time: `Instant`).

---

## 5. Development Workflow

Setiap kali mengerjakan task, agent WAJIB mengikuti urutan ini:

```
1. Baca CLAUDE.md (file ini)
2. Baca file relevan sesuai tabel "Peta Dokumentasi" di bawah
3. Cek apakah ada pattern serupa di docs/examples/reference-crud.md — ikuti pattern itu
4. Implementasi HANYA untuk 1 layer/1 fitur dalam satu kali jalan (jangan lompat)
5. Tulis test untuk layer yang baru dibuat
6. Jalankan test (./mvnw test)
7. Laporkan: file yang diubah, hasil test, dan asumsi yang diambil (jika ada)
8. STOP — tunggu review sebelum lanjut ke layer berikutnya
```

Jangan mengerjakan Entity → Service → Controller → Test sekaligus dalam satu response tanpa checkpoint, kecuali diminta eksplisit.

---

## 6. Peta Dokumentasi

| Task | Baca file |
|---|---|
| Desain/ubah tabel database | `DATABASE.md` |
| Bikin endpoint baru | `API_SPEC.md`, `ARCHITECTURE.md` |
| Aturan penulisan kode | `CODING_STANDARDS.md` |
| Styling/UI (frontend) | `DESIGN.md` |
| Fitur spesifik | `docs/features/<nama-fitur>.md` |
| Keputusan arsitektur yang sudah final | `DECISIONS.md` |
| Contoh pattern CRUD lengkap | `docs/examples/reference-crud.md` |
| Checklist sebelum fitur dianggap selesai | `docs/features/FEATURE_TEMPLATE.md` |

*(File yang belum ada akan dibuat menyusul — jangan berasumsi isinya kalau file belum dibuat.)*

---

## 7. Commands

```bash
# Run aplikasi
./mvnw spring-boot:run

# Run semua test
./mvnw test

# Run test 1 class
./mvnw test -Dtest=TransactionServiceTest

# Migration baru (buat file manual di src/main/resources/db/migration)
# Format nama: V{n}__{deskripsi_snake_case}.sql

# Build
./mvnw clean package

# Cek dependency tree
./mvnw dependency:tree
```

---

## 8. Project Structure (ringkas)

```
src/main/java/com/finora/
├── account/
├── transaction/
├── category/
├── budget/
├── recurring/
├── forecast/
├── gamification/
├── auth/
├── common/
│   ├── dto/          (ApiResponse, PageResponse, dll)
│   ├── exception/    (GlobalExceptionHandler, custom exceptions)
│   ├── config/        (SecurityConfig, OpenApiConfig, dll)
│   └── util/
└── FinoraApplication.java
```

Detail lengkap package-per-fitur ada di `ARCHITECTURE.md`.

---

## 9. Kalau ragu

Kalau instruksi ambigu atau spec belum ada di dokumentasi:
- **Jangan menebak lalu langsung implementasi.**
- Tanyakan ke developer, ATAU
- Tulis asumsi secara eksplisit di laporan sebelum lanjut coding.
