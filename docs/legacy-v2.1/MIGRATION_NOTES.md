# Migration Notes — Database 1 → 2

Migrasi mempertahankan tabel `participants` dan `assessment_results`, lalu menambahkan:

- `local_users`
- `assessment_packages`
- `package_assignments`
- `audit_logs`

Project tidak menggunakan `fallbackToDestructiveMigration()`. Pengguna versi 1.0 akan diminta membuat administrator lokal setelah pembaruan, sementara data peserta dan hasil lama tetap dipertahankan.

Akun, hash PIN, session, dan audit log tidak masuk cloud backup Android. Device-to-device transfer tetap dapat memindahkan database serta DataStore melalui mekanisme Android yang dilindungi sistem.
