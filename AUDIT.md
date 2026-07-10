# Audit Ringkas v2.0 Enterprise

- Project Android native Kotlin/Jetpack Compose; tidak menggunakan WebView atau framework web.
- Logo HRD Tools tersedia di brand-assets, drawable, seluruh mipmap density, adaptive icon XML, splash, login, dashboard, About, dan PDF exporter.
- Room Database dinaikkan ke versi 2 menggunakan migrasi eksplisit 1→2 tanpa destructive migration.
- PIN tidak disimpan sebagai teks biasa; hashing menggunakan PBKDF2-HMAC-SHA256 dan salt acak.
- Akun memiliki role Admin, Assessor, dan Viewer serta lockout setelah lima kegagalan login.
- BiometricPrompt dan auto-lock tersedia sebagai opsi lokal.
- Paket asesmen, assignment, comparison, CSV massal, audit trail, backup, dan restore telah dihubungkan ke repository dan UI.
- Workflow GitHub Actions menjalankan test, lint, assembleDebug, dan upload artifact.
- Tidak ada API key, token GitHub, keystore, atau password bawaan di repository.

Build APK penuh harus divalidasi oleh GitHub Actions karena lingkungan pembuatan paket ini tidak memiliki Android SDK dan tidak dapat mengunduh Gradle distribution.
