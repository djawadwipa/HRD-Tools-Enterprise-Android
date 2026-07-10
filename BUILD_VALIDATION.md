# Build Validation — HRD Tools Enterprise v2.0

## Pemeriksaan yang berhasil dijalankan

- Pemeriksaan sintaks seluruh file Kotlin dengan compiler parser: tidak ditemukan error `expecting`, unexpected token, atau redeclaration.
- Kompilasi JVM untuk `SecurityHasher`, `CsvParticipants`, question bank, dan scoring engine berhasil.
- Uji runtime PBKDF2 dan parser CSV quoted field berhasil.
- Seluruh XML resource dan AndroidManifest divalidasi sebagai XML yang well-formed.
- Seluruh logo PNG terdeteksi valid: horizontal 1800×480 dan square 1024×1024.
- Pemeriksaan ZIP dilakukan dengan `unzip -t`.

## Batasan lingkungan

Build Gradle/Android penuh tidak dapat dijalankan di lingkungan ini karena Android SDK tidak tersedia dan akses unduhan Gradle diblokir. Workflow `.github/workflows/android-debug-apk.yml` disiapkan sebagai validasi final pada GitHub Actions.
