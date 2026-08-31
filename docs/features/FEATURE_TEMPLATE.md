# FEATURE_TEMPLATE.md

Template ini dipakai untuk membuat `docs/features/{nama-fitur}.md` setiap kali mulai fitur baru. Copy struktur ini, isi tiap bagian sebelum mulai development fitur tersebut.

---

## Nama Fitur
`{nama fitur, misal: Account Management}`

## Status
`[ ] Draft  [ ] Ready for dev  [ ] In progress  [ ] Done`

---

## 1. Requirement

Deskripsi singkat: apa yang bisa dilakukan user dengan fitur ini, dalam 2-3 kalimat.

**User story:**
```
Sebagai {peran}, saya ingin {aksi}, supaya {tujuan}.
```

---

## 2. Database

Tabel yang terlibat (referensi ke `DATABASE.md`, sebutkan kalau ada perubahan/tambahan schema baru yang belum ada di sana).

---

## 3. API Endpoints

| Method | Endpoint | Deskripsi | Auth |
|---|---|---|---|
| POST | `/api/v1/...` | ... | Required |

Detail request/response merujuk ke `API_SPEC.md` bagian fitur ini.

---

## 4. Business Rules

Aturan bisnis eksplisit — bagian ini paling penting untuk mencegah agent berasumsi/halusinasi logic:

```
- Rule 1: ...
- Rule 2: ...
- Edge case: apa yang terjadi kalau ...
```

---

## 5. Validation

Aturan validasi input yang wajib (selain validasi dasar seperti NotNull):

```
- Field X: ...
- Field Y: ...
```

---

## 6. UI (jika ada)

- Halaman/komponen yang terlibat
- State: loading, empty, error, success — apa yang ditampilkan di masing-masing
- Referensi ke `DESIGN.md` untuk styling

---

## 7. Gamifikasi (jika relevan)

Apakah fitur ini trigger streak/badge/achievement tertentu? Sebutkan kondisi trigger-nya secara eksplisit.

---

## 8. Out of Scope

Eksplisit sebutkan apa yang **TIDAK** termasuk di fitur ini, supaya agent tidak over-engineer atau menambah hal yang tidak diminta.

```
- Tidak termasuk: ...
- Ditunda ke Fase 2: ...
```

---

## 9. Test Scenario

Minimal skenario yang harus tercover test:

```
- Happy path: ...
- Edge case 1: ...
- Edge case 2 (error case): ...
```

---

## 10. Acceptance Criteria

Checklist yang harus terpenuhi sebelum fitur dianggap selesai:

```
[ ] Endpoint berjalan sesuai API_SPEC.md
[ ] Validasi input sesuai bagian 5
[ ] Business rule di bagian 4 terpenuhi semua
[ ] Unit test service layer (happy path + edge case)
[ ] Response konsisten pakai ApiResponse<T>
[ ] Tidak ada N+1 query
[ ] (Jika ada UI) Sudah lolos checklist UI_REVIEW.md
```