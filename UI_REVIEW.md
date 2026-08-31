# UI_REVIEW.md — Finora

Checklist yang WAJIB dijalankan setelah implementasi UI selesai, sebelum fitur dianggap final. Cek terhadap `DESIGN.md`.

---

## Workflow

```
IMPLEMENT UI
     ↓
JALANKAN CHECKLIST INI
     ↓
BANDINGKAN DENGAN DESIGN.md
     ↓
FIX PELANGGARAN
     ↓
FINAL
```

---

## Checklist

**Layout & Hierarchy**
```
[ ] Ada hierarki visual yang jelas (elemen penting menonjol, bukan semua sama besar)
[ ] Halaman tidak over-centered — cek apakah semua section dipaksa center-align
[ ] Card dipakai secukupnya, tidak semua elemen dibungkus card
[ ] Whitespace terasa disengaja, bukan kosong tanpa fungsi atau terlalu padat
```

**Typography**
```
[ ] Ukuran font hierarkis (bukan semua teks 14-16px rata)
[ ] Angka/saldo besar terbaca dominan sesuai kepentingannya
[ ] Tidak lebih dari 2 font family dalam satu halaman
```

**Color**
```
[ ] Palette konsisten dengan DESIGN.md (teal + black based, bukan warna acak)
[ ] Tidak ada gradient ungu-biru generik
[ ] Warna status (income/expense/warning) konsisten di seluruh halaman
```

**Component**
```
[ ] Shadow tidak berlebihan (cek apakah masih default Tailwind shadow-lg/xl tanpa disesuaikan)
[ ] Border radius konsisten antar komponen sejenis
[ ] Tidak ada 3+ card identik yang cuma mengisi ruang tanpa perbedaan konten bermakna
[ ] Icon konsisten satu set (bukan campur emoji + icon library)
```

**State Handling**
```
[ ] Loading state didesain (bukan spinner generik polos)
[ ] Empty state punya pesan + call-to-action jelas
[ ] Error state jelas dan actionable (bukan cuma "Something went wrong")
[ ] Hover/focus state ada di semua elemen interaktif
```

**Mobile/Responsive**
```
[ ] Layout mobile punya komposisi yang disengaja, bukan sekadar stack vertical tanpa penyesuaian
[ ] Aksi utama (tambah transaksi) mudah dijangkau ibu jari
```

**Gamifikasi**
```
[ ] Elemen gamifikasi (streak, badge) tidak mendominasi layar utama
[ ] Notifikasi achievement tidak mengganggu (bukan modal besar tiap kali muncul)
```

**Accessibility (dasar)**
```
[ ] Kontras warna teks-background cukup (terutama teks di atas warna primary/accent)
[ ] Semua form input punya label yang jelas (bukan cuma placeholder)
[ ] Elemen interaktif cukup besar untuk di-tap di mobile (minimal ~44px touch target)
```

**Overall Gut-Check**
```
[ ] Kalau discreenshot tanpa logo, apakah kelihatan "generic AI-generated SaaS template"?
      Kalau YA → perlu direvisi.
[ ] Apakah gamifikasi terasa pas (membantu motivasi) atau malah childish untuk konteks finansial?
```

---

## Kalau ada pelanggaran

Catat item mana yang gagal, perbaiki, jalankan ulang checklist ini sebelum lanjut ke fitur berikutnya. Jangan skip checklist ini meskipun UI "kelihatan sudah oke" — tujuan checklist ini justru menangkap hal yang tidak kelihatan salah sekilas tapi bikin UI terasa generik.