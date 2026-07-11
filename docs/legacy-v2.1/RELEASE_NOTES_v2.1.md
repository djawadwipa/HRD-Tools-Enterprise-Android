# Release Notes — Sinergi HRD Enterprise v2.1

## Branding baru

- Nama HRD Tools diganti menjadi **Sinergi HRD Enterprise**.
- Tagline: **Pengembangan Potensi & Pemberdayaan Manusia**.
- Logo pengguna diproses menjadi app icon, adaptive icon, splash asset, horizontal logo light/dark, dan logo laporan.
- Warna utama: Corporate Navy, Sage Green, dan Soft Gold.

## Bug UI yang diperbaiki

- `Dashboard` menjadi `Beranda` dan `Pengaturan` menjadi `Setelan` agar label bottom navigation tidak pecah.
- Semua label bottom navigation satu baris.
- Placeholder `XXX` pada halaman asesmen dihilangkan.
- Empty state Paket Enterprise diperjelas.
- Label jawaban DiSC nomor 2 dan 4 diisi.
- Label jawaban MBTI nomor 2, 3, 5, dan 6 diisi.

## Ujian ketat dan anti-kecurangan

- Back diblokir sampai tes selesai.
- Timer persisten dengan monotonic clock.
- Background/app switching dicatat.
- Penalti waktu dan batas pelanggaran dapat dikonfigurasi.
- Auto-submit pada timeout atau violation limit.
- Time-tracker per pertanyaan.
- Pengacakan soal dan opsi IQ.
- Clipboard/paste/autofill massal diblokir pada Typing Test.
- Proteksi screenshot/casting selama ujian.
- Opsi Kiosk/Screen Pinning dan dukungan Lock Task untuk perangkat enterprise terkelola.
- Integrity Dashboard dan event timeline.

## Fitur enterprise baru

- Biometric login fingerprint/face.
- Operational Fit Insight.
- Template posisi dan KPI builder.
- Desain komisi dan profit-sharing.
- Input KPI aktual setelah onboarding.
- Kalibrasi korelasi internal dengan minimum sampel.
- Backup/restore schema v3 untuk data operasional dan proctoring.

## Data dan migrasi

- Room Database: versi 2 → 3.
- Tidak menggunakan destructive migration.
- Package/application ID dan nama database tetap untuk kompatibilitas update.
