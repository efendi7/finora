# DESIGN.md — Finora

Design contract untuk frontend Finora. File ini adalah **identitas visual project** — dipakai bersama skill `ui-ux-pro-max`, tapi kalau ada konflik aturan, **file ini yang menang** karena ini spesifik ke Finora, bukan aturan umum.

---

## 1. Design Direction

Finora harus terasa:
- **terpercaya** (trustworthy) — ini app finansial, bukan app hiburan
- **tenang** (calm) — angka uang gampang bikin cemas, UI harus membantu, bukan menambah stress
- **presisi** — data finansial harus terbaca jelas, jangan ambigu
- **sedikit playful** di bagian gamifikasi (streak, badge) — tapi jangan sampai kesan childish di bagian data serius (saldo, transaksi)

Hindari kesan generic fintech-startup-template (yang isinya gradient biru-ungu + card melayang + ilustrasi 3D generik).

---

## 2. Typography

- **Primary (UI/body):** Inter atau sejenis (sans-serif netral, readable di angka)
- **Numerik/angka besar (saldo, dashboard):** pertimbangkan font dengan tabular figures yang jelas (misal Inter dengan `font-variant-numeric: tabular-nums`) — angka harus align rapi di tabel/list transaksi
- Maksimal 2 font family dalam satu halaman
- Hierarki ukuran jelas: jangan semua teks di angka 14-16px — angka saldo besar harus jauh lebih dominan dari label

---

## 3. Color

| Role | Warna | Catatan |
|---|---|---|
| Primary | Teal (`#0F766E` — sesuaikan shade final) | Warna identitas utama Finora |
| Secondary/Dark | Black/near-black (`#0A0A0A` – `#171717`) | Dipakai untuk teks utama, elemen kontras tinggi |
| Background | Off-white / very light neutral | Jangan pure white flat, kasih sedikit warmth/tint |
| Surface (card) | Sedikit beda tone dari background, bukan shadow berat | |
| Success (income/positif) | Green, bukan neon | |
| Danger (expense besar/over-budget) | Red yang tidak terlalu alarm-ish untuk penggunaan sehari-hari | |
| Muted text | Gray netral | |

**Dilarang:** gradient ungu-biru generik ala SaaS template, warna neon berlebihan.

---

## 4. Layout

- Dashboard **tidak harus selalu grid-of-cards simetris** — beri hierarki: saldo total & forecast jadi fokus utama, bukan card sejajar sama besar dengan yang lain.
- Hindari center-align semua section — gunakan alignment kiri untuk list/tabel data (lebih natural buat scanning angka).
- Whitespace disengaja, bukan filler kosong tanpa fungsi.
- Mobile-first: karena app finance dipakai spontan (nyatet pengeluaran on-the-go), prioritaskan thumb-reachable action (tombol tambah transaksi mudah dijangkau, bukan di pojok atas).

---

## 5. Components

**Card**
- Border tipis atau elevation minimal, hindari shadow tebal default Tailwind (`shadow-lg`/`shadow-xl`) tanpa disesuaikan
- Radius konsisten (pilih satu skala, misal 8px/12px, jangan campur besar-kecil sembarangan)

**Button**
- Primary: warna teal solid, kontras jelas
- Secondary: outline atau ghost, bukan warna solid kedua yang bersaing dengan primary
- Destructive (hapus transaksi/akun): warna danger, dengan confirmation step — jangan one-click delete untuk data finansial

**Chart** (untuk forecast, budget progress, breakdown kategori)
- Gunakan Recharts, styling disesuaikan ke palette Finora (bukan default warna Recharts)
- Progress bar budget: warna berubah bertahap (hijau → kuning → merah) sesuai persentase terpakai, bukan biner aman/bahaya

**Empty/Loading/Error state**
- WAJIB didesain, bukan dibiarkan blank atau spinner generik tanpa konteks
- Empty state kasih call-to-action jelas ("Belum ada transaksi bulan ini, catat yang pertama")

---

## 6. Gamifikasi — Visual Treatment

- Streak & badge ditampilkan **halus, bukan mendominasi layar utama** — ini pendukung, bukan fokus utama app finansial
- Badge: ikon simpel, bukan ilustrasi ramai/kartun berlebihan
- Notifikasi achievement: toast/subtle animation, jangan modal besar mengganggu setiap kali muncul

---

## 7. Motion

- Motion untuk komunikasi: perpindahan state (budget mendekati limit), transisi halaman, feedback aksi (submit transaksi berhasil)
- Jangan animasikan setiap elemen — motion berlebihan di app finansial terasa tidak serius
- Durasi singkat (150-250ms), easing natural, hindari bounce/elastic yang playful berlebihan di area data serius

---

## 8. Anti AI-Slop Rules (checklist wajib)

```
JANGAN:
[ ] gradient ungu-biru generik
[ ] glassmorphism berlebihan
[ ] card dengan radius sangat besar di semua elemen tanpa alasan
[ ] blob/shape dekoratif melayang tanpa makna
[ ] emoji sebagai icon UI (pakai icon set konsisten, misal lucide-react)
[ ] hero section kosong besar tanpa fungsi jelas
[ ] semua section center-align
[ ] shadow berlebihan di banyak elemen sekaligus
[ ] 3 card fitur identik cuma buat mengisi ruang
[ ] elemen dekoratif tanpa tujuan semantik
[ ] font generik tanpa pertimbangan (default browser font)
```

---

## 9. Relasi dengan skill `ui-ux-pro-max`

- Skill `ui-ux-pro-max` dipakai sebagai **general taste/quality bar** (spacing, hierarchy, komposisi).
- File ini (`DESIGN.md`) dipakai sebagai **identitas spesifik Finora** (warna, tone, gamifikasi treatment).
- Kalau ada rekomendasi dari skill yang bertentangan dengan `DESIGN.md` (misal skill sugesti warna lain), **`DESIGN.md` yang diikuti**.
- Setelah implementasi UI selesai, jalankan checklist di `UI_REVIEW.md` sebelum dianggap final.
