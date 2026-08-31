# docs/features/cashflow-forecast.md

## Nama Fitur
Cashflow Forecast (Proyeksi Saldo)

## Status
`[x] Ready for dev`

---

## 1. Requirement

User bisa melihat proyeksi saldo total di masa depan (7/14/30 hari) berdasarkan saldo saat ini, recurring transaction terjadwal, dan pola pengeluaran historis.

**User story:**
```
Sebagai pengguna, saya ingin melihat proyeksi saldo saya beberapa hari/minggu ke depan,
supaya saya bisa antisipasi kalau bakal kekurangan uang sebelum gajian berikutnya.
```

---

## 2. Database

Tidak ada tabel baru. Forecast adalah **computed/derived feature** — dihitung dari data `accounts`, `transactions`, dan `recurring_transactions` yang sudah ada. Tidak ada penyimpanan hasil forecast secara persisten di Fase 1 (dihitung on-demand tiap request).

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Forecast: `GET /api/v1/forecast?days=30`.

---

## 4. Business Rules — Algoritma Forecast

```
Input:
- current_total_balance = SUM(balance) semua account milik user
- recurring_transactions aktif milik user (untuk proyeksi pasti/scheduled)
- historical average: rata-rata pengeluaran & pemasukan non-recurring harian,
  dihitung dari 30 hari transaksi terakhir milik user, EXCLUDE transaksi yang berasal
  dari recurring (untuk menghindari double-counting)

Algoritma per hari (dari hari ini sampai N hari ke depan):
1. Mulai dari current_total_balance sebagai saldo hari ke-0
2. Untuk setiap hari:
   a. Tambahkan/kurangi semua recurring_transactions yang next_run_date jatuh di hari itu
      (proyeksikan next_run_date berulang sesuai frequency-nya, bukan cuma sekali)
   b. Tambahkan rata-rata historical non-recurring income harian, kurangi rata-rata
      historical non-recurring expense harian (sebagai estimasi pengeluaran tak terduga)
3. Hasil akhir: array {date, projectedBalance} untuk setiap hari dalam rentang yang diminta,
   plus ringkasan untuk milestone 7/14/30 hari.

Catatan penting: ini FASE 1 — proyeksi sederhana (linear, berbasis rata-rata historis),
BUKAN model statistik/ML. Jangan over-engineer dengan smoothing/seasonal adjustment dulu.
```

```
- Kalau user belum punya cukup data historis (< 7 hari transaksi tercatat), forecast tetap
  jalan tapi HANYA berdasarkan recurring transaction (historical average dianggap 0), dan
  response menyertakan flag `insufficientHistoricalData: true` supaya frontend bisa kasih
  disclaimer ke user.
- Forecast TIDAK memperhitungkan budget limit (itu concern terpisah, bisa dikombinasikan di
  layer presentasi/UI nanti, bukan di endpoint forecast Fase 1).
```

---

## 5. Validation

```
- days (query param): optional, default 30, harus antara 1-90 (batasi supaya tidak proyeksi
  terlalu jauh yang tidak reliable dan membebani komputasi)
```

---

## 6. UI

Chart line/area (Recharts) menampilkan tren proyeksi, styling sesuai `DESIGN.md`. Menyusul di tahap frontend.

---

## 7. Gamifikasi

Tidak ada trigger langsung dari fitur ini.

---

## 8. Out of Scope

```
- Tidak termasuk: model prediksi berbasis machine learning, seasonal adjustment (misal antisipasi
  lebaran/liburan), forecast per-account (Fase 1 cuma total gabungan semua account), simpan histori
  forecast untuk dibandingkan dengan realisasi.
```

---

## 9. Test Scenario

```
- Happy path: user dengan data transaksi + recurring cukup → forecast 30 hari dihasilkan,
  angka masuk akal (tidak negatif tak terhingga, tidak error)
- Happy path: forecast hari ke-N mencerminkan recurring transaction yang jatuh tempo di hari itu
- Edge case: user baru tanpa histori transaksi sama sekali → forecast tetap jalan
  (hanya dari recurring, atau flat kalau tidak ada recurring juga), flag insufficientHistoricalData=true
- Edge case: query param days=0 atau days=100 → 400 (di luar rentang valid)
- Edge case: user dengan banyak account → current_total_balance adalah SUM semua account, benar
```

---

## 10. Acceptance Criteria

```
[ ] Endpoint forecast sesuai API_SPEC.md, algoritma sesuai bagian 4
[ ] Recurring transaction diproyeksikan berulang sesuai frequency dalam rentang hari yang diminta
[ ] Historical average dihitung benar dan exclude transaksi asal-recurring
[ ] Flag insufficientHistoricalData muncul saat data historis kurang dari 7 hari
[ ] Validasi query param days sesuai bagian 5
[ ] Unit test service layer mencakup skenario di bagian 9
```
