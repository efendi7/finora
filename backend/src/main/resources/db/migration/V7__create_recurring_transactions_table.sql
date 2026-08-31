-- V7__create_recurring_transactions_table.sql
-- Membuat tabel recurring_transactions sesuai DATABASE.md bagian 3
--
-- Kolom:
--   user_id      → FK ke users, NOT NULL
--   account_id   → FK ke accounts, NOT NULL
--   category_id  → FK ke categories, NULLABLE
--   type         → VARCHAR(10), nilai: INCOME, EXPENSE
--   amount       → DECIMAL(19,2), NOT NULL
--   description  → VARCHAR(255), NULLABLE
--   frequency    → VARCHAR(10), nilai: DAILY, WEEKLY, MONTHLY
--   day_of_month → INT, NULLABLE (dipakai kalau frequency=MONTHLY)
--   next_run_date → DATE, NOT NULL (dipakai scheduler)
--   end_date     → DATE, NULLABLE
--   is_active    → BOOLEAN, DEFAULT true
--
-- Tidak ada created_at/updated_at — tidak disebutkan di DATABASE.md bagian 3
--
-- Index wajib (DATABASE.md bagian 4):
--   idx_recurring_next_run ON recurring_transactions(next_run_date) WHERE is_active = true
--   (partial index — hanya baris yang aktif, sesuai kebutuhan scheduler)

CREATE TABLE recurring_transactions (
    id           UUID          NOT NULL,
    user_id      UUID          NOT NULL,
    account_id   UUID          NOT NULL,
    category_id  UUID          NULL,
    type         VARCHAR(10)   NOT NULL,
    amount       DECIMAL(19,2) NOT NULL,
    description  VARCHAR(255)  NULL,
    frequency    VARCHAR(10)   NOT NULL,
    day_of_month INT           NULL,
    next_run_date DATE         NOT NULL,
    end_date     DATE          NULL,
    is_active    BOOLEAN       NOT NULL DEFAULT true,

    CONSTRAINT pk_recurring             PRIMARY KEY (id),
    CONSTRAINT fk_recurring_user        FOREIGN KEY (user_id)     REFERENCES users (id),
    CONSTRAINT fk_recurring_account     FOREIGN KEY (account_id)  REFERENCES accounts (id),
    CONSTRAINT fk_recurring_category    FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT chk_recurring_type       CHECK (type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT chk_recurring_frequency  CHECK (frequency IN ('DAILY', 'WEEKLY', 'MONTHLY'))
);

-- Partial index: hanya row aktif — dipakai scheduler untuk efisiensi
CREATE INDEX idx_recurring_next_run
    ON recurring_transactions (next_run_date)
    WHERE is_active = true;
