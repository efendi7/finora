# DATABASE.md — Finora

Skema database untuk Fase 1. Semua perubahan schema WAJIB lewat Flyway migration, tidak ada `ddl-auto: update`.

---

## 1. Naming Convention

- Tabel: `snake_case`, plural (`accounts`, `transactions`)
- Kolom: `snake_case` (`created_at`, `account_id`)
- Primary key: `id` (UUID, bukan auto-increment)
- Foreign key: `{singular_table}_id` (`account_id`, `user_id`)
- Timestamp wajib di semua tabel: `created_at`, `updated_at`
- Soft delete (jika perlu): `deleted_at` (nullable timestamp), JANGAN hard delete data finansial
- Java: entity field pakai `camelCase`, dipetakan otomatis oleh Hibernate naming strategy ke `snake_case`

---

## 2. ERD (ringkas)

```mermaid
erDiagram
    USERS ||--o{ ACCOUNTS : owns
    USERS ||--o{ BUDGETS : sets
    USERS ||--o{ RECURRING_TRANSACTIONS : schedules
    USERS ||--o{ USER_STREAKS : has
    USERS ||--o{ USER_BADGES : earns

    ACCOUNTS ||--o{ TRANSACTIONS : records
    CATEGORIES ||--o{ TRANSACTIONS : classifies
    CATEGORIES ||--o{ BUDGETS : targets
    CATEGORIES ||--o{ RECURRING_TRANSACTIONS : classifies

    ACCOUNTS {
        uuid id PK
        uuid user_id FK
        string name
        string account_type
        decimal balance
        string currency
        timestamp created_at
    }

    TRANSACTIONS {
        uuid id PK
        uuid account_id FK
        uuid category_id FK
        uuid transfer_pair_id FK "nullable, self-reference ke transaksi pasangan (transfer)"
        string type "INCOME, EXPENSE, TRANSFER"
        decimal amount
        string description
        timestamp transaction_date
        timestamp created_at
    }

    CATEGORIES {
        uuid id PK
        uuid user_id FK "nullable, null = default system category"
        string name
        string type "INCOME, EXPENSE"
        string icon
        boolean is_default
    }

    BUDGETS {
        uuid id PK
        uuid user_id FK
        uuid category_id FK
        decimal amount_limit
        string period "MONTHLY"
        date period_start
        date period_end
        timestamp created_at
    }

    RECURRING_TRANSACTIONS {
        uuid id PK
        uuid user_id FK
        uuid account_id FK
        uuid category_id FK
        string type
        decimal amount
        string description
        string frequency "DAILY, WEEKLY, MONTHLY"
        int day_of_month "nullable"
        date next_run_date
        date end_date "nullable"
        boolean is_active
    }

    USER_STREAKS {
        uuid id PK
        uuid user_id FK
        int current_streak
        int longest_streak
        date last_logged_date
    }

    USER_BADGES {
        uuid id PK
        uuid user_id FK
        string badge_code
        timestamp earned_at
    }
```

---

## 3. Detail Tabel

### `users`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| password_hash | VARCHAR(255) | NOT NULL (BCrypt) |
| full_name | VARCHAR(255) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | NOT NULL |

### `accounts`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK → users, NOT NULL |
| name | VARCHAR(100) | NOT NULL, misal "BCA", "Cash" |
| account_type | VARCHAR(30) | ENUM: BANK, EWALLET, CASH |
| balance | DECIMAL(19,2) | NOT NULL, DEFAULT 0 |
| currency | VARCHAR(3) | DEFAULT 'IDR' |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | NOT NULL |

> Catatan: `balance` di sini adalah **denormalized running balance** untuk kecepatan baca. Setiap insert/update transaksi WAJIB update `balance` dalam **transaction boundary yang sama** (`@Transactional`).

### `categories`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK → users, NULLABLE (null = kategori default sistem) |
| name | VARCHAR(100) | NOT NULL |
| type | VARCHAR(10) | ENUM: INCOME, EXPENSE |
| icon | VARCHAR(50) | NULLABLE |
| is_default | BOOLEAN | DEFAULT false |

### `transactions`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| account_id | UUID | FK → accounts, NOT NULL |
| category_id | UUID | FK → categories, NULLABLE untuk type TRANSFER |
| transfer_pair_id | UUID | FK → transactions, NULLABLE, self-reference untuk transaksi pasangan transfer |
| type | VARCHAR(10) | ENUM: INCOME, EXPENSE, TRANSFER |
| amount | DECIMAL(19,2) | NOT NULL, selalu POSITIF (arah ditentukan oleh `type`) |
| description | VARCHAR(255) | NULLABLE |
| transaction_date | TIMESTAMP | NOT NULL, waktu transaksi terjadi (bisa beda dari created_at) |
| created_at | TIMESTAMP | NOT NULL |

> Catatan transfer: transfer antar-account dicatat sebagai **2 baris transaksi** (1 EXPENSE di account asal, 1 INCOME di account tujuan) yang saling terhubung lewat `transfer_pair_id`. Ini BUKAN double-entry ledger penuh (itu Fase 2) — cukup untuk merepresentasikan multi-account transfer secara konsisten.

### `budgets`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK → users, NOT NULL |
| category_id | UUID | FK → categories, NOT NULL |
| amount_limit | DECIMAL(19,2) | NOT NULL |
| period | VARCHAR(10) | ENUM: MONTHLY (Fase 1 cuma bulanan) |
| period_start | DATE | NOT NULL |
| period_end | DATE | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |

Constraint: `UNIQUE (user_id, category_id, period_start)` — satu kategori cuma boleh 1 budget aktif per periode.

### `recurring_transactions`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK → users, NOT NULL |
| account_id | UUID | FK → accounts, NOT NULL |
| category_id | UUID | FK → categories, NULLABLE |
| type | VARCHAR(10) | ENUM: INCOME, EXPENSE |
| amount | DECIMAL(19,2) | NOT NULL |
| description | VARCHAR(255) | NULLABLE |
| frequency | VARCHAR(10) | ENUM: DAILY, WEEKLY, MONTHLY |
| day_of_month | INT | NULLABLE, dipakai kalau frequency=MONTHLY |
| next_run_date | DATE | NOT NULL, dipakai scheduler buat cari mana yang harus dijalankan |
| end_date | DATE | NULLABLE |
| is_active | BOOLEAN | DEFAULT true |

### `user_streaks`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK → users, UNIQUE (1 row per user) |
| current_streak | INT | DEFAULT 0 |
| longest_streak | INT | DEFAULT 0 |
| last_logged_date | DATE | NULLABLE |

### `user_badges`
| Kolom | Tipe | Keterangan |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK → users, NOT NULL |
| badge_code | VARCHAR(50) | NOT NULL, misal `BUDGET_NINJA_3MONTH`, `STREAK_7DAYS` |
| earned_at | TIMESTAMP | NOT NULL |

Constraint: `UNIQUE (user_id, badge_code)` — badge sama gak bisa didapat 2x.

---

## 4. Index yang wajib ada

```sql
CREATE INDEX idx_transactions_account_date ON transactions(account_id, transaction_date DESC);
CREATE INDEX idx_transactions_category ON transactions(category_id);
CREATE INDEX idx_accounts_user ON accounts(user_id);
CREATE INDEX idx_budgets_user_period ON budgets(user_id, period_start);
CREATE INDEX idx_recurring_next_run ON recurring_transactions(next_run_date) WHERE is_active = true;
```

---

## 5. Flyway Migration

Lokasi: `src/main/resources/db/migration/`

Penamaan: `V{n}__{deskripsi_snake_case}.sql`

Contoh urutan migration Fase 1:
```
V1__create_users_table.sql
V2__create_categories_table.sql
V3__insert_default_categories.sql
V4__create_accounts_table.sql
V5__create_transactions_table.sql
V6__create_budgets_table.sql
V7__create_recurring_transactions_table.sql
V8__create_gamification_tables.sql
```

**Aturan:** satu migration file = satu perubahan logis. Jangan gabung create table + alter table beda concern dalam satu file. Migration yang sudah di-apply ke database TIDAK BOLEH diedit — buat migration baru untuk perubahan.