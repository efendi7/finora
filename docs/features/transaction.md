# docs/features/transaction.md

## Nama Fitur
Transaction (Income, Expense, Transfer) — Core Domain

## Status
`[x] Ready for dev`

---

## 1. Requirement

User bisa mencatat pemasukan, pengeluaran, dan transfer antar-akun. Ini domain paling kritis — saldo akun harus selalu konsisten.

**User story:**
```
Sebagai pengguna, saya ingin mencatat pengeluaran/pemasukan harian,
supaya saldo akun saya selalu up-to-date dan tercatat rapi.

Sebagai pengguna, saya ingin transfer saldo antar-akun saya sendiri,
supaya pencatatan tetap akurat walau uang berpindah dari satu akun ke akun lain.
```

---

## 2. Database

Tabel: `transactions` (lihat `DATABASE.md`). Perhatikan kolom `transfer_pair_id` (self-reference) untuk merepresentasikan pasangan transaksi transfer.

Referensi keputusan: `DECISIONS.md` D004 (transfer = 2 baris transaksi terhubung, bukan double-entry ledger penuh di Fase 1) dan D006 (balance denormalized).

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Transaction.

---

## 4. Business Rules

```
- CREATE expense: validasi saldo account mencukupi (balance >= amount), kalau tidak → 422
  InsufficientBalanceException. Kurangi balance account, simpan transaction type EXPENSE.
- CREATE income: tambah balance account, simpan transaction type INCOME. Tidak ada validasi saldo.
- CREATE transfer: WAJIB dalam SATU @Transactional boundary:
    1. Validasi saldo account asal mencukupi
    2. Kurangi balance account asal, simpan transaction EXPENSE (transferPairId = null sementara)
    3. Tambah balance account tujuan, simpan transaction INCOME dengan transferPairId mengarah ke (2)
    4. Update transaction (2) agar transferPairId mengarah ke (3) — kedua transaksi saling menunjuk
  Kalau salah satu langkah gagal, semua harus rollback (jangan sampai saldo salah satu akun berubah
  tanpa pasangannya).
- UPDATE transaction: hanya boleh untuk transaksi non-transfer (income/expense) di Fase 1.
  Update transaction HARUS reverse efek balance lama, lalu apply efek balance baru, dalam satu
  @Transactional (misal: user salah input amount, edit dari 50rb jadi 75rb → balance harus disesuaikan
  otomatis, bukan double-hitung).
- UPDATE transfer TIDAK DIIZINKAN di Fase 1 — user harus delete lalu buat ulang (mengurangi
  kompleksitas edge case sinkronisasi 2 baris transaksi).
- DELETE transaction: reverse efek balance (kembalikan saldo seperti sebelum transaksi ada).
  Kalau transaksi adalah bagian dari transfer, HAPUS KEDUA baris pasangannya sekaligus dalam
  satu @Transactional, dan reverse balance di kedua account.
- Transaksi HANYA bisa dilihat/diubah/dihapus oleh pemilik account terkait (scoped by user_id
  lewat account, bukan langsung field di transaction).
- List transaksi harus mendukung filter minimal: by account, by category, by date range, by type,
  dan pagination (jangan return semua tanpa limit).
```

---

## 5. Validation

```
- accountId: NotNull, harus milik user yang login
- categoryId: NotNull untuk INCOME/EXPENSE, harus NULL untuk TRANSFER
  (transfer tidak dikategorikan di Fase 1)
- targetAccountId: NotNull HANYA untuk type TRANSFER, harus beda dari accountId,
  harus milik user yang sama
- type: NotNull, salah satu dari INCOME, EXPENSE, TRANSFER
- amount: NotNull, DecimalMin 0.01 (selalu positif, arah ditentukan oleh type)
- transactionDate: NotNull, tidak boleh di masa depan (PastOrPresent)
- description: optional, max 255 karakter
```

---

## 6. UI

Belum masuk scope — backend-first.

---

## 7. Gamifikasi

```
- Setiap kali user berhasil create transaction (income/expense/transfer):
  → update user_streaks: kalau last_logged_date = kemarin, current_streak += 1;
     kalau last_logged_date = hari ini, tidak berubah (sudah tercatat hari ini);
     kalau last_logged_date < kemarin (terputus), current_streak reset ke 1.
  → update longest_streak kalau current_streak baru melebihi rekor sebelumnya.
- Trigger badge (contoh, detail lengkap badge_code masuk fitur Gamifikasi terpisah):
  STREAK_7DAYS saat current_streak mencapai 7.
```

---

## 8. Out of Scope

```
- Tidak termasuk: double-entry ledger penuh, idempotency key, audit trail perubahan
  (semua masuk Fase 2 sesuai DECISIONS.md D004 & D007).
- Tidak termasuk: attachment/foto struk, lokasi transaksi, split transaction (1 transaksi
  dipecah ke beberapa kategori).
- Tidak termasuk: update/edit untuk transaksi bertipe TRANSFER (lihat business rules).
```

---

## 9. Test Scenario

```
- Happy path: create expense dengan saldo cukup → 201, balance berkurang
- Happy path: create income → 201, balance bertambah
- Happy path: create transfer → 201, 2 baris transaksi tercipta, kedua balance ter-update benar,
  transferPairId saling terhubung
- Happy path: update expense (ubah amount) → balance disesuaikan benar (bukan dobel kurang)
- Happy path: delete expense → balance kembali seperti sebelum transaksi dibuat
- Happy path: delete salah satu sisi transfer → kedua baris terhapus, kedua balance ter-reverse
- Edge case: create expense dengan saldo tidak cukup → 422 InsufficientBalanceException
- Edge case: create transfer ke account yang sama (accountId = targetAccountId) → 400
- Edge case: create transfer ke account milik user lain → 404/403
- Edge case: update transaksi TRANSFER → 400/405 (tidak diizinkan)
- Edge case: akses transaksi milik user lain → 404
- Concurrency (opsional Fase 1, wajib Fase 2): dua request expense bersamaan pada saldo pas-pasan
  tidak boleh membuat balance negatif
```

---

## 10. Acceptance Criteria

```
[ ] CREATE income/expense/transfer sesuai business rules bagian 4, semua dalam @Transactional
[ ] UPDATE income/expense menyesuaikan balance dengan benar (reverse lama + apply baru)
[ ] DELETE income/expense/transfer me-reverse balance dengan benar, termasuk pasangan transfer
[ ] Validasi sesuai bagian 5 berjalan semua
[ ] List transaksi mendukung filter + pagination
[ ] Trigger streak berjalan sesuai bagian 7
[ ] Unit test service layer mencakup semua skenario di bagian 9 (minimal happy path + edge case utama)
```
