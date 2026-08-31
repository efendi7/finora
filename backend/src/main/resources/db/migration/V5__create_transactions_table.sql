-- V5__create_transactions_table.sql
-- Membuat tabel transactions sesuai DATABASE.md bagian 3
--
-- Kolom:
--   account_id      → FK ke accounts, NOT NULL
--   category_id     → FK ke categories, NULLABLE (null untuk type TRANSFER)
--   transfer_pair_id → FK ke transactions (self-reference), NULLABLE
--   type            → VARCHAR(10), nilai: INCOME, EXPENSE, TRANSFER
--   amount          → DECIMAL(19,2), NOT NULL, selalu POSITIF
--   description     → VARCHAR(255), NULLABLE
--   transaction_date → TIMESTAMP, NOT NULL (waktu transaksi, bisa beda dari created_at)
--   created_at      → NOT NULL
--
-- Tidak ada updated_at — transaksi bersifat immutable (tidak ada di DATABASE.md bagian 3)
--
-- Index wajib (DATABASE.md bagian 4):
--   idx_transactions_account_date ON transactions(account_id, transaction_date DESC)
--   idx_transactions_category     ON transactions(category_id)

CREATE TABLE transactions (
    id               UUID          NOT NULL,
    account_id       UUID          NOT NULL,
    category_id      UUID          NULL,
    transfer_pair_id UUID          NULL,
    type             VARCHAR(10)   NOT NULL,
    amount           DECIMAL(19,2) NOT NULL,
    description      VARCHAR(255)  NULL,
    transaction_date TIMESTAMP     NOT NULL,
    created_at       TIMESTAMP     NOT NULL,

    CONSTRAINT pk_transactions           PRIMARY KEY (id),
    CONSTRAINT fk_transactions_account   FOREIGN KEY (account_id)       REFERENCES accounts (id),
    CONSTRAINT fk_transactions_category  FOREIGN KEY (category_id)      REFERENCES categories (id),
    CONSTRAINT fk_transactions_pair      FOREIGN KEY (transfer_pair_id) REFERENCES transactions (id),
    CONSTRAINT chk_transactions_type     CHECK (type IN ('INCOME', 'EXPENSE', 'TRANSFER')),
    CONSTRAINT chk_transactions_amount   CHECK (amount > 0)
);

CREATE INDEX idx_transactions_account_date ON transactions (account_id, transaction_date DESC);
CREATE INDEX idx_transactions_category     ON transactions (category_id);
