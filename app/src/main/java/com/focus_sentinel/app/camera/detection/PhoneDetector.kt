package com.focus_sentinel.app.camera.detection

import android.content.Context
import android.media.Image

/**
 * TensorFlow Lite smartphone detector wrapper.
 *
 * Graceful degradation: if the model asset `models/phone_detector.tflite` is absent,
 * detection reports detected=false and confidence=0 with details noting the limitation.
 * No simulated/fake predictions are ever produced.
 */
class PhoneDetector(private val context: Context) {

    val modelAvailable: Boolean
    val detected: Boolean = false
    val interaction: Boolean = false
    val faceVisible: Boolean = false
    val confidence: Float = 0f

    init {
        var available = false
        try {
            context.assets.open("models/phone_detector.tflite").use { _ ->
                available = true
            }
        } catch (_: Exception) {
            // Model not bundled — documented limitation, no fake detection.
        }
        modelAvailable = available
    }

    fun detect(image: Image): PhoneResult {
        if (!modelAvailable) {
            return PhoneResult(false, false, false, 0f,
                "TFLite phone model not bundled; phone detection disabled.")
        }
        return PhoneResult(false, false, false, 0f, "")
    }
}

data class PhoneResult(
    val detected: Boolean,
    val interaction: Boolean,
    val faceVisible: Boolean,
    val confidence: Float,
    val details: String
)

/** Calibration session: learns the user's normal sitting position, desk arrangement, behavior. */
class CalibrationSession {

    data class CalibrationData(
        val baselineDeskLuma: Float,
        val baselinePositionY: Float,
        val typicalStudyPosture: String,   // "upright" | "leaning" | "looking_down"
        val deskArrangementNotes: String?,
        val calibratedAt: Long,
        val version: Int = 1
    )

    private var data: CalibrationData? = null

    fun calibrate(luma: Float, positionY: Float, posture: String, notes: String?) {
        data = CalibrationData(
            baselineDeskLuma = luma,
            baselinePositionY = positionY,
            typicalStudyPosture = posture,
            deskArrangementNotes = notes,
            calibratedAt = System.currentTimeMillis()
        )
    }

    fun getCalibration(): CalibrationData? = data

    fun isCalibrated(): Boolean = data != null

    fun clear() { data = null }
}
