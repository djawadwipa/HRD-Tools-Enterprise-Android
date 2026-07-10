# HRD Tools Enterprise v2.0

Developer: **Djawa Dwipa**  
Email: **fanyagung@gmail.com**

## Fitur enterprise yang diterapkan

- Setup administrator pertama tanpa password bawaan.
- Akun lokal dengan role Admin, Assessor, dan Viewer.
- PIN 6–12 digit dengan PBKDF2-HMAC-SHA256, salt acak, dan constant-time verification.
- Lockout 30 detik setelah lima login gagal.
- Login biometrik opsional menggunakan Android BiometricPrompt.
- Auto-lock 1–30 menit setelah aplikasi berada di background.
- Manajemen pengguna dan aktivasi/nonaktivasi akun.
- Paket asesmen kustom: modul, waktu, nilai minimum, instruksi, dan status aktif.
- Assignment paket kepada peserta dan package runner.
- Perbandingan hingga lima peserta tanpa ranking kepribadian.
- Impor peserta CSV massal dan ekspor seluruh peserta.
- Audit trail untuk login, perubahan peserta, hasil, paket, impor, ekspor, backup, restore, dan purge.
- Branding organisasi: nama perusahaan dan assessor.
- Backup JSON schema v2 dengan restore kompatibel schema v1.
- Migrasi Room Database 1 ke 2 tanpa destructive migration.
- Logo HRD Tools tertanam pada launcher icon, adaptive icon, splash screen, login, setup admin, dashboard, About, dan laporan PDF.

## Hak akses

| Fitur | Admin | Assessor | Viewer |
|---|---:|---:|---:|
| Membaca laporan | Ya | Ya | Ya |
| Menambah/mengubah peserta | Ya | Ya | Tidak |
| Menjalankan asesmen | Ya | Ya | Tidak |
| Mengelola paket | Ya | Ya | Tidak |
| Menghapus paket | Ya | Tidak | Tidak |
| Membuat pengguna | Ya | Tidak | Tidak |
| Restore / purge data | Ya | Tidak | Tidak |
| Melihat audit trail | Ya | Tidak | Tidak |

## Template CSV peserta

```csv
code,name,position,department,batch,email,notes
P-001,Nama Peserta,Staff Administrasi,Operations,Batch 1,nama@example.com,Catatan
```

## Cakupan backup keamanan

Backup schema v2 mencakup peserta, hasil, paket asesmen, dan assignment. Akun lokal, hash PIN, konfigurasi biometrik, serta audit log sengaja tidak diekspor untuk mengurangi risiko pemindahan kredensial dan jejak keamanan.
