# Feature Matrix — Sinergi HRD v3.0

| Area | Status | Catatan |
|---|---|---|
| 16 Tipe Preferensi Kerja | Implemented | 64 Likert, bipolar, KS/AT, reverse, quality flag |
| 4 Gaya Perilaku Kerja | Implemented | 64 Likert, H/R/S/K, POMP, tie handling |
| Penalaran Nonklinis | Implemented | 40 MCQ, 45 menit, completion/category |
| Kecepatan & Akurasi | Implemented | 10 latihan +159 aktif, timer A/B/C dan 4 blok D × 2 menit |
| JSON package/checksum | Implemented | 33 JSON assets + manifest SHA-256 + verifikasi runtime |
| Room bootstrap | Implemented | Definisi, versi, item, opsi, rule, profile |
| Session/response/result custom | Implemented | Tersimpan terpisah dan tetap terhubung dengan laporan lama |
| Legacy v2.1 | Implemented | Read/export only untuk hasil lama |
| Timer persisten | Implemented | M3/M4 countdown; M1/M2 duration tracking |
| Time tracker per item | Implemented | Open, answered, duration, changes, background count |
| Proctoring | Implemented | Background, violation, penalty, integrity status |
| Back lock | Implemented | Selama sesi aktif |
| Screenshot protection | Implemented | Mengikuti Security Center |
| PIN & biometric | Retained | Fingerprint/face modality yang didukung Android |
| Role access | Retained | Admin, Assessor, Viewer |
| Package assessment | Updated | Menggunakan empat module ID baru |
| PDF/CSV/print/share | Updated | Label dan metadata instrumen baru |
| Backup/restore | Updated | Custom definitions/version/session/response/result + legacy |
| Operational Fit/KPI | Updated | WP16, WBS4, reasoning, speed/accuracy |
| Golden tests | Implemented | Empat workbook sumber |
| Migration test | Implemented | Room/SQLite 3→4 |
| Runtime import DOCX/XLSX | Not included | Sengaja ditunda; instrumen ditanam tetap di APK |
| Validasi psikometrik formal | Not included | Memerlukan pilot dan data empiris |
| APK final lokal | Not produced here | Dihasilkan oleh GitHub Actions/Android Studio |
