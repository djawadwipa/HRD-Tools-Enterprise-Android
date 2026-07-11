# Sinergi HRD Enterprise v3.1 RBAC Pilot

**Custom Assessment Engine — Android Native**

Sinergi HRD Enterprise v3.1 menambahkan pemisahan akun dan hak akses untuk tiga kelompok pengguna:

1. **Kandidat / HRD Talent** — mengakses profil sendiri, paket yang ditugaskan, proses asesmen, dan ringkasan hasil sendiri.
2. **Perusahaan / HRD** — mengelola kandidat perusahaan, kode akses, paket asesmen, hasil, laporan, dan fitur operasional HR.
3. **Administrator** — mengelola akun staf, kebijakan keamanan, audit trail, backup/restore, konfigurasi, dan fitur administrasi lanjutan.

Project tetap merupakan aplikasi Android native murni: Kotlin, Jetpack Compose, Material 3, Room Database, DataStore, Android BiometricPrompt, dan GitHub Actions. Tidak memakai WebView, PWA, React, Vite, Capacitor, Cordova, atau wrapper browser.

## Login dua jalur

Halaman awal tidak menyediakan pilihan role manual.

```text
Mulai Asesmen
└── Kandidat memasukkan kode akses + PIN

Masuk sebagai HRD
└── HRD dan Administrator memasukkan username + PIN
    └── Role dibaca otomatis dari akun
```

Administrator tidak memiliki tombol login publik terpisah. Biometrik hanya tersedia bagi akun staf HRD/Administrator yang telah mengaktifkannya.

## RBAC dan scope data

Role tersimpan:

```kotlin
CANDIDATE
COMPANY_HRD
ADMIN
```

Penerapan pembatasan mencakup:

- navigasi dan menu berbeda per role;
- route khusus kandidat, HRD, dan administrator;
- pemfilteran `participants`, `results`, `packages`, `assignments`, audit, proctoring, dan data operasional pada ViewModel;
- pemeriksaan hak akses pada operasi repository;
- relasi akun kandidat ke `participantId`;
- scope lokal perusahaan melalui `companyId`;
- sesi asesmen terikat pada akun yang memulainya agar tidak dilanjutkan oleh akun lain.

Akun legacy `ASSESSOR` dan `VIEWER` dimigrasikan menjadi `COMPANY_HRD`, bukan kandidat, karena tidak memiliki hubungan aman dengan satu peserta.

## Alur pilot

```text
Administrator pertama dibuat saat aktivasi aplikasi
        ↓
Administrator membuat akun HRD
        ↓
HRD membuat kandidat dan paket asesmen
        ↓
HRD membuat kode akses + PIN kandidat
        ↓
Kandidat masuk melalui Mulai Asesmen
        ↓
Kandidat hanya melihat paket dan hasil miliknya
```

## Empat instrumen aktif

1. **16 Tipe Preferensi Kerja** — `SHRD-M1-WP16`
2. **4 Gaya Perilaku Kerja** — `SHRD-M2-WBS4`
3. **Tes Penalaran Kognitif Nonklinis** — `SHRD-M3-RC40`
4. **Tes Kecepatan dan Akurasi Kerja** — `SHRD-M4-SAW`

Data build disimpan sebagai JSON tervalidasi, dimuat ke Room, lalu dihitung oleh Kotlin scoring engine. APK tidak membuka DOCX atau XLSX ketika tes berlangsung.

## Fitur utama

- login PIN dua jalur dan lockout percobaan gagal;
- kode akses kandidat yang dapat dibuat, direset, diaktifkan, atau dinonaktifkan HRD;
- dashboard dan bottom navigation berbeda per role;
- autosave dan pemulihan sesi;
- timer persisten, proctoring, back lock, dan proteksi screenshot;
- hasil dimensi, kategori, profil, interpretasi, dan catatan verifikasi;
- paket asesmen dan assignment kandidat;
- PDF, CSV, JSON, print, dan share untuk HRD/Admin;
- kandidat memperoleh tampilan hasil terbatas;
- audit trail khusus Administrator;
- Room migration 4→5 tanpa destructive migration;
- backup/restore schema 5;
- workflow GitHub Actions untuk test, lint, dan APK.

## Database dan kompatibilitas

- `applicationId`: `id.djawa.hrdtools`
- Database: `hrd_tools.db`
- Room database version: **5**
- Migrasi baru: `MIGRATION_4_5`
- Tidak memakai `fallbackToDestructiveMigration()`.
- Hasil legacy MBTI, DISC, IQ, dan TYPING tetap dapat dibaca dan diekspor.

Kolom RBAC baru:

```text
local_users: companyId, participantId, email, accountType, status
participants: companyId
assessment_packages: companyId
```

## Build lokal

Persyaratan: Android Studio stabil, JDK 17, dan Android SDK 35.

```bash
chmod +x gradlew
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

APK debug:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions

Workflow debug:

```text
.github/workflows/android-debug-apk.yml
```

Artifact APK:

```text
Sinergi-HRD-v3.1-RBAC-Debug-APK
```

Workflow release unsigned:

```text
.github/workflows/android-release-apk.yml
```

Artifact:

```text
Sinergi-HRD-v3.1-RBAC-Unsigned-Release-APK
```

## Pengujian

- golden tests untuk empat strategi skoring;
- integrity policy tests;
- PIN hashing tests;
- CSV parser tests;
- migration 3→4 test;
- migration 4→5 RBAC test;
- role compatibility test;
- JSON package validation dan checksum verification.

Lihat `RBAC_IMPLEMENTATION_v3.1.md`, `RELEASE_NOTES_v3.1_RBAC.md`, dan `BUILD_VALIDATION_v3.1.md`.

## Batasan versi pilot

Versi ini menerapkan RBAC pada database lokal untuk pilot satu instalasi/perangkat. `companyId` telah disiapkan sebagai fondasi pemisahan perusahaan, tetapi aplikasi belum memakai backend terpusat. Penggunaan kandidat dari banyak HP, sinkronisasi real-time, reset password melalui email, tenant isolation server-side, dan administrator SaaS memerlukan backend seperti Supabase/Firebase atau layanan khusus.

Instrumen bersifat pilot dan non-diagnostik. Hasil tidak boleh menjadi satu-satunya dasar keputusan ketenagakerjaan.

## Developer

**Nick Name:** Djawa Dwipa  
**Email:** fanyagung@gmail.com
