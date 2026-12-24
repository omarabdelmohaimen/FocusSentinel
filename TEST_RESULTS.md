# Test Results & Performance Report

## Environment note

This repository was assembled in an environment without the Android SDK/Java toolchain, so the test suite could not be executed here. To run tests:

```
./gradlew test          # unit tests (pure Kotlin/JVM)
./gradlew connectedAndroidTest  # instrumentation tests (requires a device/emulator)
```

## Unit tests defined

**`SessionTimerTest.kt`** — Timer state machine
| Test | Assertion |
|---|---|
| startSessionTransitionsToStudying | READY → STUDYING on start |
| countsOnlyVerifiedStudyTimeWhileStudying | 60s studying = 60s verified, 60s wall clock |
| distractionPausesStudyTime | Study pauses on distraction; distraction time tracked separately |
| resumeContinuesStudyTime | Verified time accumulates across study → distraction → study cycles |
| endSessionSetsCompleted | State becomes SESSION_COMPLETED |
| snapshotAndRestorePreserveTime | Crash recovery: snapshot/restore preserves mode, time, state |
| phonePickupsIncrementOnDistraction | Pickup counter increments on each distraction |
| awayAndBreakTrackSeparately | Away and break buckets are independent |

**`FocusScoreTest.kt`** — Focus Score (0–100)
| Test | Assertion |
|---|---|
| perfectSessionScores100 | 100% verified → 100 |
| zeroWallClockScores100 | No time → 100 (neutral) |
| halfEfficiencyScores50 | 50% verified → 50 |
| distractionReducesScore | Distraction lowers score vs clean session |
| scoreClampedToRange | Score clamped to 0–100 |
| focusModeDoesNotAffectScore | Score is mode-agnostic |

## Instrumentation tests (to add on a device)

- Camera permission grant/deny flow
- Front ↔ rear camera switch
- Foreground service stays alive while session active
- Camera error → `camera_unavailable` state (never claims monitoring when suspended)
- Session survives process death (snapshot restore)
- Timer accuracy over 10+ minutes (wall clock vs verified time)
- False-positive: phone on desk (not touched) should not trigger alarm
- False-positive: normal page turning in Reading & Writing mode should not pause
- Low-light obstruction detection (cover lens → camera_unavailable)

## Performance targets (to validate on target hardware)

| Metric | Target |
|---|---|
| CV frame processing | ≤ 33 ms per frame at 30 fps (adaptive sampling lowers this) |
| CPU usage during session | < 15% average on a mid-tier device |
| Battery drain | < 8% per hour with screen dimmed, balanced mode |
| Memory (RSS) | < 150 MB including CameraX + TFLite |
| Timer drift | < 1 second per hour |
| Cold start | < 1.5 s |

## Battery modes

- **Balanced:** Process every 3rd frame; full detection set.
- **Battery Saving:** Process every 6th frame; reduced model input resolution; dim screen.
- **High Accuracy:** Process every frame; full-resolution model input.

## Thermal handling

If device temperature exceeds a safe threshold, the engine automatically drops to Battery Saving mode and reduces frame rate, with a notification to the user.
