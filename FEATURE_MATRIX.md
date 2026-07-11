# Feature Matrix — Sinergi HRD v3.1 RBAC Pilot

| Area | Status | Catatan |
|---|---|---|
| Kandidat / HRD Talent | Implemented | Profil, paket sendiri, pengerjaan tes, ringkasan hasil sendiri |
| Perusahaan / HRD | Implemented | Kandidat, kode akses, paket, laporan, perbandingan, insight operasional |
| Administrator | Implemented | Akun staf, audit, kebijakan, backup/restore, konfigurasi lanjutan |
| Login dua jalur | Implemented | Kandidat via kode+PIN; HRD/Admin via username+PIN |
| Pemilihan role manual | Blocked | Role dibaca otomatis dari akun |
| Candidate account binding | Implemented | Satu akun kandidat terhubung ke satu `participantId` |
| Local company scope | Implemented | `companyId` pada user, kandidat, dan paket |
| Role navigation | Implemented | Bottom navigation dan route graph berbeda per role |
| ViewModel data scope | Implemented | Participant/result/package/assignment/audit/proctoring difilter |
| Repository authorization | Implemented | Pemeriksaan actor dan scope pada operasi penting |
| Candidate result restriction | Implemented | Hasil terbatas; ekspor, print, share, dan delete disembunyikan |
| Candidate access management | Implemented | Buat/reset PIN, aktif/nonaktif oleh HRD/Admin |
| Session ownership | Implemented | Resume sesi hanya untuk akun yang memulai |
| Legacy role migration | Implemented | Assessor/Viewer → Company HRD, bukan kandidat |
| Room migration 4→5 | Implemented | Kolom RBAC dan indeks baru, non-destructive |
| 16 Tipe Preferensi Kerja | Implemented | 64 Likert, bipolar, reverse, quality flag |
| 4 Gaya Perilaku Kerja | Implemented | 64 Likert, H/R/S/K, POMP, tie handling |
| Penalaran Nonklinis | Implemented | 40 MCQ, timer 45 menit |
| Kecepatan & Akurasi | Implemented | Latihan, subtes, blok fokus, timer khusus |
| JSON package/checksum | Implemented | Manifest SHA-256 dan verifikasi runtime |
| Autosave & resume | Implemented | Session/response persistence |
| Proctoring & integrity | Implemented | Background, violation, penalty, status |
| PIN & biometric | Implemented | Biometrik hanya portal staf |
| Audit trail | Implemented | Hanya Administrator |
| PDF/CSV/JSON/print/share | Implemented | HRD/Admin; kandidat dibatasi |
| Backup/restore | Updated | Schema v5, khusus Administrator |
| GitHub Actions | Updated | Unit test, lint, debug/release APK, reports |
| Migration 4→5 test | Added | Verifikasi role legacy, kolom, dan indeks |
| Backend multi-device | Not included | Memerlukan autentikasi/database terpusat |
| Server-side tenant isolation | Not included | `companyId` saat ini merupakan scope lokal pilot |
| Validasi psikometrik formal | Not included | Memerlukan pilot dan data empiris |
