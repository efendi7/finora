# docs/features/recurring-transaction.md

## Nama Fitur
Recurring Transaction (Transaksi Berulang Otomatis)

## Status
`[x] Ready for dev`

---

## 1. Requirement

User bisa menjadwalkan transaksi yang berulang otomatis (gaji bulanan, sewa, langganan), dan sistem otomatis membuat transaksi sesuai jadwal tanpa input manual tiap kali.

**User story:**
```
Sebagai pengguna, saya ingin menjadwalkan transaksi rutin (gaji, sewa, langganan),
supaya saya tidak perlu mencatat manual tiap bulan dan cashflow forecast saya lebih akurat.
```

---

## 2. Database

Tabel: `recurring_transactions` (lihat `DATABASE.md`). Index wajib: `idx_recurring_next_run`.

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Recurring Transaction. Endpoint CRUD standar, TIDAK ada endpoint manual "trigger sekarang" di Fase 1 (proses generate transaksi murni lewat scheduler).

---

## 4. Business Rules

```
- frequency yang didukung Fase 1: DAILY, WEEKLY, MONTHLY.
- Untuk frequency MONTHLY, field day_of_month wajib diisi (1-31). Kalau bulan tersebut tidak
  punya tanggal itu (misal 31 di bulan Februari), jalankan di hari terakhir bulan tersebut.
- next_run_date dihitung otomatis oleh sistem saat create, dan di-update otomatis setiap kali
  scheduler berhasil generate transaksi darinya.
- Scheduler (lihat ARCHITECTURE.md bagian 8) berjalan harian, cari semua recurring_transactions
  WHERE next_run_date <= today AND is_active = true, generate transaksi baru LEWAT
  TransactionService yang sama dengan endpoint manual (jangan duplikasi logic insert transaksi
  dan update balance).
- Kalau end_date sudah lewat, otomatis set is_active = false, TIDAK generate transaksi lagi
  meskipun next_run_date masih match.
- User bisa pause (is_active = false) dan resume (is_active = true) recurring transaction tanpa
  menghapusnya.
- Kalau account atau category yang direferensikan recurring transaction dihapus — TIDAK MUNGKIN
  terjadi di Fase 1 karena Account/Category tidak bisa dihapus kalau masih dipakai (lihat business
  rules Account & Category), jadi tidak perlu handle orphan reference di sini.
```

---

## 5. Validation

```
- accountId, categoryId: NotNull, harus milik user
- type: NotNull, INCOME atau EXPENSE (tidak ada TRANSFER berulang di Fase 1)
- amount: NotNull, DecimalMin 0.01
- frequency: NotNull, salah satu dari DAILY/WEEKLY/MONTHLY
- dayOfMonth: NotNull DAN antara 1-31 JIKA frequency = MONTHLY, harus NULL untuk frequency lain
- endDate: optional, kalau diisi harus setelah tanggal hari ini
```

---

## 6. UI

Belum masuk scope — backend-first.

---

## 7. Gamifikasi

Transaksi yang di-generate otomatis oleh scheduler TETAP memicu update streak (lihan `docs/features/transaction.md` bagian 7) — sama seperti transaksi manual, karena secara efek ke keuangan user tidak ada bedanya.

---

## 8. Out of Scope

```
- Tidak termasuk: recurring TRANSFER, recurring dengan amount variabel/estimasi, approval manual
  sebelum transaksi ter-generate (Fase 1 langsung auto-generate tanpa konfirmasi), reminder
  notifikasi sebelum tanggal jatuh tempo.
```

---

## 9. Test Scenario

```
- Happy path: create recurring MONTHLY → next_run_date terhitung benar
- Happy path: scheduler run, ada recurring dengan next_run_date = hari ini → transaksi baru
  ter-generate, balance account ter-update, next_run_date ter-update ke periode berikutnya
- Edge case: create recurring MONTHLY dengan day_of_month=31, next_run_date jatuh di bulan
  yang tidak punya tanggal 31 → dihitung ke hari terakhir bulan itu
- Edge case: recurring dengan end_date sudah lewat → is_active otomatis false, tidak generate lagi
- Edge case: create recurring MONTHLY tanpa day_of_month → 400
- Edge case: pause (is_active=false) lalu scheduler run → tidak generate transaksi untuk itu
```

---

## 10. Acceptance Criteria

```
[ ] CRUD recurring transaction sesuai API_SPEC.md
[ ] Scheduler berjalan harian, generate transaksi lewat TransactionService yang sama
[ ] next_run_date terhitung benar untuk semua frequency, termasuk edge case akhir bulan
[ ] end_date lewat otomatis menonaktifkan recurring
[ ] Validasi sesuai bagian 5 berjalan
[ ] Unit test service + scheduler logic mencakup skenario di bagian 9
```
