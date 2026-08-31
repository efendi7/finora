# docs/features/gamification.md

## Nama Fitur
Gamifikasi (Streak & Badge)

## Status
`[x] Ready for dev`

---

## 1. Requirement

User mendapat feedback motivasional (streak harian, badge pencapaian) dari kebiasaan baik dalam mengelola keuangan (rutin mencatat, tidak melebihi budget).

**User story:**
```
Sebagai pengguna, saya ingin melihat streak konsisten mencatat transaksi,
supaya saya termotivasi membangun kebiasaan baik mencatat keuangan.

Sebagai pengguna, saya ingin mendapat badge atas pencapaian tertentu,
supaya saya merasa dihargai atas kedisiplinan finansial saya.
```

---

## 2. Database

Tabel: `user_streaks`, `user_badges` (lihat `DATABASE.md`).

---

## 3. API Endpoints

Lihat `API_SPEC.md` bagian Gamification: `GET /api/v1/gamification/streak`, `GET /api/v1/gamification/badges`.
Tidak ada endpoint POST/PUT manual — streak dan badge murni hasil trigger otomatis dari aktivitas fitur lain (Transaction, Budget).

---

## 4. Business Rules

**Streak** (logic detail sudah didefinisikan di `docs/features/transaction.md` bagian 7 — file ini merangkum & mendefinisikan badge terkait streak):
```
- current_streak naik 1 tiap hari user minimal 1x create transaction, direset ke 1 kalau
  ada hari terlewat tanpa transaksi.
- longest_streak adalah rekor tertinggi current_streak yang pernah dicapai, tidak pernah turun.
```

**Badge — daftar definitif Fase 1:**
```
| badge_code            | Trigger                                                          |
|------------------------|-------------------------------------------------------------------|
| STREAK_7DAYS           | current_streak mencapai 7                                        |
| STREAK_30DAYS          | current_streak mencapai 30                                       |
| BUDGET_NINJA_3MONTH    | Tidak pernah exceeded budget di kategori manapun, 3 bulan berturut|
| FIRST_TRANSACTION      | Transaksi pertama user berhasil dibuat                           |
| MULTI_ACCOUNT          | User punya minimal 3 account aktif                                |
```

```
- Badge HANYA diberikan sekali per user (constraint unique user_id+badge_code) — kalau kondisi
  trigger terpenuhi lagi di kemudian hari, TIDAK diberikan ulang.
- Pengecekan trigger badge dilakukan di TEMPAT YANG RELEVAN:
  - STREAK_7DAYS, STREAK_30DAYS, FIRST_TRANSACTION → dicek di TransactionService setelah create
    transaksi berhasil (bagian dari alur yang sama, bukan scheduled job terpisah)
  - MULTI_ACCOUNT → dicek di AccountService setelah create account berhasil
  - BUDGET_NINJA_3MONTH → dicek oleh scheduled job bulanan terpisah (jalan tanggal 1 tiap bulan,
    evaluasi bulan yang baru saja selesai)
- Pemberian badge TIDAK BOLEH memblokir/memperlambat response utama (misal create transaction) —
  kalau perlu, jalankan pengecekan badge setelah response utama disiapkan, tapi tetap dalam
  request yang sama untuk Fase 1 (async/event-driven proper ditunda ke Fase 2, cukup pastikan
  logic badge check ringan/cepat).
```

---

## 5. Validation

Tidak ada input user langsung untuk fitur ini (semua trigger otomatis dari sistem).

---

## 6. UI

Streak ditampilkan halus di dashboard (bukan modal besar), badge di halaman profil/achievement terpisah. Notifikasi toast singkat saat badge baru didapat. Sesuai `DESIGN.md` bagian 6.

---

## 7. Gamifikasi

*(N/A — file ini sendiri adalah fitur gamifikasi)*

---

## 8. Out of Scope

```
- Tidak termasuk: leaderboard antar-user, XP/level system, challenge mingguan/bulanan custom,
  reward yang bisa ditukar (poin ke reward nyata), badge yang bisa hilang/downgrade.
- Ditunda: notifikasi push real-time saat dapat badge (Fase 1 cukup expose lewat endpoint,
  di-fetch saat user buka halaman terkait).
```

---

## 9. Test Scenario

```
- Happy path: create transaksi pertama kali → badge FIRST_TRANSACTION didapat, streak = 1
- Happy path: create transaksi 7 hari berturut-turut → badge STREAK_7DAYS didapat tepat di hari ke-7
- Happy path: create account ke-3 → badge MULTI_ACCOUNT didapat
- Edge case: user sudah punya badge, kondisi trigger terpenuhi lagi → badge TIDAK diberikan dobel
- Edge case: user terlewat 1 hari tanpa transaksi → current_streak reset ke 1 di transaksi berikutnya
- Edge case: scheduled job BUDGET_NINJA_3MONTH jalan, user exceeded budget di bulan ke-2 dari 3
  → badge TIDAK diberikan
```

---

## 10. Acceptance Criteria

```
[ ] Streak logic terintegrasi benar di TransactionService (lihat transaction.md bagian 7)
[ ] Semua 5 badge di bagian 4 punya trigger logic yang benar dan tidak diberikan dobel
[ ] Endpoint GET streak & GET badges sesuai API_SPEC.md
[ ] Scheduled job BUDGET_NINJA_3MONTH berjalan bulanan dan tidak menghitung ulang bulan yang
    sudah pernah dievaluasi
[ ] Unit test mencakup semua skenario di bagian 9
```
