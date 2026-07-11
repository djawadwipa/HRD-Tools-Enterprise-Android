# Migration Report — Room 3 → 4

## Tujuan

Mempertahankan instalasi, peserta, paket, hasil lama, audit, dan konfigurasi enterprise ketika v2.1 diperbarui menjadi v3.0.

## Perubahan `assessment_results`

Kolom baru:

- `instrumentVersion`
- `scoringVersion`
- `schemaVersion`
- `definitionChecksum`
- `sessionId`
- `isLegacy`

Hasil lama bertipe `MBTI`, `DISC`, `IQ`, atau `TYPING` ditandai `isLegacy = 1`.

## Pemetaan paket lama

```text
MBTI   → WP16
DISC   → WBS4
IQ     → REASONING
TYPING → SPEED_ACCURACY
```

## Tabel baru

1. `custom_assessment_definitions`
2. `custom_assessment_versions`
3. `custom_assessment_sections`
4. `custom_assessment_dimensions`
5. `custom_assessment_questions`
6. `custom_assessment_options`
7. `custom_scoring_rules`
8. `custom_result_profiles`
9. `custom_assessment_sessions`
10. `custom_assessment_responses`
11. `custom_assessment_results`

## Hasil validasi SQLite

```text
MIGRATION_3_4_SQLITE_OK 11 tables
```

Migrasi diuji pada database v3 minimal berisi hasil MBTI dan paket empat modul lama. Hasil lama tetap tersedia, flag legacy terisi, paket dipetakan ke nama modul baru, serta 11 tabel custom dibuat.

## Pengujian tersedia

`app/src/androidTest/java/id/djawa/hrdtools/data/Migration3To4Test.kt`

## Larangan

Project tidak menggunakan `fallbackToDestructiveMigration()`.
