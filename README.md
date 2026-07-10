# HRD Tools Enterprise v2.0 — Native Android

**Assess People. Discover Potential.**

HRD Tools adalah aplikasi Android native murni untuk screening awal SDM melalui MBTI 16 Personalities, DiSC, Tes IQ & Penalaran nonklinis, dan Typing Test. Seluruh asesmen inti bekerja offline dan menyimpan data secara lokal.

## Developer

**Nick Name:** Djawa Dwipa  
**Email:** fanyagung@gmail.com

## Teknologi

- Kotlin, Jetpack Compose, Material 3
- MVVM ringan + Repository
- Room Database dan DataStore
- Android PdfDocument, Print Framework, Sharesheet, FileProvider
- Minimum Android 8.0 / API 26
- Application ID: `id.djawa.hrdtools`

## Fitur v2.0 Enterprise

- Onboarding dan disclaimer wajib
- CRUD peserta dan batch
- MBTI 32 pernyataan orisinal dengan empat dimensi
- DiSC 24 indikator perilaku D/I/S/C
- Tes penalaran 20 soal numerik, verbal, logika, dan pola
- Typing Test 30 detik, 1, 3, dan 5 menit
- Histori hasil tersimpan di Room
- Dashboard statistik
- Export PDF, CSV, JSON
- Backup dan restore seluruh database melalui JSON tervalidasi
- Cetak Android Print Framework
- Bagikan laporan melalui Android Sharesheet
- Data demo 10 peserta dan 40 hasil
- Dark mode
- Logo adaptive icon, splash, horizontal light/dark
- Unit test skoring, PIN hashing, dan parser CSV
- Akun lokal dengan role Admin, Assessor, dan Viewer
- PIN PBKDF2, lockout login, biometrik, dan auto-lock
- Paket asesmen kustom dan assignment peserta
- Perbandingan maksimal lima peserta
- Audit trail operasional
- Impor dan ekspor peserta CSV massal
- Branding organisasi

## Batasan penting

Instrumen ini dibuat sebagai screening awal dan tidak menggantikan pemeriksaan psikolog. Pertanyaannya orisinal dan bukan salinan instrumen komersial berlisensi. Jangan menjadikan hasil sebagai satu-satunya dasar menerima, menolak, mempromosikan, atau memberhentikan seseorang.

## Build di Android Studio

1. Gunakan Android Studio stabil dengan JDK 17.
2. Buka folder root project.
3. Tunggu Gradle Sync selesai.
4. Pilih konfigurasi `app` dan jalankan pada perangkat Android API 26+.

Build manual:

```bash
chmod +x gradlew
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

APK berada di:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Build melalui GitHub Actions

Workflow: `.github/workflows/android-debug-apk.yml`

1. Push project ke branch `main`.
2. Buka repository GitHub → **Actions**.
3. Pilih **Android Debug APK**.
4. Buka run berwarna hijau.
5. Scroll ke bagian **Artifacts**.
6. Download `HRD-Tools-Enterprise-Debug-APK`.

Workflow menggunakan Java 17 dan `actions/upload-artifact@v4`.

## Upload melalui Termux

```bash
pkg update -y
pkg upgrade -y
pkg install git unzip openjdk-17 -y
termux-setup-storage
cd /storage/emulated/0/Download
unzip HRD-Tools-Native-Android-v2.0.zip
cd HRD-Tools-Native-Android-v2.0
chmod +x gradlew
git init
git add .
git commit -m "HRD Tools Enterprise v2.0"
git branch -M main
git remote add origin https://github.com/USERNAME/HRD-Tools-Native-Android.git
git push -u origin main
```

Saat GitHub meminta password, gunakan **Personal Access Token**, bukan password akun. Jangan menyimpan token di source code, README, screenshot, atau file project.

## Struktur utama

```text
app/src/main/java/id/djawa/hrdtools/
├── data/          # Room, DAO, repository
├── domain/        # bank soal dan skoring
├── settings/      # DataStore
├── ui/            # Compose screens
├── util/          # PDF/CSV/JSON/print/share
├── HrdApplication.kt
├── HrdViewModel.kt
└── MainActivity.kt
```

## Mengganti logo

Aset sumber ada di `brand-assets/`. Aset Android berada di `app/src/main/res/drawable` dan folder `mipmap-*`. Pertahankan nama resource atau perbarui referensi di manifest dan PDF exporter.

## Privasi

Aplikasi tidak meminta izin kontak, SMS, call log, mikrofon, kamera, atau internet. Data tersimpan di database lokal perangkat. Lihat `PRIVACY_POLICY.md`.

## Troubleshooting

- **Gradle gagal mengunduh:** pastikan internet aktif saat build pertama.
- **Java tidak cocok:** gunakan JDK 17.
- **APK tidak muncul:** buka log langkah `Build debug APK` di Actions.
- **Artifact tidak ada:** pastikan langkah build dan upload berwarna hijau.
- **Termux permission denied:** jalankan `chmod +x gradlew`.


## Enterprise v2.0

Lihat [ENTERPRISE_FEATURES.md](ENTERPRISE_FEATURES.md) untuk matriks akses, keamanan, paket asesmen, CSV, audit trail, dan integrasi logo.
