-- V8__create_gamification_tables.sql
-- Membuat tabel user_streaks dan user_badges sesuai DATABASE.md bagian 3
-- Nama file sesuai urutan di DATABASE.md bagian 5: V8__create_gamification_tables.sql

-- ============================================================
-- Tabel: user_streaks
-- ============================================================
-- Kolom:
--   user_id         → FK ke users, UNIQUE (1 row per user, sesuai spec)
--   current_streak  → INT, DEFAULT 0
--   longest_streak  → INT, DEFAULT 0
--   last_logged_date → DATE, NULLABLE
--
-- Tidak ada created_at/updated_at — tidak disebutkan di DATABASE.md bagian 3

CREATE TABLE user_streaks (
    id               UUID  NOT NULL,
    user_id          UUID  NOT NULL,
    current_streak   INT   NOT NULL DEFAULT 0,
    longest_streak   INT   NOT NULL DEFAULT 0,
    last_logged_date DATE  NULL,

    CONSTRAINT pk_user_streaks      PRIMARY KEY (id),
    CONSTRAINT fk_user_streaks_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uq_user_streaks_user UNIQUE (user_id)
);

-- ============================================================
-- Tabel: user_badges
-- ============================================================
-- Kolom:
--   user_id    → FK ke users, NOT NULL
--   badge_code → VARCHAR(50), NOT NULL
--   earned_at  → TIMESTAMP, NOT NULL
--
-- Constraint: UNIQUE (user_id, badge_code) — badge sama tidak bisa didapat 2x
-- Tidak ada created_at/updated_at — tidak disebutkan di DATABASE.md bagian 3

CREATE TABLE user_badges (
    id         UUID         NOT NULL,
    user_id    UUID         NOT NULL,
    badge_code VARCHAR(50)  NOT NULL,
    earned_at  TIMESTAMP    NOT NULL,

    CONSTRAINT pk_user_badges         PRIMARY KEY (id),
    CONSTRAINT fk_user_badges_user    FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uq_user_badges_user_code UNIQUE (user_id, badge_code)
);
