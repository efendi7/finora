-- V2__create_categories_table.sql
-- Membuat tabel categories sesuai DATABASE.md bagian 3
--
-- Catatan kolom:
--   user_id   → NULLABLE (null = kategori default sistem, milik semua user)
--   type      → VARCHAR(10), nilai: INCOME atau EXPENSE
--   icon      → NULLABLE
--   is_default → BOOLEAN, DEFAULT false
--
-- Tidak ada created_at/updated_at di tabel ini — tidak ditentukan di DATABASE.md

CREATE TABLE categories (
    id         UUID          NOT NULL,
    user_id    UUID          NULL,
    name       VARCHAR(100)  NOT NULL,
    type       VARCHAR(10)   NOT NULL,
    icon       VARCHAR(50)   NULL,
    is_default BOOLEAN       NOT NULL DEFAULT false,

    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT fk_categories_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_categories_type CHECK (type IN ('INCOME', 'EXPENSE'))
);
