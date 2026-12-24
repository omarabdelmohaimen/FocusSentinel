# Computer Vision Models

Place on-device TensorFlow Lite model files here:

- `models/phone_detector.tflite` — Smartphone object-detection model (required for real phone detection; otherwise phone detection is a heuristic and is flagged as unreliable).
- Optional: `models/face_landmark.tflite` — Face/eye landmark model (not bundled; eye-open detection is not performed without it).

## How to add a model

1. Obtain a TFLite model (e.g., from TensorFlow Hub or train your own). Do NOT download models from untrusted sources.
2. Copy the `.tflite` file into `app/src/main/assets/models/`.
3. Rebuild the app. `PhoneDetector` will load the model automatically.
4. If no model is present, the app degrades gracefully: phone detection reports `detected=false` and the UI notes the limitation.

## License of bundled models

No model files are bundled in this repository. You are responsible for the license and provenance of any `.tflite` model you add.
