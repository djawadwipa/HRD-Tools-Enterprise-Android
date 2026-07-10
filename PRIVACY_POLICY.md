# Kebijakan Privasi — Sinergi HRD Enterprise

**Developer:** Djawa Dwipa  
**Email:** fanyagung@gmail.com

Sinergi HRD Enterprise memproses profil peserta, jawaban, hasil asesmen, timing pertanyaan, event proctoring, KPI, dan analitik operasional secara lokal pada perangkat.

## Data yang disimpan

- Profil peserta dan kode peserta
- Jawaban dan hasil asesmen
- Waktu per pertanyaan
- Perpindahan aplikasi dan tindakan yang diblokir selama ujian
- Paket asesmen dan assignment
- Template posisi, bobot KPI, operational fit, skenario kompensasi, dan KPI aktual
- Akun lokal, role, hash PIN, dan audit trail

## Proctoring

Sistem mencatat kejadian teknis seperti aplikasi masuk background, durasi di luar aplikasi, tindakan paste yang diblokir, dan timeout. Data ini adalah indikator pemeriksaan dan tidak secara otomatis membuktikan kecurangan.

Aplikasi tidak menyalakan kamera atau mikrofon untuk proctoring. Aplikasi tidak membaca isi clipboard global. Pada layar ujian, sistem dapat mengaktifkan proteksi screenshot/casting.

## Biometrik

Fingerprint atau pengenalan wajah diproses oleh dialog biometrik sistem Android. Aplikasi tidak menerima atau menyimpan template biometrik. Aplikasi hanya menerima hasil berhasil/gagal dari sistem.

## Izin

Aplikasi tidak meminta akses kontak, SMS, call log, lokasi, kamera, atau mikrofon. File ekspor dipilih melalui mekanisme dokumen Android dan dibagikan melalui FileProvider.

## Backup

Backup JSON tidak menyertakan akun pengguna, hash PIN, konfigurasi biometrik, sesi login, atau audit log. Pengguna bertanggung jawab menjaga file backup karena dapat memuat data peserta dan asesmen.

## Hak pengguna

Admin dapat mengekspor, menghapus, membackup, atau merestore data lokal. Penghapusan aplikasi dapat menghapus data lokal yang belum dibackup.
