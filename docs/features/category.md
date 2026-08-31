# docs/features/category.md

## Nama Fitur
Category (Master Data Kategori Transaksi)

## Status
`[x] Ready for dev`

---

## 1. Requirement

User bisa melihat kategori default sistem dan membuat kategori custom miliknya sendiri untuk mengelompokkan transaksi (income/expense).

**User story:**
```
Sebagai pengguna, saya ingin melihat daftar kategori (default + milik saya),
supaya saya bisa mengelompokkan transaksi dengan rapi.

Sebagai pengguna, saya ingin membuat kategori custom,
supaya saya bisa mencatat pengeluaran/pemasukan yang spesifik ke gaya hidup saya.
```

---

## 2. Database

Tabel: `categories` (lihat `DATABASE.md`). Tidak ada perubahan schema tambahan.

Migration `V2` (create table) dan `V3` (insert default categories) sudah didefinisikan di `DATABASE.md` — pastikan default categories berikut ter-seed:

```
EXPENSE: Makanan & Minuman, Transportasi, Belanja, Tagihan, Hiburan, Kesehatan, Pendidikan, Lainnya
INCOME: Gaji, Bonus, Investasi, Hadiah, Lainnya
```

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Category.

---

## 4. Business Rules

```
- Kategori default (is_default=true, user_id=null) TIDAK BISA diedit atau dihapus oleh user manapun.
- User hanya bisa CRUD kategori miliknya sendiri (user_id = current user).
- Saat GET list kategori, hasil gabungan: semua kategori default + kategori milik user yang login.
- Kategori TIDAK BISA dihapus kalau masih dipakai oleh minimal 1 transaction, budget, atau
  recurring_transaction (cegah data orphan/inconsistent). Tampilkan pesan error yang jelas.
- Field `type` (INCOME/EXPENSE) tidak bisa diubah setelah kategori dibuat — kalau user salah pilih,
  harus hapus dan buat baru (mencegah histori transaksi jadi ambigu tipenya).
```

---

## 5. Validation

```
- name: NotBlank, max 100 karakter, unique per user (kombinasi user_id + name + type)
- type: NotNull, harus salah satu dari enum INCOME/EXPENSE
- icon: optional, max 50 karakter (nama icon dari icon set yang dipakai frontend)
```

---

## 6. UI

Belum masuk scope — backend-first, menyusul di tahap frontend sesuai `DESIGN.md`.

---

## 7. Gamifikasi

Tidak ada trigger gamifikasi langsung dari fitur ini.

---

## 8. Out of Scope

```
- Tidak termasuk: sub-kategori/nested category, kategori shared antar-user (misal grup),
  reorder/custom sorting kategori, kategori dengan budget bawaan otomatis.
- Ditunda: analytics "kategori paling sering dipakai" — itu bagian dari fitur Forecast/Report nanti.
```

---

## 9. Test Scenario

```
- Happy path: create custom category → 201
- Happy path: get all categories → gabungan default + milik user, tidak termasuk milik user lain
- Edge case: create category dengan nama duplikat (user + type sama) → 409
- Edge case: update/delete kategori default → 403 (forbidden)
- Edge case: delete kategori yang masih dipakai transaksi → 409 dengan pesan jelas
- Edge case: akses/edit kategori milik user lain → 404 (bukan 403, supaya tidak bocorkan keberadaan resource)
```

---

## 10. Acceptance Criteria

```
[ ] Endpoint CRUD sesuai API_SPEC.md
[ ] Kategori default ter-protect dari edit/delete
[ ] Validasi unique per user+type berjalan
[ ] Delete kategori yang masih dipakai ditolak dengan pesan jelas
[ ] Query list kategori scoped dengan benar (default + milik user, bukan semua user)
[ ] Unit test service layer mencakup semua edge case di bagian 9
```
