# Build Validation — Sinergi HRD v3.1 RBAC Pilot

## Pemeriksaan yang dilakukan pada paket sumber

- Struktur ZIP dan Gradle Wrapper tersedia.
- `versionCode` dan `versionName` diperbarui.
- Referensi role lama diperiksa dan dibatasi pada migrasi/kompatibilitas.
- Signature pemanggilan login, repository, ViewModel, dan navigasi diselaraskan.
- Pemeriksaan sintaks Kotlin dilakukan secara statis.
- Workflow GitHub Actions diperbarui untuk unit test, lint, dan APK.
- Unit test parsing role ditambahkan.
- Instrumented test migration 4→5 ditambahkan.

## Status build lokal

Build Gradle penuh tidak dapat diselesaikan di lingkungan penyusunan karena Gradle Wrapper perlu mengunduh Gradle 8.9 dan koneksi ke `services.gradle.org` tidak tersedia. Karena Android SDK/dependency cache lengkap juga tidak tersedia, klaim APK berhasil dikompilasi secara lokal tidak dibuat.

## Validasi yang menjadi sumber kebenaran

Setelah source dipush ke GitHub, workflow berikut harus hijau:

```text
.github/workflows/android-debug-apk.yml
```

Tahap wajib:

1. Unit tests
2. Android lint
3. Build debug APK
4. Upload artifact

APK baru dianggap tervalidasi setelah ketiga tahap pertama sukses.

## Lokasi hasil

```text
Actions → workflow Sinergi HRD v3.1 RBAC Debug APK → Artifacts
```

Artifact:

```text
Sinergi-HRD-v3.1-RBAC-Debug-APK
```
