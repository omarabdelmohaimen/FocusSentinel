# Detection Limitations

FocusSentinel is transparent about what its computer vision can and cannot reliably do. No simulated detection or fake AI predictions are used.

## Detection methods used

| Feature | Method | Reliability | Notes |
|---|---|---|---|
| Human presence | Luminance + frame-difference motion heuristic | Moderate | May miss a still person; may trigger on moving objects. |
| Phone detection | TFLite object detector (model not bundled) | N/A without model | Without `models/phone_detector.tflite`, phone detection is disabled and flagged in the UI. |
| Hand-to-phone interaction | Motion + luminance heuristic | Low–Moderate | Not a substitute for an object detector. Flagged as "(heuristic)" in details. |
| Face / head orientation | Not measured (no face-landmark model bundled) | N/A | Face direction alone is never used to decide studying status. |
| Reading / writing | Heuristic (low motion + adequate light + looking down) | Low–Moderate | Can misclassify. Use Reading & Writing mode to raise tolerance. |
| Computer study | Heuristic | Low–Moderate | Use Computer Study mode to avoid false positives from keyboard/monitor. |
| Away from desk | No human present for grace period | Moderate | Depends on human-presence heuristic. |
| Sleeping / inactivity | Low motion + low light for prolonged period | Moderate | |
| Camera obstruction | Very low luminance (lens covered / dark) | High | Darkness is a strong signal for obstruction. |
| Camera lost | CameraX error callback | High | Timer pauses and state shows camera_unavailable. |

## Key limitations

1. **No bundled phone-detection model.** This repository does not ship a `.tflite` model. Real phone detection requires you to add `app/src/main/assets/models/phone_detector.tflite`. Without it, the app explicitly reports that phone detection is disabled.

2. **Heuristic-based posture/activity classification.** Reading, writing, and computer-study detection are heuristics, not verified ML classifications. False positives and false negatives are possible, especially in low light or with unusual desk arrangements.

3. **Face direction is never the sole criterion.** Per the product requirements, studying status is not decided by face direction alone. It is a combination of human presence, motion, luminance, phone interaction, and mode-specific rules.

4. **Low-light performance degrades.** Luminance-based presence and obstruction detection are less reliable in very low light. The app reports luminance so you can judge conditions.

5. **Background camera restrictions.** Android 10+ restricts background camera use. FocusSentinel uses a foreground service (type camera) while a session is active. If the OS suspends the camera, the app reports `camera_unavailable` and never claims monitoring is active.

6. **No facial identification.** No faces are stored or recognized. Only aggregate detection events and statistics are kept locally.

7. **Not medical/clinical.** The "MRCP Part 1" and "USMLE Step 1" subjects are example categories only; FocusSentinel is a study timer, not a medical device.

## Recommended use

- Calibrate before the first session and after desk/lighting changes.
- Choose the focus mode that matches your activity (Computer Study, Reading & Writing, etc.).
- Review the confidence percentage and detection details on the Focus screen.
- Manually correct misclassified events in History (transparent manual corrections).
