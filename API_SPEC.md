# API_SPEC.md — Finora

Kontrak API. Diisi bertahap per fitur (bukan semua fitur Fase 1 sekaligus) supaya spesifik dan gak jadi tebakan agent. Saat ini baru fitur **Auth**.

---

## Auth

### POST `/api/v1/auth/register`
Registrasi user baru.

**Request:**
```json
{
  "fullName": "Muhammad Ma'mun Efendi",
  "email": "fendi@example.com",
  "password": "minimal8karakter"
}
```

**Validasi:**
- `fullName`: wajib, max 255 karakter
- `email`: wajib, format email valid, harus unique (cek ke DB)
- `password`: wajib, minimal 8 karakter, minimal 1 huruf + 1 angka

**Response 201:**
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "fullName": "Muhammad Ma'mun Efendi",
    "email": "fendi@example.com"
  },
  "message": "Registrasi berhasil",
  "timestamp": "2026-08-26T10:00:00Z"
}
```

**Response 409** (email sudah terdaftar):
```json
{
  "success": false,
  "data": null,
  "message": "Email sudah terdaftar",
  "timestamp": "2026-08-26T10:00:00Z"
}
```

---

### POST `/api/v1/auth/login`
Login, mengembalikan JWT access token.

**Request:**
```json
{
  "email": "fendi@example.com",
  "password": "minimal8karakter"
}
```

**Response 200:**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOi...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "user": {
      "id": "uuid",
      "fullName": "Muhammad Ma'mun Efendi",
      "email": "fendi@example.com"
    }
  },
  "message": "Login berhasil",
  "timestamp": "2026-08-26T10:00:00Z"
}
```

**Response 401** (kredensial salah):
```json
{
  "success": false,
  "data": null,
  "message": "Email atau password salah",
  "timestamp": "2026-08-26T10:00:00Z"
}
```

> Catatan: pesan error login **sengaja generik** ("Email atau password salah"), tidak membedakan "email tidak ditemukan" vs "password salah" — supaya tidak bocorkan informasi ke attacker (user enumeration).

---

### GET `/api/v1/auth/me`
Ambil data user yang sedang login (dari token).

**Header:** `Authorization: Bearer {token}`

**Response 200:**
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "fullName": "Muhammad Ma'mun Efendi",
    "email": "fendi@example.com"
  },
  "message": null,
  "timestamp": "2026-08-26T10:00:00Z"
}
```

**Response 401** (token tidak valid/expired):
```json
{
  "success": false,
  "data": null,
  "message": "Unauthorized",
  "timestamp": "2026-08-26T10:00:00Z"
}
```

---

## Category

### GET `/api/v1/categories`
List semua kategori (default + milik user). **Auth required.**

**Response 200:** `data`: array of
```json
{ "id": "uuid", "name": "Makanan & Minuman", "type": "EXPENSE", "icon": "utensils", "isDefault": true }
```

### POST `/api/v1/categories`
**Request:** `{ "name": "Nongkrong", "type": "EXPENSE", "icon": "coffee" }`
**Response 201:** category yang dibuat.

### PUT `/api/v1/categories/{id}`
Hanya untuk kategori milik user (bukan default). **Response 403** kalau target default.

### DELETE `/api/v1/categories/{id}`
**Response 409** kalau masih dipakai transaksi/budget/recurring.

---

## Account

### GET `/api/v1/accounts`
List semua account milik user.

### POST `/api/v1/accounts`
**Request:** `{ "name": "BCA", "accountType": "BANK", "initialBalance": 500000 }`
**Response 201:** account yang dibuat (lihat contoh lengkap di `docs/examples/reference-crud.md`).

### GET `/api/v1/accounts/{id}`
### PUT `/api/v1/accounts/{id}`
Tidak bisa mengubah `balance` langsung.

### DELETE `/api/v1/accounts/{id}`
**Response 409** kalau masih ada transaksi terkait.

---

## Transaction

### GET `/api/v1/transactions`
Query param: `accountId`, `categoryId`, `type`, `startDate`, `endDate`, `page`, `size`.
**Response 200:** `PageResponse<TransactionResponse>`.

### POST `/api/v1/transactions`
**Request (income/expense):**
```json
{
  "accountId": "uuid",
  "categoryId": "uuid",
  "type": "EXPENSE",
  "amount": 50000,
  "description": "Makan siang",
  "transactionDate": "2026-08-26T12:30:00"
}
```
**Request (transfer):**
```json
{
  "accountId": "uuid",
  "targetAccountId": "uuid",
  "type": "TRANSFER",
  "amount": 200000,
  "transactionDate": "2026-08-26T12:30:00"
}
```
**Response 422** kalau saldo tidak cukup (`InsufficientBalanceException`).

### GET `/api/v1/transactions/{id}`
### PUT `/api/v1/transactions/{id}`
Hanya untuk income/expense (bukan transfer — lihat `docs/features/transaction.md` bagian 4).

### DELETE `/api/v1/transactions/{id}`
Reverse balance otomatis. Kalau bagian dari transfer, hapus kedua sisi.

---

## Budget

### GET `/api/v1/budgets`
List budget bulan berjalan milik user.

### GET `/api/v1/budgets/summary`
**Response 200:** `data`: array of
```json
{
  "categoryId": "uuid",
  "categoryName": "Makanan & Minuman",
  "amountLimit": 1500000,
  "spent": 1120000,
  "remaining": 380000,
  "percentageUsed": 74.6,
  "status": "warning"
}
```

### POST `/api/v1/budgets`
**Request:** `{ "categoryId": "uuid", "amountLimit": 1500000 }` (period dihitung otomatis, bulan berjalan)
**Response 409** kalau budget kategori tsb di periode ini sudah ada.

### PUT `/api/v1/budgets/{id}`
### DELETE `/api/v1/budgets/{id}`

---

## Recurring Transaction

### GET `/api/v1/recurring-transactions`
List semua recurring milik user.

### POST `/api/v1/recurring-transactions`
**Request:**
```json
{
  "accountId": "uuid",
  "categoryId": "uuid",
  "type": "EXPENSE",
  "amount": 1500000,
  "description": "Sewa kos",
  "frequency": "MONTHLY",
  "dayOfMonth": 1,
  "endDate": null
}
```

### PUT `/api/v1/recurring-transactions/{id}`
### DELETE `/api/v1/recurring-transactions/{id}`

### PATCH `/api/v1/recurring-transactions/{id}/toggle`
Pause/resume (`isActive` toggle), tanpa menghapus.

---

## Cashflow Forecast

### GET `/api/v1/forecast?days=30`
Query param `days`: optional, default 30, rentang 1-90.

**Response 200:**
```json
{
  "success": true,
  "data": {
    "currentBalance": 7750000,
    "insufficientHistoricalData": false,
    "projection": [
      { "date": "2026-08-27", "projectedBalance": 7700000 },
      { "date": "2026-09-02", "projectedBalance": 8100000 }
    ]
  },
  "message": null,
  "timestamp": "2026-08-26T10:00:00Z"
}
```

---

## Gamification

### GET `/api/v1/gamification/streak`
**Response 200:**
```json
{
  "success": true,
  "data": { "currentStreak": 5, "longestStreak": 12, "lastLoggedDate": "2026-08-26" },
  "message": null,
  "timestamp": "2026-08-26T10:00:00Z"
}
```

### GET `/api/v1/gamification/badges`
**Response 200:** `data`: array of
```json
{ "badgeCode": "STREAK_7DAYS", "earnedAt": "2026-08-20T08:00:00Z" }
```

---

## Fitur Lain

Semua fitur Fase 1 sudah terdefinisi di atas. Fitur di luar Fase 1 (Fase 2: double-entry ledger,
idempotency, audit trail, debt payoff simulator, financial health score) akan ditambahkan ke file
ini nanti, sesaat sebelum masing-masing mulai dikerjakan.
