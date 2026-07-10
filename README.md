# Sinergi HRD Enterprise v2.1 — Android Native

**Pengembangan Potensi & Pemberdayaan Manusia**

Sinergi HRD Enterprise adalah aplikasi Android native untuk asesmen awal SDM, pengelolaan peserta, proctoring, analitik keselarasan operasional, desain skenario kompensasi, dan kalibrasi dengan KPI aktual.

> Aplikasi ini bukan diagnosis psikologis dan tidak boleh menjadi satu-satunya dasar penerimaan, penolakan, promosi, pemberhentian, atau penentuan upah.

## Developer

- **Nick Name:** Djawa Dwipa
- **Email:** fanyagung@gmail.com

## Teknologi

- Kotlin
- Jetpack Compose dan Material 3
- MVVM
- Room Database versi 3
- DataStore Preferences
- Kotlin Coroutines dan StateFlow
- Android BiometricPrompt
- Android Print Framework, FileProvider, dan Storage Access Framework
- Gradle Kotlin DSL

Tidak menggunakan React, HTML, JavaScript web, WebView, Capacitor, Cordova, TWA, atau PWA.

## Modul asesmen

- MBTI 16 Personalities: 32 pertanyaan orisinal, skala 1–7 lengkap.
- DiSC Personality Test: 24 indikator perilaku, skala 1–5 lengkap.
- Tes IQ dan Penalaran: 20 soal nonklinis dengan pengacakan soal dan opsi.
- Typing Test: timer, Net WPM, Gross WPM, CPM, akurasi, dan error rate.

## Perbaikan v2.1

### UI dan branding

- Nama aplikasi menjadi **Sinergi HRD Enterprise**.
- Logo terlampir tertanam pada launcher, adaptive icon, splash, login, setup admin, dashboard, About, dan PDF.
- Palet Corporate Navy `#1B3B5A`, Sage Green `#7B9D73`, dan Soft Gold `#D4AF37`.
- Label navigasi bawah dipendekkan menjadi Beranda, Peserta, Asesmen, Laporan, dan Setelan agar tidak terpotong.
- Placeholder peserta dihapus dan empty state paket enterprise diperjelas.
- Card dan tombol menggunakan radius 8–16 dp dengan white space lebih lega.
- Tipografi menggunakan geometric system sans fallback agar project tidak membawa file font eksternal.

### Proctoring dan integritas asesmen

- Mode ujian ketat aktif secara default.
- Back dan gesture back diblokir selama sesi.
- Navigasi bawah disembunyikan selama asesmen.
- Timer dimulai saat tes dibuka dan tidak berhenti saat aplikasi masuk background.
- Timer menggunakan monotonic elapsed time dengan fallback wall clock setelah reboot.
- Pindah aplikasi dicatat beserta durasi, nomor pertanyaan, penalti waktu, dan jumlah pelanggaran.
- Batas pelanggaran dan penalti waktu dapat diatur Admin.
- Submit otomatis ketika waktu habis atau batas pelanggaran tercapai.
- `FLAG_SECURE` melindungi layar ujian dari screenshot/casting pada perangkat yang mendukung.
- Opsi Kiosk/Screen Pinning mengunci aplikasi selama tes; pada perangkat Device Owner yang di-allowlist, Android dapat menjalankan Lock Task Mode penuh.
- Copy/paste, autofill massal, dan input massal diblokir pada Typing Test.
- Waktu buka, waktu jawaban pertama, durasi total, perubahan jawaban, dan kejadian background dicatat per pertanyaan.
- Laporan integritas memakai status `VALID`, `REVIEW`, atau `INVALID`; status adalah indikator pemeriksaan, bukan tuduhan otomatis.

### Biometrik

- Login cepat dengan fingerprint atau pengenalan wajah melalui dialog biometrik sistem Android.
- Aktivasi biometrik membutuhkan autentikasi biometrik yang berhasil.
- PIN lokal tetap tersedia sebagai jalur login alternatif.
- Auto-lock tidak memutus sesi asesmen yang masih aktif.

### Operational Fit Insight

- Template posisi Sales, Administrasi/Data Entry, Warehouse/Logistics, Customer Service, dan Supervisor Operasional.
- Bobot KPI dapat disesuaikan Admin.
- Hasil IQ, Typing, akurasi, dan dimensi DiSC dipetakan menjadi **Indikator Keselarasan Peran**.
- MBTI dan DiSC digunakan sebagai konteks komunikasi/perilaku, bukan auto-reject.
- Setiap hasil menampilkan skor, breakdown metrik, data yang belum tersedia, alasan, dan rekomendasi validasi.

### Komisi, profit-sharing, dan kalibrasi

- Skenario gaji tetap, variabel individu, bonus tim, quality gate, safety gate, dan profit-sharing.
- Total komponen harus 100% sebelum dapat disimpan.
- Kepribadian tidak digunakan untuk menentukan upah.
- KPI aktual, kualitas, dan keselamatan dapat dicatat per periode.
- Kalibrasi internal baru menghitung korelasi setelah tersedia minimal lima pasangan data.

### Backup v3

Backup JSON versi 3 mencakup peserta, hasil, paket, assignment, integritas, event proctoring, timing per pertanyaan, template posisi, KPI, operational fit, kompensasi, performa aktual, dan kalibrasi. Akun, hash PIN, konfigurasi biometrik, sesi login, dan audit log sengaja tidak diekspor.

## Keamanan dan role

- Role: Admin, Assessor, Viewer.
- PIN 6–12 digit di-hash dengan PBKDF2-HMAC-SHA256 dan salt acak.
- Lockout sementara setelah lima login gagal.
- Audit trail untuk login, perubahan data, asesmen, proctoring, impor, ekspor, backup, dan restore.
- Tidak meminta akses kontak, SMS, call log, kamera, mikrofon, atau lokasi.

## Struktur utama

```text
Sinergi-HRD-Native-Android-v2.1/
├── .github/workflows/
├── app/src/main/java/id/djawa/hrdtools/
│   ├── data/
│   ├── domain/
│   ├── security/
│   ├── settings/
│   ├── ui/
│   └── util/
├── app/src/main/res/
├── brand-assets/
├── TERMUX_UPDATE_v2.1.md
├── RELEASE_NOTES_v2.1.md
├── MIGRATION_NOTES_v2.1.md
└── README.md
```

Package `id.djawa.hrdtools` dan nama database `hrd_tools.db` sengaja dipertahankan agar APK v2.1 dapat memperbarui instalasi v2.0 tanpa membuat aplikasi atau database baru.

## Build lokal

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

## Build GitHub Actions

Workflow:

```text
.github/workflows/android-debug-apk.yml
```

Setelah push ke `main`, buka **Actions → Sinergi HRD Debug APK**. Artifact:

```text
Sinergi-HRD-Enterprise-v2.1-Debug-APK
```

## Update melalui Termux

Ikuti [TERMUX_UPDATE_v2.1.md](TERMUX_UPDATE_v2.1.md). Repository tujuan:

```text
https://github.com/djawadwipa/HRD-Tools-Enterprise-Android.git
```

## Batasan penting

- Aplikasi Android biasa dapat memblokir navigasi internal dan mencatat perpindahan background, tetapi tidak dapat menghilangkan Home/Recent Apps secara mutlak pada semua HP pribadi.
- Penguncian satu aplikasi secara penuh membutuhkan perangkat perusahaan yang dikelola melalui Device Owner/Lock Task Mode.
- MBTI, DiSC, dan skor penalaran di project ini adalah instrumen screening orisinal/nonklinis, bukan alat psikometri berlisensi.
- Operational Fit adalah dukungan keputusan yang transparan, bukan prediksi keberhasilan atau auto-reject.
