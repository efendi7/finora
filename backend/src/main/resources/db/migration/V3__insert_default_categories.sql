-- V3__insert_default_categories.sql
-- Seed data kategori default sistem (user_id = NULL = milik semua user)
--
-- ASUMSI: DATABASE.md tidak mencantumkan daftar kategori default secara eksplisit.
-- Daftar berikut adalah kategori minimal yang logis untuk personal finance Indonesia.
-- Jika daftar resmi tersedia, buat migration baru (jangan edit file ini).
--
-- UUID digenerate secara statis agar migration idempotent dan deterministik.

-- ============================================================
-- INCOME categories
-- ============================================================
INSERT INTO categories (id, user_id, name, type, icon, is_default) VALUES
    ('a1000000-0000-0000-0000-000000000001', NULL, 'Gaji',            'INCOME', 'salary',       true),
    ('a1000000-0000-0000-0000-000000000002', NULL, 'Freelance',       'INCOME', 'freelance',    true),
    ('a1000000-0000-0000-0000-000000000003', NULL, 'Investasi',       'INCOME', 'investment',   true),
    ('a1000000-0000-0000-0000-000000000004', NULL, 'Hadiah',          'INCOME', 'gift',         true),
    ('a1000000-0000-0000-0000-000000000005', NULL, 'Pendapatan Lain', 'INCOME', 'other_income', true);

-- ============================================================
-- EXPENSE categories
-- ============================================================
INSERT INTO categories (id, user_id, name, type, icon, is_default) VALUES
    ('b1000000-0000-0000-0000-000000000001', NULL, 'Makanan & Minuman', 'EXPENSE', 'food',          true),
    ('b1000000-0000-0000-0000-000000000002', NULL, 'Transportasi',      'EXPENSE', 'transport',     true),
    ('b1000000-0000-0000-0000-000000000003', NULL, 'Belanja',           'EXPENSE', 'shopping',      true),
    ('b1000000-0000-0000-0000-000000000004', NULL, 'Tagihan & Utilitas','EXPENSE', 'bills',         true),
    ('b1000000-0000-0000-0000-000000000005', NULL, 'Kesehatan',         'EXPENSE', 'health',        true),
    ('b1000000-0000-0000-0000-000000000006', NULL, 'Pendidikan',        'EXPENSE', 'education',     true),
    ('b1000000-0000-0000-0000-000000000007', NULL, 'Hiburan',           'EXPENSE', 'entertainment', true),
    ('b1000000-0000-0000-0000-000000000008', NULL, 'Tempat Tinggal',    'EXPENSE', 'housing',       true),
    ('b1000000-0000-0000-0000-000000000009', NULL, 'Pengeluaran Lain',  'EXPENSE', 'other_expense', true);
