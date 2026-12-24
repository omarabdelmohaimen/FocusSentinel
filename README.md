# FocusSentinel — AI Study Supervisor

A production-quality, camera-powered study timer and distraction detection system for Android.

## What it does

FocusSentinel uses on-device computer vision (CameraX + TensorFlow Lite) to supervise study sessions. It counts **verified productive study time** rather than raw elapsed time, automatically pausing when you pick up your phone, leave your desk, or when the camera is obstructed.

## Core features

- **Smart Study Timer** — Ready / Studying / Distraction / Away / Break / Camera-unavailable / Completed states. Wall-clock time tracked separately from verified study time.
- **On-device CV** — Human presence, phone detection, hand-to-phone interaction (heuristic + optional TFLite model), desk occupancy, luminance/obstruction detection, multi-frame smoothing with hysteresis.
- **Focus Modes** — Smart Focus, Strict, Exam, Computer Study, Reading & Writing, Custom.
- **Distraction Alarms** — Full-screen warning, loud alarm, vibration, escalating reminders, emergency mute, per-distraction profiles.
- **Subjects & Goals** — German, MRCP Part 1, USMLE Step 1 (preloaded), plus custom subjects with daily/weekly/monthly targets.
- **Analytics** — Focus Score (0–100), charts, heatmap, timeline, calendar, session history, streaks.
- **Study Coach** — Local, offline insights (most productive hours, distraction time, longest session, break suggestions). No paid AI API.
- **Breaks** — Short/long, scheduled, auto-resume, overdue alarms.
- **Privacy** — Fully offline. No footage uploaded. No videos saved by default. Room database locally. Export CSV/JSON. Encrypted backups optional. Full data deletion.
- **Notifications & Widgets** — Persistent session notification, daily reminders, home-screen widget, Quick Settings tile.
- **Foreground service** — Compliant camera foreground service so monitoring isn't killed mid-session.

## Requirements

- Android 10 (API 29) or later
- CAMERA runtime permission (granted at session start)
- POST_NOTIFICATIONS permission
- A rear or front camera

## Installation

### From the signed APK (release)

1. Download `app-release.apk` from the GitHub Actions "Build Release APK" workflow artifact (or the Releases page).
2. On your device, enable "Install unknown apps" for your browser/file manager.
3. Open the APK and install.
4. Launch FocusSentinel and grant CAMERA and Notifications when prompted.

### From source (Android Studio)

1. Open the `FocusSentinel` folder in Android Studio (Giraffe | 2023.2.1 or later recommended).
2. Sync the project with Gradle.
3. Run `./gradlew assembleRelease` (or use the Run configuration).
4. A signed release APK is produced at `app/build/outputs/apk/release/app-release.apk`.

Signing: the `release` buildType reads `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` from environment variables and expects `release-keystore.jks` in the project root. GitHub Actions generates a self-signed keystore automatically if none is provided.

## Calibration (first run)

Before your first session, run the calibration wizard (Settings → Calibration):

1. Sit at your desk in your normal study posture, under your usual lighting.
2. Place your phone where it normally rests (screen down or face up, as you prefer).
3. Start calibration. The app records:
   - Baseline desk luminance (for obstruction detection)
   - Baseline sitting position (for away-from-desk detection)
   - Your typical study posture (upright / looking down at notes / at a computer)
4. Confirm. These baselines are stored locally and used to reduce false positives.

Recalibrate whenever you change desks, lighting, or posture significantly.

## Computer Study Mode

Use this mode when studying on a computer. It avoids classifying keyboard use, mouse movement, or looking at a monitor as distractions. Phone pickup and leaving the desk are still detected.

## Reading & Writing Mode

Use this mode when reading books/notes or writing. Looking down at the page and turning pages are treated as productive.

## Permissions

| Permission | Why |
|---|---|
| CAMERA | Real-time monitoring & detection |
| FOREGROUND_SERVICE / FOREGROUND_SERVICE_CAMERA | Keep monitoring alive while the session runs |
| WAKE_LOCK | Keep device awake during sessions (optional) |
| VIBRATE | Alarm vibration |
| POST_NOTIFICATIONS | Session, alarm, reminder, and goal notifications |
| SCHEDULE_EXACT_ALARM | Break & reminder alarms |
| PACKAGE_USAGE_STATS | Optional: block distracting apps (you must grant manually in Settings → Special app access) |

## Detection limitations

See `DETECTION_LIMITATIONS.md`.

## Build & CI

A GitHub Actions workflow (`.github/workflows/release.yml`) builds and signs the release APK on every push and release.

## License

See LICENSE.
