# Release Notes

## v1.0.0 — Initial Release

### Features
- Camera-powered study timer with verified productive-time tracking.
- On-device computer vision: human presence, phone detection, obstruction/low-light, multi-frame smoothing with hysteresis.
- Focus modes: Smart Focus, Strict, Exam, Computer Study, Reading & Writing, Custom.
- Distraction alarm system: full-screen warning, loud alarm, vibration, escalating reminders, emergency mute, per-distraction profiles.
- Subject & goal management: German, MRCP Part 1, USMLE Step 1 (preloaded), plus custom subjects.
- Analytics dashboard: Focus Score (0–100), charts, heatmap, timeline, calendar, session history, streaks.
- Local Study Coach with offline insights (no paid AI API).
- Break management: short/long breaks, scheduled breaks, auto-resume, overdue alarms.
- Foreground service with persistent notification for uninterrupted monitoring.
- Room database local storage; encrypted backups optional; CSV/JSON export; full data deletion.
- Home-screen widget and Quick Settings tile.
- Fully offline core functionality; no footage uploaded; no facial identification.

### Known limitations
- No phone-detection model bundled. Add `app/src/main/assets/models/phone_detector.tflite` for real phone detection; otherwise phone detection is a heuristic and is flagged as unreliable in the UI.
- Reading/writing/computer-study detection are heuristics; false positives possible. Use the matching focus mode and calibrate.
- Face direction is never used alone to determine studying status.
- Background camera use relies on a foreground service; Android may still restrict it on some devices/ROMs.

### Build
- `./gradlew assembleRelease` produces a signed release APK (keystore via env vars).
- GitHub Actions workflow builds and signs on push/release.

### Compatibility
- minSdk 29 (Android 10), targetSdk 34.
