# docs/features/auth.md

## Nama Fitur
Auth (Register, Login, JWT)

## Status
`[x] Ready for dev`

---

## 1. Requirement

User bisa registrasi akun baru dan login untuk mendapatkan akses ke seluruh fitur Finora. Semua endpoint selain `/auth/**` membutuhkan JWT valid.

**User story:**
```
Sebagai pengguna baru, saya ingin mendaftar dengan email & password,
supaya saya bisa mulai mencatat keuangan saya di Finora.

Sebagai pengguna terdaftar, saya ingin login,
supaya saya bisa mengakses data keuangan saya.
```

---

## 2. Database

Tabel: `users` (lihat `DATABASE.md`). Tidak ada perubahan schema tambahan untuk fitur ini.

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Auth: `POST /auth/register`, `POST /auth/login`, `GET /auth/me`.

---

## 4. Business Rules

```
- Email harus unique di seluruh sistem (case-insensitive: simpan lowercase).
- Password di-hash pakai BCrypt sebelum disimpan, JANGAN PERNAH simpan plain text.
- Password tidak pernah dikembalikan di response manapun (termasuk /auth/me).
- Token JWT expired dalam 1 jam (3600 detik). Refresh token TIDAK termasuk Fase 1 —
  kalau expired, user harus login ulang.
- Pesan error login digeneralisasi ("Email atau password salah") untuk mencegah user enumeration —
  jangan bedakan pesan antara "email tidak ada" vs "password salah".
- Registrasi otomatis membuat 1 row di user_streaks (current_streak=0) untuk fondasi gamifikasi,
  TIDAK membuat account/kategori default di fitur ini (itu tanggung jawab fitur Account & Category).
```

---

## 5. Validation

```
- fullName: NotBlank, max 255 karakter
- email: NotBlank, format email valid (@Email), unique
- password (saat register): NotBlank, minimal 8 karakter, minimal mengandung 1 huruf dan 1 angka
- password (saat login): NotBlank saja (jangan validasi kompleksitas ulang di login)
```

---

## 6. UI

Belum masuk scope dokumentasi ini — backend-first. `DESIGN.md` dan `UI_REVIEW.md` dipakai nanti begitu frontend fitur ini mulai dikerjakan.

---

## 7. Gamifikasi

Registrasi berhasil → sistem membuat row `user_streaks` awal (current_streak: 0, longest_streak: 0, last_logged_date: null). Tidak ada badge yang didapat langsung dari sekadar registrasi.

---

## 8. Out of Scope

```
- Tidak termasuk: refresh token, "remember me", login via Google/OAuth, verifikasi email, lupa password.
- Ditunda ke fase berikutnya: semua hal di atas bisa ditambahkan setelah Fase 1 MVP jalan,
  kalau memang dibutuhkan.
```

---

## 9. Test Scenario

```
- Happy path: register dengan data valid → 201, user tersimpan, password ter-hash
- Happy path: login dengan kredensial benar → 200, dapat token valid
- Edge case: register dengan email yang sudah terdaftar → 409
- Edge case: login dengan email tidak terdaftar → 401, pesan generik
- Edge case: login dengan password salah → 401, pesan generik (sama persis dengan kasus di atas)
- Edge case: akses endpoint protected tanpa token → 401
- Edge case: akses endpoint protected dengan token expired → 401
```

---

## 10. Acceptance Criteria

```
[ ] POST /auth/register sesuai API_SPEC.md, password ter-hash BCrypt
[ ] POST /auth/login mengembalikan JWT valid, expiresIn 3600 detik
[ ] GET /auth/me mengembalikan data user dari token, tanpa field password
[ ] Validasi email unique berjalan (409 kalau duplikat)
[ ] Pesan error login digeneralisasi (tidak bocorkan user enumeration)
[ ] Semua endpoint selain /auth/** ditolak (401) tanpa token valid
[ ] Row user_streaks otomatis dibuat saat registrasi berhasil
[ ] Unit test service layer: happy path register, happy path login, email duplikat, password salah
```