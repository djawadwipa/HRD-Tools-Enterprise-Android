# Pemetaan XLSX → JSON → Kotlin

## Pipeline

```text
DOCX + XLSX terkontrol
        ↓ audit build-time
JSON package tervalidasi
        ↓ bootstrap
Room Database
        ↓ runtime
Kotlin AssessmentEngine
        ↓
AssessmentResult + laporan + audit trail
```

## Strategi skoring

| Strategy | Modul | Implementasi |
|---|---|---|
| `BIPOLAR_PREFERENCE` | M1 | mean per kutub, reverse scoring, bipolar index, KS/AT |
| `MULTI_STYLE_POMP` | M2 | sum per gaya, reverse scoring, POMP, tie/dominance |
| `KEYED_CORRECTNESS` | M3 | key match, skor total/dimensi, completion/category |
| `TIMED_SPEED_ACCURACY` | M4 | throughput, accuracy, omission, not reached, consistency, pilot index |

## Formula utama

### M1

```text
bipolarIndex = clamp(50 + 12.5 × (meanPole1 - meanPole2), 0, 100)
contextIndex = clamp(25 × (meanScored - 1), 0, 100)
reverseValue = 6 - originalValue
```

### M2

```text
reverseValue = 6 - originalValue
rawStyle = Σ scoredItem
POMP = ((rawStyle - 16) / 64) × 100
```

### M3

```text
itemScore = selectedOption == correctOption ? 1 : 0
total = Σ itemScore
dimension = Σ itemScore for dimension
completionRate = answered / 40
```

### M4

```text
completionSpeed = presented / effectiveMinutes
correctSpeed = correct / effectiveMinutes
accuracy = correct / (correct + wrong) × 100
errorRatio = wrong / (correct + wrong) × 100
omissionRate = omitted / presented × 100
notReachedRate = notReached / total × 100

consistency =
  0.50 × clamp(100 - 200 × CV throughput)
+ 0.30 × clamp(100 - 2 × accuracy range)
+ 0.20 × clamp(100 - 2 × max(0, decline percent))

pilotIndex = 0.35 × normalizedSpeed + 0.45 × accuracy + 0.20 × consistency
```

## Package validation

Aplikasi/build menolak atau menandai paket bermasalah apabila ditemukan:

- question ID duplikat;
- option code duplikat;
- jumlah butir tidak sama dengan manifest;
- kunci jawaban tidak ada pada pilihan;
- strategi tidak dikenali;
- checksum file tidak cocok;
- dimensi atau subtes tidak konsisten.

## Lokasi implementasi

- Model: `domain/AssessmentModels.kt`
- Loader: `domain/AssessmentAssetLoader.kt`
- Engine: `domain/Scoring.kt`
- Bootstrap Room: `data/CustomAssessmentBootstrapper.kt`
- Generic runner: `ui/QuestionnaireScreen.kt`
- Timed runner: `ui/SpeedAccuracyScreen.kt`
- JSON assets: `app/src/main/assets/assessments/`
- Golden tests: `app/src/test/java/id/djawa/hrdtools/domain/ScoringTest.kt`
