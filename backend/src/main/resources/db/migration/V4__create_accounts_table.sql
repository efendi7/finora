-- V4__create_accounts_table.sql
-- Membuat tabel accounts sesuai DATABASE.md bagian 3
--
-- Kolom:
--   user_id      → FK ke users, NOT NULL
--   account_type → VARCHAR(30), nilai: BANK, EWALLET, CASH
--   balance      → DECIMAL(19,2), NOT NULL, DEFAULT 0
--   currency     → VARCHAR(3), DEFAULT 'IDR'
--   created_at   → NOT NULL
--   updated_at   → NOT NULL (disebutkan di tabel detail bagian 3)
--
-- Index wajib (DATABASE.md bagian 4):
--   idx_accounts_user ON accounts(user_id)

CREATE TABLE accounts (
    id           UUID          NOT NULL,
    user_id      UUID          NOT NULL,
    name         VARCHAR(100)  NOT NULL,
    account_type VARCHAR(30)   NOT NULL,
    balance      DECIMAL(19,2) NOT NULL DEFAULT 0,
    currency     VARCHAR(3)    NOT NULL DEFAULT 'IDR',
    created_at   TIMESTAMP     NOT NULL,
    updated_at   TIMESTAMP     NOT NULL,

    CONSTRAINT pk_accounts          PRIMARY KEY (id),
    CONSTRAINT fk_accounts_user     FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_accounts_type    CHECK (account_type IN ('BANK', 'EWALLET', 'CASH'))
);

CREATE INDEX idx_accounts_user ON accounts (user_id);
