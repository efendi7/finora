# docs/features/budget.md

## Nama Fitur
Budget (Batas Pengeluaran per Kategori)

## Status
`[x] Ready for dev`

---

## 1. Requirement

User bisa menetapkan batas pengeluaran bulanan per kategori, dan sistem menunjukkan progres pemakaian terhadap batas tersebut.

**User story:**
```
Sebagai pengguna, saya ingin menetapkan budget bulanan per kategori,
supaya saya bisa mengontrol pengeluaran dan dapat peringatan sebelum kebablasan.
```

---

## 2. Database

Tabel: `budgets` (lihat `DATABASE.md`). Constraint: `UNIQUE (user_id, category_id, period_start)`.

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Budget. Tambahan endpoint non-CRUD: `GET /api/v1/budgets/summary` (lihat bagian 4).

---

## 4. Business Rules

```
- Budget hanya bisa dibuat untuk kategori bertipe EXPENSE (budget untuk INCOME tidak masuk akal).
- period Fase 1 hanya MONTHLY: period_start = tanggal 1 bulan berjalan, period_end = tanggal
  terakhir bulan tersebut (dihitung otomatis oleh sistem, bukan input manual dari user).
- Satu kategori hanya boleh punya 1 budget aktif per periode (constraint unique di DB + validasi
  aplikasi dengan pesan error yang jelas kalau melanggar).
- "Spent" DIHITUNG REAL-TIME dari SUM(transactions.amount) WHERE category_id = X AND
  transaction_date BETWEEN period_start AND period_end AND type = EXPENSE — TIDAK disimpan
  sebagai kolom terpisah (hindari data ganda yang bisa out-of-sync).
- Endpoint summary (GET /budgets/summary) mengembalikan semua budget bulan berjalan beserta
  amount_limit, spent (dihitung), remaining, dan percentage_used.
- Status warning (untuk ditampilkan di UI nanti): percentage_used >= 80% = "warning",
  >= 100% = "exceeded". Ini dihitung di response, bukan disimpan di DB.
```

---

## 5. Validation

```
- categoryId: NotNull, harus milik user (atau default), harus bertipe EXPENSE
- amountLimit: NotNull, DecimalMin 0.01
- periodStart/periodEnd: dihitung otomatis dari bulan berjalan saat create — TIDAK diinput manual
  oleh user di Fase 1 (semua budget dibuat untuk "bulan ini" saat dibuat; budget bulan lalu/depan
  di luar scope Fase 1)
```

---

## 6. UI

Progress bar dengan warna bertahap (hijau/kuning/merah) sesuai `DESIGN.md` bagian 5. Menyusul di tahap frontend.

---

## 7. Gamifikasi

```
- Trigger badge (contoh): BUDGET_NINJA_3MONTH — didapat kalau user tidak pernah exceeded
  (percentage_used < 100%) di kategori manapun selama 3 bulan berturut-turut. Logic pengecekan ini
  dijalankan oleh scheduled job di akhir bulan (lihat fitur Gamifikasi untuk detail).
```

---

## 8. Out of Scope

```
- Tidak termasuk: budget mingguan/tahunan, budget lintas-kategori (total keseluruhan), rollover
  sisa budget ke bulan berikutnya, notifikasi push/email saat mendekati limit (Fase 1 cukup expose
  data lewat endpoint, notifikasi aktif menyusul di layer frontend/Fase 2).
```

---

## 9. Test Scenario

```
- Happy path: create budget untuk kategori EXPENSE → 201
- Happy path: get summary → spent dihitung benar dari transaksi yang ada
- Edge case: create budget untuk kategori INCOME → 400
- Edge case: create budget kedua untuk kategori+periode yang sama → 409
- Edge case: budget dengan spent > amountLimit → status "exceeded" muncul benar di response
- Edge case: akses budget milik user lain → 404
```

---

## 10. Acceptance Criteria

```
[ ] CRUD budget sesuai API_SPEC.md
[ ] Endpoint summary menghitung spent/remaining/percentage_used secara real-time dan benar
[ ] Validasi kategori harus EXPENSE berjalan
[ ] Constraint unique per kategori+periode berjalan
[ ] Unit test service layer mencakup semua edge case di bagian 9
```
