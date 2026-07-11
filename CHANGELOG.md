# Changelog

## 3.1.0-rbac-pilot — 11 Juli 2026

- Tiga role utama: `CANDIDATE`, `COMPANY_HRD`, dan `ADMIN`.
- Login dua jalur tanpa pemilihan role manual.
- Portal kandidat menggunakan kode akses dan PIN.
- Dashboard, bottom navigation, dan route berbeda per role.
- Akun kandidat terhubung langsung ke satu `participantId`.
- Scope lokal perusahaan melalui `companyId`.
- Filtering data kandidat, hasil, paket, assignment, proctoring, dan audit.
- Repository permission checks untuk CRUD kandidat, hasil, paket, assignment, pengguna, dan backup.
- Pembuatan/reset/nonaktifkan kode akses kandidat oleh HRD/Admin.
- Sesi asesmen terikat ke akun pemilik sesi.
- Room database v5 dan migration 4→5 non-destructive.
- Backup schema v5.
- Role legacy Assessor/Viewer dimigrasikan menjadi Company HRD.
- Unit test role migration dan instrumented migration 4→5.
- Workflow GitHub Actions dan artifact diperbarui ke v3.1.

## 3.0.0-pilot — 11 Juli 2026

- Custom Assessment Engine.
- Empat instrumen milik Sinergi HRD menggantikan modul aktif lama.
- JSON package + SHA-256 checksum.
- Four-strategy Kotlin scoring engine.
- Generic Likert/objective runner dan dedicated timed performance runner.
- Room database v4 + non-destructive migration.
- Legacy Assessment v2.1 archive.
- Custom session/response/result persistence.
- Backup/restore schema v4 untuk custom assessment data.
- Updated Operational Fit, package, report, CSV, PDF, audit, and workflows.
- Golden tests dan migration test.

## 2.1.0

- Branding Sinergi HRD, biometric, proctoring, operational insight, KPI, compensation, dan calibration.
