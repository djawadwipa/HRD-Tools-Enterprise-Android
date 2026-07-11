# Golden Test Report — v3.0

## Cakupan

- 6 test case M1 dari sheet `UNIT_TEST`.
- 7 test case M2 dari sheet `UNIT_TEST`.
- 8 test case M3 dari sheet `TEST_CASES`.
- 4 test case M4 dari sheet `TEST_CASE_APK`.
- Total: **25 golden cases**.

## Pemeriksaan

- quality status;
- profile code;
- dominance/tie status;
- skor H/R/S/K;
- completion status;
- kategori M3;
- total dan skor lima dimensi;
- akurasi M4;
- kecepatan benar;
- konsistensi;
- expected profile;
- invalid-session handling.

## Hasil eksekusi JVM mandiri

```text
GOLDEN_TESTS_OK
```

`AssessmentModels.kt`, `Scoring.kt`, dan generated golden harness berhasil dikompilasi dengan Kotlin/JVM. Seluruh test case sumber menghasilkan output sesuai expected value dalam toleransi workbook.

## Catatan

Pengujian Android melalui Gradle tetap dijalankan oleh GitHub Actions. Hasil JVM ini memvalidasi mesin perhitungan murni dan tidak menggantikan UI/instrumentation testing pada perangkat Android.
