# Implementasi RBAC v3.1 — Sinergi HRD

## Keputusan desain

Role tidak dipilih oleh pengguna saat login. Aplikasi memverifikasi kredensial, membaca role yang tersimpan, lalu membentuk navigasi dan scope data yang sesuai.

## Role

| Role | Fungsi utama |
|---|---|
| `CANDIDATE` | Kandidat / HRD Talent |
| `COMPANY_HRD` | Perusahaan / HRD |
| `ADMIN` | Administrator |

## Portal login

- **Mulai Asesmen:** kode akses kandidat + PIN.
- **Masuk sebagai HRD:** username + PIN bagi HRD dan Administrator.
- Administrator tidak memiliki tombol login publik tersendiri.
- Biometrik hanya dapat dipakai oleh akun staf.

## Navigasi

### Kandidat

- Beranda
- Asesmen Saya
- Hasil Saya
- Profil

### Perusahaan / HRD

- Dashboard
- Kandidat
- Asesmen
- Laporan
- Perusahaan

### Administrator

- Sistem
- Perusahaan
- Pengguna
- Audit
- Setelan

## Data model

### `local_users`

- `companyId`
- `participantId`
- `email`
- `accountType`
- `status`

### `participants`

- `companyId`

### `assessment_packages`

- `companyId`

Akun kandidat wajib mempunyai `participantId`. Akun HRD dan Administrator tidak menggunakan `participantId`.

## Pembatasan akses

1. **UI visibility:** tombol dan fungsi yang tidak berwenang tidak ditampilkan.
2. **Navigation graph:** route sensitif hanya didaftarkan untuk role yang diizinkan.
3. **ViewModel scope:** flow data disaring berdasarkan role, `companyId`, dan `participantId`.
4. **Repository authorization:** operasi CRUD penting memeriksa actor dan scope sebelum menyentuh database.

## Aturan scope

- Kandidat: hanya `participantId` miliknya.
- HRD: hanya data dengan `companyId` yang sama.
- Administrator: akses administratif sesuai fungsi lokal aplikasi.

## Kode akses kandidat

HRD/Admin dapat:

- membuat kode akses;
- mereset kode dan PIN;
- mengaktifkan atau menonaktifkan akses;
- menghapus akun kandidat secara otomatis ketika kandidat dihapus.

Format kode: 4–30 karakter, huruf/angka/titik/garis bawah/tanda minus. PIN mengikuti kebijakan 6–12 angka.

## Migrasi legacy

`ASSESSOR` dan `VIEWER` dimigrasikan ke `COMPANY_HRD`. Akun tersebut tidak dijadikan kandidat karena database lama tidak menyediakan hubungan terpercaya dengan satu peserta.

## Sesi asesmen

DataStore menyimpan `activeAssessmentUserId`. Resume otomatis hanya dilakukan apabila akun yang sedang login sama dengan pemilik sesi. Logout menghapus pointer sesi aktif agar akun berikutnya tidak diarahkan ke sesi pengguna sebelumnya.

## Batasan

RBAC ini ditujukan untuk pilot lokal satu instalasi. `companyId` menjadi fondasi tenant scope, tetapi isolasi server-side dan sinkronisasi lintas perangkat belum tersedia tanpa backend.
