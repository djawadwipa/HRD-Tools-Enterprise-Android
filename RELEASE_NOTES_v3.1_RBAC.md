# Release Notes — Sinergi HRD v3.1 RBAC Pilot

**Tanggal:** 11 Juli 2026  
**Version name:** `3.1.0-rbac-pilot`  
**Version code:** `7`

## Fitur baru

- Tiga jenis akun: Kandidat, Perusahaan/HRD, dan Administrator.
- Login dua jalur tanpa pemilihan role manual.
- Portal kandidat dengan kode akses dan PIN.
- Navigasi dan dashboard berbeda per role.
- Pembuatan/reset/nonaktifkan akses kandidat.
- Relasi akun kandidat dengan satu data peserta.
- Scope perusahaan lokal melalui `companyId`.
- Kandidat hanya melihat tugas, profil, dan hasil miliknya.
- Administrator memperoleh menu akun staf dan audit.
- Sesi aktif terikat kepada akun yang memulainya.

## Perubahan database

Room database naik dari versi 4 ke versi 5. Migrasi menambahkan kolom dan indeks RBAC tanpa menghapus data lama.

Akun legacy `ASSESSOR` dan `VIEWER` dipertahankan sebagai akun staf `COMPANY_HRD`.

## Keamanan

- Kandidat tidak dapat masuk melalui portal staf.
- HRD/Admin tidak dapat masuk melalui portal kandidat.
- Kandidat tidak dapat mengelola peserta, paket, laporan penuh, pengguna, audit, backup, atau konfigurasi.
- Data kandidat difilter dengan `participantId`.
- Data HRD difilter dengan `companyId`.
- Resume sesi lintas akun diblokir.

## Build

GitHub Actions debug menjalankan:

```text
testDebugUnitTest
lintDebug
assembleDebug
```

Artifact APK:

```text
Sinergi-HRD-v3.1-RBAC-Debug-APK
```
