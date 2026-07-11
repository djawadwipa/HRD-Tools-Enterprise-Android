# Build Validation — Sinergi HRD Enterprise v2.1

## Lulus pada lingkungan lokal

- XML Android: valid.
- YAML GitHub Actions: valid.
- Aset PNG: valid.
- Migrasi Room 2 → 3: 27 perintah SQL berhasil dijalankan pada SQLite uji.
- Smoke test JVM: MBTI, DiSC, IQ, Typing, IntegrityPolicy, dan PBKDF2 PIN lulus.
- Pemeriksaan parser Kotlin: tidak ditemukan kesalahan sintaks seperti `unexpected tokens`, `unclosed`, atau `redeclaration`.
- Tidak ditemukan stack web terlarang pada source aplikasi.

## Build APK penuh

`./gradlew --version` telah dicoba, tetapi lingkungan audit tidak dapat mengunduh Gradle 8.9 karena `services.gradle.org` tidak dapat diakses. Karena itu, saya tidak menyatakan bahwa APK telah dibuild secara lokal.

Workflow `.github/workflows/android-debug-apk.yml` akan menjalankan:

1. `testDebugUnitTest`
2. `lintDebug`
3. `assembleDebug`
4. upload `app-debug.apk`

Nama artifact: `Sinergi-HRD-Enterprise-v2.1-Debug-APK`.
