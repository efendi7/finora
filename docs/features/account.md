# docs/features/account.md

## Nama Fitur
Account (Multi-Account Management)

## Status
`[x] Ready for dev`

---

## 1. Requirement

User bisa membuat beberapa akun (bank, e-wallet, cash), melihat saldo masing-masing, dan mengelolanya.

**User story:**
```
Sebagai pengguna, saya ingin mencatat beberapa akun keuangan saya (BCA, DANA, Cash, dll),
supaya saya bisa melacak saldo di setiap akun secara terpisah.
```

---

## 2. Database

Tabel: `accounts` (lihat `DATABASE.md`). Tidak ada perubahan schema tambahan.

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Account. Pattern CRUD mengikuti persis `docs/examples/reference-crud.md` (domain contoh di file itu memang Account).

---

## 4. Business Rules

```
- balance HANYA bisa diubah lewat transaksi (create/update/delete Transaction) atau saat create
  Account pertama kali (initial balance). Endpoint update Account TIDAK BOLEH mengubah balance
  secara langsung.
- Account TIDAK BISA dihapus kalau masih punya transaksi terkait (cegah histori keuangan hilang/orphan).
  Tampilkan pesan error jelas, arahkan user untuk arsip bukan hapus (arsip = Fase 2, Fase 1 cukup tolak hapus).
- User hanya bisa akses account miliknya sendiri (scoped by user_id di semua query).
- Currency default "IDR" untuk semua akun di Fase 1 (multi-currency ditunda).
```

---

## 5. Validation

```
- name: NotBlank, max 100 karakter
- accountType: NotNull, salah satu dari BANK, EWALLET, CASH
- initialBalance: NotNull, minimal 0 (tidak boleh negatif saat create)
```

---

## 6. UI

Belum masuk scope — backend-first.

---

## 7. Gamifikasi

Tidak ada trigger langsung. (Catatan: badge "multi-account user" bisa jadi ide Fase 2 kalau relevan, tidak wajib Fase 1.)

---

## 8. Out of Scope

```
- Tidak termasuk: multi-currency, konversi kurs, arsip akun (soft-hide), akun bersama/shared account,
  sinkronisasi otomatis dengan bank (open banking API).
- Ditunda: reconciliation/penyesuaian saldo manual (misal kalau saldo riil beda dengan hasil hitung sistem).
```

---

## 9. Test Scenario

```
- Happy path: create account dengan initial balance → 201, balance tersimpan sesuai input
- Happy path: get all accounts milik user → hanya menampilkan akun miliknya
- Edge case: update account tidak mengubah balance meskipun dikirim di request body
- Edge case: delete account yang masih punya transaksi → 409
- Edge case: akses account milik user lain → 404
```

---

## 10. Acceptance Criteria

```
[ ] Endpoint CRUD sesuai API_SPEC.md dan pattern reference-crud.md
[ ] balance tidak bisa diubah lewat endpoint update
[ ] Delete ditolak kalau masih ada transaksi terkait
[ ] Semua query di-scope ke user_id dengan benar
[ ] Unit test service layer mencakup semua edge case di bagian 9
```
