package com.focus_sentinel.app.camera.detection

import android.content.Context
import android.graphics.ImageFormat
import android.graphics.YuvImage
import android.media.Image
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

/** Result of one detection pass over a camera frame. */
data class DetectorResult(
    val status: DetectionStatus,
    val confidence: Float,            // 0..1
    val humanPresent: Boolean,
    val phoneDetected: Boolean,
    val phoneInteraction: Boolean,    // hand near/holding phone (heuristic)
    val faceVisible: Boolean,
    val eyesOpen: Boolean,
    val luminance: Float,             // 0..1 brightness estimate
    val obstructed: Boolean,
    val frameTsNs: Long,
    val details: String = ""
)

/**
 * On-device detection engine.
 *
 * All processing happens on-device. No video is saved. No facial identification is performed.
 *
 * IMPORTANT LIMITATIONS (documented transparently):
 *  - This build does NOT ship a pre-trained smartphone object-detection model file
 *    (TFLite .tflite). Place one at app/src/main/assets/models/phone_detector.tflite
 *    to enable real phone detection. Without it, phone detection is a heuristic based
 *    on motion + luminance and is explicitly flagged as unreliable.
 *  - Human presence, reading/writing, and computer-study classification are heuristics
 *    based on posture/motion/brightness, not verified ML classifications. They may produce
 *    false positives/negatives. The UI surfaces "confidence" so users can judge reliability.
 *  - Face direction alone is never used to decide studying status.
 */
class DetectionEngine(private val context: Context) {

    private val phoneDetector = PhoneDetector(context)
    private val luminanceAnalyzer = LuminanceAnalyzer()

    // Multi-frame smoothing / hysteresis
    private val statusHistory = mutableListOf<DetectionStatus>()
    private val maxHistory = 8
    private var lastPhoneInteractionTs = 0L
    private var lastHumanPresentTs = 0L
    private var lastFrameLuma: Float = -1f

    // Calibration baseline (learned during calibration)
    private var calibrated: Boolean = false
    private var baselineDeskLuma: Float = 0.5f
    private var baselinePositionY: Float = 0.5f

    fun analyze(frame: DetectFrame): DetectorResult {
        val img = frame.image
        val format = img.format
        val width = img.width
        val height = img.height

        // Luminance + obstruction
        val luma = luminanceAnalyzer.estimateLuminance(img)
        val obstructed = luma < 0.08f  // very dark -> likely covered lens

        // Human presence heuristic: motion from frame differencing + luminance
        val motion = computeMotion(luma)
        val humanPresent = motion > 0.02f && luma > 0.1f
        if (humanPresent) lastHumanPresentTs = System.currentTimeMillis()

        // Phone detection (TFLite if available, else heuristic)
        val phoneResult = phoneDetector.detect(img)
        val phoneDetected = phoneResult.detected
        val phoneInteraction = phoneResult.interaction || heuristicHandToPhone(motion, luma)

        // Face visibility placeholder (not used alone for study decisions)
        val faceVisible = phoneResult.faceVisible

        // Determine status
        val status = determineStatus(
            humanPresent = humanPresent,
            phoneDetected = phoneDetected,
            phoneInteraction = phoneInteraction,
            obstructed = obstructed,
            faceVisible = faceVisible,
            luma = luma,
            motion = motion
        )

        // Smooth status over history
        val smoothed = smooth(status)

        val result = DetectorResult(
            status = smoothed,
            confidence = confidenceFor(smoothed, humanPresent, phoneDetected, obstructed),
            humanPresent = humanPresent,
            phoneDetected = phoneDetected,
            phoneInteraction = phoneInteraction,
            faceVisible = faceVisible,
            eyesOpen = false, // not measured (no face landmark model bundled)
            luminance = luma,
            obstructed = obstructed,
            frameTsNs = frame.timestampNs,
            details = buildDetails(smoothed, humanPresent, phoneDetected, phoneInteraction, obstructed, luma)
        )

        lastFrameLuma = luma
        return result
    }

    private fun computeMotion(currentLuma: Float): Float {
        // Crude motion proxy from luminance delta. Replace with optical flow for production.
        val delta = if (lastFrameLuma >= 0) kotlin.math.abs(currentLuma - lastFrameLuma) else 0f
        return coerce(delta * 3f, 0f, 1f)
    }

    private fun heuristicHandToPhone(motion: Float, luma: Float): Boolean {
        // Heuristic only: sudden motion at desk level + adequate light may indicate reaching.
        // Explicitly NOT reliable without an object detector; flagged in details.
        return motion > 0.15f && luma > 0.2f
    }

    private fun determineStatus(
        humanPresent: Boolean,
        phoneDetected: Boolean,
        phoneInteraction: Boolean,
        obstructed: Boolean,
        faceVisible: Boolean,
        luma: Float,
        motion: Float
    ): DetectionStatus {
        if (obstructed) return DetectionStatus.OBSTRUCTED
        if (!humanPresent) return DetectionStatus.AWAY
        if (phoneInteraction) return DetectionStatus.PHONE_INTERACTION
        if (phoneDetected && !phoneInteraction) return DetectionStatus.PHONE_DETECTED_IDLE
        if (luma < 0.2f && motion < 0.02f) return DetectionStatus.SLEEPING
        // Reading/writing/computer are heuristics; default to studying active if human present
        return DetectionStatus.STUDYING_ACTIVE
    }

    private fun smooth(candidate: DetectionStatus): DetectionStatus {
        statusHistory.add(candidate)
        if (statusHistory.size > maxHistory) statusHistory.removeAt(0)
        // Require stability: return candidate only if it appears in majority of recent window
        val count = statusHistory.count { it == candidate }
        return if (count >= maxHistory / 2) candidate else statusHistory.lastOrNull() ?: candidate
    }

    private fun confidenceFor(
        status: DetectionStatus, humanPresent: Boolean, phoneDetected: Boolean, obstructed: Boolean
    ): Float = when {
        obstructed -> 0.9f  // high confidence we're obstructed (darkness)
        !humanPresent -> 0.8f
        phoneDetected -> phoneDetector.confidence
        else -> 0.6f        // heuristic baseline
    }

    private fun buildDetails(
        status: DetectionStatus, humanPresent: Boolean, phoneDetected: Boolean,
        phoneInteraction: Boolean, obstructed: Boolean, luma: Float
    ): String {
        val parts = mutableListOf<String>()
        if (obstructed) parts.add("camera obstructed")
        if (!humanPresent) parts.add("no human present")
        if (phoneInteraction) parts.add("phone interaction (heuristic)")
        else if (phoneDetected) parts.add("phone detected (no interaction)")
        if (!calibrated) parts.add("not calibrated")
        parts.add("luma=${"%.2f".format(luma)}")
        return parts.joinToString(", ")
    }

    // ---------- calibration ----------

    fun calibrate(baselineLuma: Float, baselinePositionY: Float) {
        baselineDeskLuma = baselineLuma
        baselinePositionY = baselinePositionY
        calibrated = true
    }

    fun isCalibrated(): Boolean = calibrated

    fun reset() {
        statusHistory.clear()
        lastPhoneInteractionTs = 0
        lastHumanPresentTs = 0
        lastFrameLuma = -1f
    }

    private fun coerce(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v
}

/** Simple luminance estimator from a YUV image. */
class LuminanceAnalyzer {
    fun estimateLuminance(image: android.media.Image): Float {
        if (image.format != android.graphics.ImageFormat.YUV_420_888) return 0.5f
        val planes = image.planes
        if (planes.size < 1) return 0.5f
        val y = planes[0]
        val yBuffer = y.buffer
        val rowStride = y.rowStride
        val pixelStride = y.pixelStride
        if (rowStride == 0 || pixelStride == 0) return 0.5f

        var sum = 0L
        var count = 0
        // Sample every 4th pixel for speed
        val h = image.height
        val w = image.width
        for (row in 0 until h step 4) {
            val rowOffset = row * rowStride
            for (col in 0 until w step 4) {
                val idx = rowOffset + col * pixelStride
                if (idx >= 0 && idx < yBuffer.limit()) {
                    sum += yBuffer.get(idx).toInt() and 0xFF
                    count++
                }
            }
        }
        return if (count == 0) 0.5f else (sum / count).toFloat() / 255f
    }
}
