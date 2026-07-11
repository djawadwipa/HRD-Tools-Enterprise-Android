# Sinergi HRD Enterprise v3.0

**Custom Assessment Engine — Android Native**

Sinergi HRD Enterprise v3.0 mengganti empat instrumen aktif lama dengan empat instrumen milik Sinergi HRD:

1. **16 Tipe Preferensi Kerja** — `SHRD-M1-WP16`
2. **4 Gaya Perilaku Kerja** — `SHRD-M2-WBS4`
3. **Tes Penalaran Kognitif Nonklinis** — `SHRD-M3-RC40`
4. **Tes Kecepatan dan Akurasi Kerja** — `SHRD-M4-SAW`

Project tetap merupakan aplikasi Android native murni: Kotlin, Jetpack Compose, Material 3, Room Database, DataStore, Android BiometricPrompt, dan GitHub Actions. Tidak menggunakan WebView, PWA, React, Vite, Capacitor, Cordova, atau wrapper browser.

## Prinsip sumber instrumen

- DOCX adalah sumber resmi tujuan, petunjuk, pertanyaan, interpretasi, wawancara, rekomendasi, dan disclaimer.
- XLSX adalah sumber resmi bobot, kunci, reverse scoring, normalisasi, kategori, quality flag, dan golden test.
- APK tidak membuka Excel saat peserta mengerjakan tes.
- Data build disimpan sebagai JSON tervalidasi, dimuat ke Room, lalu dihitung oleh Kotlin scoring engine.

## Arsitektur asesmen

```text
Custom Assessment Engine
├── BIPOLAR_PREFERENCE       → Modul 1
├── MULTI_STYLE_POMP         → Modul 2
├── KEYED_CORRECTNESS        → Modul 3
└── TIMED_SPEED_ACCURACY     → Modul 4
```

M1 dan M2 memakai generic questionnaire runner. M3 memakai objective test runner dengan timer 45 menit. M4 memakai performance runner khusus dengan latihan, timer A/B/C, empat blok fokus D masing-masing dua menit, distinction `OMITTED` dan `NOT_REACHED`, serta perpindahan subtes/blok otomatis.

## Fitur utama

- Empat instrumen Sinergi HRD ditanam tetap di APK.
- Autosave dan pemulihan sesi.
- Time-tracker per pertanyaan.
- Timer persisten dan deteksi pindah aplikasi.
- Back-navigation lock ketika tes aktif.
- Screenshot protection selama sesi sesuai pengaturan.
- Quality flag dan integrity status.
- Hasil per dimensi, kategori, profil, interpretasi, serta catatan verifikasi.
- Legacy Assessment v2.1 tetap dapat dibuka dan diekspor, tetapi tidak dipakai untuk sesi baru.
- Login PIN, fingerprint/biometrik wajah yang didukung Android, role Admin/Assessor/Viewer, audit trail, paket asesmen, Operational Fit, KPI, kompensasi, backup/restore, PDF/CSV/print/share, serta branding Sinergi HRD tetap dipertahankan.

## Struktur data asesmen

```text
app/src/main/assets/assessments/
├── catalog.json
├── m1_wp16/
├── m2_wbs4/
├── m3_reasoning/
└── m4_speed_accuracy/
```

Setiap folder berisi `manifest.json`, `assessment.json`, `questions.json`, `dimensions.json`, `scoring.json`, `score_bands.json`, `result_profiles.json`, dan `test_cases.json`. Manifest menyimpan assessment ID, versi instrumen, versi skoring, schema, jumlah butir, strategi, serta checksum SHA-256. Loader memverifikasi daftar file, nama file aman, jumlah butir, kunci jawaban, dimensi, dan checksum sebelum paket dimuat.

## Database dan kompatibilitas

- `applicationId`: `id.djawa.hrdtools`
- Database: `hrd_tools.db`
- Room database version: **4**
- Migrasi: `MIGRATION_3_4`
- Tidak memakai `fallbackToDestructiveMigration()`.
- Hasil lama bertipe MBTI, DISC, IQ, dan TYPING diberi flag `isLegacy = true`.

## Build lokal

Persyaratan: Android Studio stabil, JDK 17, Android SDK 35.

```bash
chmod +x gradlew
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

APK debug dihasilkan pada:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions

Workflow debug:

```text
.github/workflows/android-debug-apk.yml
```

Artifact:

```text
Sinergi-HRD-Custom-v3.0-Debug-APK
```

Workflow release unsigned:

```text
.github/workflows/android-release-apk.yml
```

Artifact:

```text
Sinergi-HRD-Custom-v3.0-Unsigned-Release-APK
```

## Pengujian

- Golden tests untuk empat strategi skoring.
- Integrity policy tests.
- PIN hashing tests.
- CSV parser tests.
- Migration 3→4 instrumented test.
- JSON package validation dan checksum verification.

Lihat `GOLDEN_TEST_REPORT.md`, `MIGRATION_REPORT_v3.0.md`, dan `BUILD_VALIDATION_v3.0.md`.

## Batasan pilot

Keempat instrumen berstatus pilot dan non-diagnostik. Hasil tidak boleh menjadi satu-satunya dasar menerima, menolak, mempromosikan, memutasi, memberhentikan, atau menentukan kompensasi seseorang. Validasi reliabilitas, validitas, fairness, analisis butir, dan norma lokal tetap diperlukan sebelum penggunaan berisiko tinggi.

## Developer

**Nick Name:** Djawa Dwipa  
**Email:** fanyagung@gmail.com
