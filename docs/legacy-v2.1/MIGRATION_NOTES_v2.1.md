# Migration Notes — v2.0/v2.0.1 ke Sinergi HRD v2.1

## Yang dipertahankan

- Application ID: `id.djawa.hrdtools`
- Database file: `hrd_tools.db`
- Data peserta, hasil, akun lokal, paket, assignment, dan audit versi lama.

## Migrasi Room 2 → 3

Tabel baru:

- `assessment_integrity`
- `proctoring_events`
- `question_timings`
- `role_templates`
- `kpi_definitions`
- `operational_fit_results`
- `compensation_scenarios`
- `employee_performance`
- `model_calibrations`

Migration dibuat eksplisit di `HrdDatabase.MIGRATION_2_3` dan tidak memakai `fallbackToDestructiveMigration()`.

## Setelah APK diperbarui

1. Buka aplikasi.
2. Login menggunakan akun/PIN lama.
3. Buka **Setelan → Enterprise Center → Security Center**.
4. Atur mode ketat, batas pelanggaran, penalti, dan proteksi layar.
5. Aktifkan biometric login setelah fingerprint/face terdaftar di Android.
6. Buka Operational Fit Insight untuk membuat template posisi default.
7. Buat backup JSON v3 setelah verifikasi data.

## Catatan

Uninstall aplikasi sebelum memasang v2.1 akan menghapus database lokal. Lakukan backup terlebih dahulu apabila APK lama masih terpasang dan memuat data penting.
