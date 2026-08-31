-- V6__create_budgets_table.sql
-- Membuat tabel budgets sesuai DATABASE.md bagian 3
--
-- Kolom:
--   user_id      → FK ke users, NOT NULL
--   category_id  → FK ke categories, NOT NULL
--   amount_limit → DECIMAL(19,2), NOT NULL
--   period       → VARCHAR(10), nilai: MONTHLY (Fase 1 hanya bulanan)
--   period_start → DATE, NOT NULL
--   period_end   → DATE, NOT NULL
--   created_at   → NOT NULL
--
-- Tidak ada updated_at — tidak disebutkan di DATABASE.md bagian 3
--
-- Constraint: UNIQUE (user_id, category_id, period_start)
--   Satu kategori hanya boleh memiliki 1 budget aktif per periode.
--
-- Index wajib (DATABASE.md bagian 4):
--   idx_budgets_user_period ON budgets(user_id, period_start)

CREATE TABLE budgets (
    id           UUID          NOT NULL,
    user_id      UUID          NOT NULL,
    category_id  UUID          NOT NULL,
    amount_limit DECIMAL(19,2) NOT NULL,
    period       VARCHAR(10)   NOT NULL,
    period_start DATE          NOT NULL,
    period_end   DATE          NOT NULL,
    created_at   TIMESTAMP     NOT NULL,

    CONSTRAINT pk_budgets              PRIMARY KEY (id),
    CONSTRAINT fk_budgets_user         FOREIGN KEY (user_id)     REFERENCES users (id),
    CONSTRAINT fk_budgets_category     FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT chk_budgets_period      CHECK (period IN ('MONTHLY')),
    CONSTRAINT uq_budgets_user_cat_period UNIQUE (user_id, category_id, period_start)
);

CREATE INDEX idx_budgets_user_period ON budgets (user_id, period_start);
