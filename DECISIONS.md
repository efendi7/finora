# DECISIONS.md — Finora

Log keputusan arsitektur yang sudah final. Tujuan file ini: supaya agent (atau developer di sesi berbeda) **tidak mempertanyakan ulang atau mengubah** keputusan yang sudah disepakati tanpa alasan eksplisit baru.

Format tiap entry: keputusan, alasan singkat, tanggal.

---

## D001 — ID pakai UUID, bukan auto-increment Long
**Keputusan:** Semua primary key entity pakai `UUID`.
**Alasan:** Menghindari ID yang mudah ditebak (enumerable) untuk data finansial, memudahkan merge data lintas environment kalau perlu nanti.
**Tanggal:** 2026-08-26

## D002 — Response API selalu dibungkus `ApiResponse<T>`
**Keputusan:** Tidak ada endpoint yang return raw object/list langsung.
**Alasan:** Konsistensi kontrak API, memudahkan frontend handle success/error secara seragam.
**Tanggal:** 2026-08-26

## D003 — Service konkret, bukan interface + implementation
**Keputusan:** Default semua Service adalah class konkret. Interface hanya dibuat kalau ada kebutuhan polymorphism nyata.
**Alasan:** Menghindari boilerplate yang tidak perlu untuk project skala ini.
**Tanggal:** 2026-08-26

## D004 — Transfer antar-account: 2 baris transaksi terhubung, BUKAN double-entry ledger penuh (Fase 1)
**Keputusan:** Transfer dicatat sebagai transaksi EXPENSE di akun asal + INCOME di akun tujuan, dihubungkan lewat `transfer_pair_id`.
**Alasan:** Double-entry ledger penuh (debit/credit account per transaksi) masuk Fase 2 supaya Fase 1 tetap fokus dan achievable.
**Tanggal:** 2026-08-26

## D005 — Uang selalu `BigDecimal`, precision(19,2)
**Keputusan:** Tidak ada representasi uang pakai `double`/`float` di manapun.
**Alasan:** Standar wajib untuk aplikasi finansial, menghindari floating point error.
**Tanggal:** 2026-08-26

## D006 — Balance di tabel `accounts` adalah denormalized running balance
**Keputusan:** `accounts.balance` disimpan langsung, diupdate tiap ada transaksi baru dalam transaction boundary yang sama — bukan dihitung ulang dari SUM semua transaksi tiap kali dibaca.
**Alasan:** Performa baca (dashboard, list akun) jauh lebih cepat. Trade-off: butuh disiplin `@Transactional` supaya tidak inconsistent.
**Tanggal:** 2026-08-26

## D007 — Fitur di luar Fase 1 ditunda (bukan dihapus)
**Keputusan:** Double-entry ledger penuh, idempotency key, audit trail, debt payoff simulator, financial health score → masuk Fase 2, tidak dikerjakan sebelum Fase 1 selesai & stabil.
**Alasan:** Menghindari scope creep, memastikan progres bertahap yang bisa diselesaikan.
**Tanggal:** 2026-08-26

## D008 — Feature-based package structure, bukan layer-based
**Keputusan:** Package diorganisir per fitur (`account/`, `transaction/`, dst), bukan per layer (`controllers/`, `services/`, `repositories/`).
**Alasan:** Lebih mudah dikasih sebagai context ke AI agent per-task, mengurangi kebutuhan buka banyak folder untuk 1 fitur.
**Tanggal:** 2026-08-26

## D009 — Enum disimpan sebagai STRING di database, bukan ORDINAL
**Keputusan:** `@Enumerated(EnumType.STRING)` untuk semua enum yang dipetakan ke kolom database.
**Alasan:** `ORDINAL` rawan bug kalau urutan enum berubah di kemudian hari — data lama bisa salah tafsir.
**Tanggal:** 2026-08-26

---

## Cara menambah entry baru

Kalau ada keputusan arsitektur baru yang disepakati (bukan detail implementasi kecil), tambahkan entry baru dengan format yang sama, nomor urut lanjut (`D010`, dst). Jangan edit/hapus entry lama — kalau keputusan berubah, buat entry baru yang menyatakan perubahannya dan alasannya, referensikan nomor entry lama yang digantikan.