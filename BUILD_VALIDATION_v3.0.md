# Build Validation — v3.0

## Berhasil divalidasi

- JSON assets: valid.
- Question IDs/options: tidak duplikat.
- Correct option: tersedia pada option set.
- Manifest question count: cocok.
- Manifest SHA-256: cocok untuk seluruh modul; runtime loader menolak checksum, file name, key, dimension, atau item-count yang tidak valid.
- XML Android: valid.
- YAML workflows: valid.
- Kotlin scoring engine: berhasil dikompilasi JVM.
- Golden tests: `GOLDEN_TESTS_OK`.
- SQLite migration: `MIGRATION_3_4_SQLITE_OK 11 tables`.
- Tidak ada source WebView/PWA/React/Vite/Capacitor/Cordova.

## Build Gradle di lingkungan ini

Build penuh tidak selesai karena Gradle Wrapper perlu mengunduh distribusi dari `services.gradle.org`, sementara DNS/jaringan lingkungan eksekusi tidak tersedia. Pesan utama:

```text
UnknownHostException: services.gradle.org
```

Kondisi ini bukan bukti build Android berhasil atau gagal secara kode. GitHub Actions sudah dikonfigurasi untuk menjalankan:

```text
testDebugUnitTest
lintDebug
assembleDebug
```

APK harus diambil setelah workflow GitHub berstatus hijau.
