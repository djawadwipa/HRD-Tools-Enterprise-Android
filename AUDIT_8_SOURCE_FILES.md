# Audit Delapan File Sumber

## Sumber yang diaudit

| Modul | DOCX | XLSX | Keputusan runtime |
|---|---|---|---|
| M1 | 16 Tipe Preferensi Kerja.docx | 16 Tipe Preferensi Kerja.xlsx | Generic Likert + bipolar preference scoring |
| M2 | 4 Gaya Perilaku Kerja.docx | 4 Gaya Perilaku Kerja.xlsx | Generic Likert + POMP multidimensi |
| M3 | Test Penalaran Kognitif Nonklinis.docx | Test Penalaran Kognitif Nonklinis.xlsx | Objective test + keyed correctness |
| M4 | Kecepatan Akurasi.docx | Kecepatan Akurasi.xlsx | Dedicated timed performance runner |

## Modul 1 — 16 Tipe Preferensi Kerja

- Assessment ID: `SHRD-M1-WP16`
- Versi instrumen/skoring: `1.1.0`
- 64 pernyataan Likert 1–5.
- 48 butir membentuk empat dimensi bipolar: KR, PV, AH, dan TF.
- 16 butir membentuk indeks Kebutuhan Struktur (KS) dan Adaptasi Tim (AT).
- Reverse item: M1-Q050, Q052, Q054, Q056, Q058, Q060, Q062, Q064.
- Seluruh butir wajib dijawab.
- Straight-lining di atas 80% memicu `REVIEW_REQUIRED`, bukan pembatalan otomatis.
- Workbook memiliki 13 sheet dan memuat 530 formula pada area contoh/golden/control.

## Modul 2 — 4 Gaya Perilaku Kerja

- Assessment ID: `SHRD-M2-WBS4`
- Versi instrumen/skoring: `1.1.0`
- 64 pernyataan Likert 1–5.
- Empat dimensi: H–Penggerak, R–Penghubung, S–Penjaga, K–Penelaah.
- Masing-masing dimensi memiliki 16 item.
- Reverse item: M2-Q049 sampai M2-Q064.
- Skor mentah 16–80 ditransformasikan menjadi POMP 0–100.
- Tie tidak boleh dipecahkan berdasarkan urutan kolom.
- Workbook memiliki 14 sheet dan memuat 870 formula.

## Modul 3 — Tes Penalaran Kognitif Nonklinis

- Assessment ID: `SHRD-M3-RC40`
- Versi instrumen/skoring: `1.1-pilot`
- 40 soal pilihan tunggal.
- Lima dimensi, delapan soal per dimensi: POLA, LOGIKA, INFORMASI, MASALAH, KONSISTENSI.
- Benar = 1; salah/kosong/tidak valid = 0.
- Timer aktif 45 menit.
- Completion: `COMPLETE` ≥90%, `PARTIAL` 75–89,99%, `INCOMPLETE` <75%.
- Kategori pilot: Kuat, Memadai, Berkembang, Perlu Verifikasi Lebih Lanjut.
- Workbook memiliki 14 sheet dan memuat 2.042 formula.

## Modul 4 — Tes Kecepatan dan Akurasi Kerja

- Assessment ID: `SHRD-M4-SAW`
- Versi instrumen/skoring: `3.0-PILOT`
- 10 butir latihan dan 159 butir aktif.
- Subtes A: 40 butir/4 menit.
- Subtes B: 30 butir/5 menit.
- Subtes C: 25 butir/5 menit.
- Subtes D: 64 butir/8 menit.
- Menghitung kecepatan penyelesaian, kecepatan benar, akurasi, error ratio, omission, not reached, konsistensi, dan Indeks Ringkasan Pilot.
- `OMITTED` berbeda dari `NOT_REACHED`.
- Workbook memiliki 17 sheet dan memuat 1.072 formula.

## Konflik dan keputusan implementasi

1. DOCX dipakai untuk narasi; XLSX dipakai untuk angka dan aturan skor.
2. Tidak ada macro atau external link yang dijalankan dalam APK.
3. Rumus dikonversi menjadi strategi Kotlin; Excel tidak dibundel sebagai mesin runtime.
4. M1/M2 tidak diberi countdown keras; durasi tetap dilacak.
5. M3 dan M4 menggunakan timer ketat sesuai spesifikasi.
6. M4 tidak memakai runner Likert karena memiliki subtes, latihan, timer per blok, dan status item berbasis jangkauan waktu.
7. Semua hasil menyimpan versi instrumen, versi skoring, checksum definisi, session ID, dan status legacy.

## Status audit

Delapan file dapat dipetakan ke package JSON dan Kotlin scoring engine. Tidak ada formula yang sengaja diabaikan pada empat jalur skoring utama. Parameter pilot tetap harus dikalibrasi dengan data lapangan sebelum digunakan untuk keputusan berdampak tinggi.
