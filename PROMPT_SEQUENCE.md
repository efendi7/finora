# PROMPT_SEQUENCE.md — Finora

Panduan prompt yang diketikkan ke agent (Claude Code/Antigravity) **secara bertahap**, satu tahap = satu prompt = satu checkpoint. Jangan gabung beberapa tahap dalam satu prompt panjang — itu yang bikin context membengkak dan agent gampang halusinasi.

Prinsip: **1 prompt = 1 layer/1 fitur kecil**, review hasilnya, baru lanjut ke prompt berikutnya.

---

## Tahap 0 — Setup Project

```
Baca CLAUDE.md, ARCHITECTURE.md, DATABASE.md.

Setup project Spring Boot baru sesuai tech stack di CLAUDE.md:
- Java 21, Spring Boot 3.3.x, Maven
- Dependency: Spring Web, Spring Data JPA, Spring Security, PostgreSQL driver,
  Flyway, Validation, Lombok, MapStruct, springdoc-openapi
- Buat application.yml dengan profile default & profile "dev"
- Buat struktur package kosong sesuai ARCHITECTURE.md bagian 2

Jangan buat entity/controller apapun dulu. Cukup setup + struktur folder.
Laporkan struktur akhir yang dibuat.
```

---

## Tahap 1 — Migration Database

```
Baca DATABASE.md.

Buat Flyway migration untuk tabel: users, categories, dan insert default categories
(V1, V2, V3 sesuai urutan di DATABASE.md bagian 5).

Jangan buat tabel accounts/transactions dulu — itu prompt terpisah nanti.
Jalankan migration, laporkan hasilnya.
```

*(Ulangi pola serupa untuk V4-V8 di prompt terpisah kalau mau granular, atau sekaligus V4-V8 kalau sudah pede — tapi tetap dalam 1 prompt, jangan digabung dengan tahap coding fitur.)*

---

## Tahap 2 — Fitur Auth: Entity & Repository

```
Baca CLAUDE.md, ARCHITECTURE.md, CODING_STANDARDS.md, docs/features/auth.md,
dan docs/examples/reference-crud.md sebagai referensi pattern.

Buat HANYA: entity User, dan UserRepository.
Ikuti pattern persis seperti contoh Account di reference-crud.md.

Jangan buat service/controller dulu. Laporkan file yang dibuat.
```

---

## Tahap 3 — Fitur Auth: Security Config (JWT)

```
Baca ARCHITECTURE.md bagian 7 (Security Layer).

Buat: JwtService (generate & validate token), JwtAuthFilter, SecurityConfig
(stateless, deny by default kecuali /api/v1/auth/**), dan CurrentUser annotation helper.

Kalau ragu soal konfigurasi Spring Security versi terbaru, cek context7 dulu
sebelum menulis kode — jangan menebak dari memori training.

Laporkan file yang dibuat dan jelaskan alur request singkatnya.
```

---

## Tahap 4 — Fitur Auth: Service & Controller

```
Baca API_SPEC.md bagian Auth dan docs/features/auth.md secara lengkap.

Implementasikan AuthService dan AuthController sesuai spec:
POST /auth/register, POST /auth/login, GET /auth/me.

Ikuti semua business rules dan validation di docs/features/auth.md persis,
termasuk pesan error generik untuk login gagal dan pembuatan row user_streaks
otomatis saat registrasi.

STOP setelah ini selesai — jangan lanjut ke test dulu.
```

---

## Tahap 5 — Fitur Auth: Test

```
Baca ARCHITECTURE.md bagian 9 (Testing Expectation) dan docs/features/auth.md
bagian 9 (Test Scenario).

Buat unit test untuk AuthService yang mencakup semua skenario di bagian 9:
happy path register, happy path login, email duplikat, password salah,
akses tanpa token.

Jalankan test, laporkan hasilnya. Kalau ada yang gagal, perbaiki dan jalankan ulang.
```

---

## Tahap 6 — Review Manual (kamu, bukan agent)

Sebelum lanjut ke fitur berikutnya, cek manual:
```
[ ] Baca ulang kode yang dihasilkan — apakah masuk akal, bukan cuma "keliatan jalan"?
[ ] Cocokkan dengan Acceptance Criteria di docs/features/auth.md bagian 10
[ ] Test manual pakai Postman/curl: register, login, akses /me dengan & tanpa token
[ ] Cek DECISIONS.md — apakah ada keputusan baru yang perlu dicatat dari sesi ini?
```

---

## Pola yang sama untuk fitur berikutnya

Setelah Auth selesai & direview, urutan fitur Fase 1 berikutnya mengikuti dependency graph
(fitur dengan dependency paling sedikit dikerjakan duluan):

| # | Fitur | Depends on | Catatan |
|---|---|---|---|
| 2 | **Category** | Auth | Master data, independent, dibutuhkan Transaction & Budget |
| 3 | **Account** | Auth | Independent, dibutuhkan Transaction |
| 4 | **Transaction** | Account, Category | Core domain — saldo, transfer, `@Transactional` |
| 5 | **Budget** | Category, Transaction | Butuh Category (target) + data Transaction (hitung spent) |
| 6 | **Recurring Transaction** | Account, Category, Transaction | Pemicu otomatis ke TransactionService yang sudah ada |
| 7 | **Cashflow Forecast** | Transaction, Recurring | Analytics/derived, butuh data historis dari layer sebelumnya |
| 8 | **Gamifikasi** (streak, badge) | Transaction | Engagement layer, trigger dari aktivitas transaksi |

```
1. Category
2. Account
3. Transaction   → termasuk logic transfer antar-account
4. Budget
5. Recurring Transaction  → termasuk Scheduler
6. Cashflow Forecast
7. Gamifikasi (streak + badge)
```

**Semua `API_SPEC.md` dan `docs/features/{fitur}.md` untuk 8 fitur Fase 1 sudah lengkap dibuat
di awal** (bukan dibuat bertahap per fitur lagi). Jadi sebelum mulai fitur baru, cukup:
1. Baca `docs/features/{nama-fitur}.md` dan bagian relevan di `API_SPEC.md` (sudah tersedia)
2. Langsung mulai Tahap 1 (Entity/Migration) untuk fitur itu — tidak perlu bikin spec baru dulu,
   kecuali ada penyesuaian yang muncul saat development sebelumnya (update manual kalau perlu).

---

## Aturan Umum Prompting ke Agent

```
1. Satu prompt = satu layer atau satu fitur kecil. Jangan minta "buatin semua fitur sekaligus".
2. Selalu awali prompt dengan "Baca {file}.md yang relevan" secara eksplisit —
   jangan asumsikan agent otomatis baca semua file.
3. Kalau agent mulai improvisasi fitur di luar spec, hentikan, arahkan balik ke
   docs/features/{fitur}.md bagian "Out of Scope".
4. Minta agent STOP dan lapor setelah tiap checkpoint, jangan biarkan lanjut
   otomatis ke layer berikutnya tanpa review kamu.
5. Kalau hasil kode meragukan, minta agent jelaskan alasan keputusan implementasinya —
   ini cara murah untuk mendeteksi halusinasi tanpa harus baca semua baris kode.
6. Update DECISIONS.md kalau ada keputusan baru yang muncul saat development
   (bukan cuma di planning awal).
```
