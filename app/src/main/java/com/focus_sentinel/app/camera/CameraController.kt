package com.focus_sentinel.app.camera

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.focus_sentinel.app.camera.detection.DetectFrame
import java.util.concurrent.Executor

/**
 * Thin wrapper around CameraX that exposes a live frame stream to the detection engine.
 *
 * All CameraX binding is non-blocking (uses ListenableFuture listeners) so it can be
 * called from ordinary Android lifecycle callbacks without coroutines.
 *
 * Limitations:
 * - Requires CAMERA runtime permission; the caller must grant it.
 * - Background camera access is restricted on Android 10+; MonitoringService keeps a
 *   foreground service with type camera while a session is active.
 * - Only one camera can be active at a time; switching front/rear tears down and restarts.
 */
class CameraController private constructor(
    private val context: Context,
    private val previewView: PreviewView,
    private val onFrame: (DetectFrame) -> Unit,
    private val onError: (Throwable) -> Unit
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var isBound = false

    private constructor(context: Context, previewView: PreviewView, onFrame: (DetectFrame) -> Unit) :
        this(context, previewView, onFrame, { onError(it) })

    /**
     * Bind the camera to the given lifecycle owner. Non-blocking.
     * lensFacing: 0 = front, 1 = back (CameraSelector.DEFAULT_FRONT_CAMERA / BACK_CAMERA ordinal).
     */
    fun bind(lifecycleOwner: androidx.lifecycle.LifecycleOwner, lensFacing: Int) {
        val executor = ContextCompatMainExecutor(context)
        ProcessCameraProvider.getInstance(context).addListener({
            try {
                val provider = ProcessCameraProvider.getInstance(context).get()
                cameraProvider = provider
                provider.unbindAll()

                val cameraSelector = if (lensFacing == 1) CameraSelector.DEFAULT_BACK_CAMERA
                else CameraSelector.DEFAULT_FRONT_CAMERA

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val analyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analyzer.setAnalyzer(executor, FrameAnalyzer(onFrame))

                provider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, analyzer)
                isBound = true
            } catch (e: Exception) {
                isBound = false
                onError(e)
            }
        }, executor)
    }

    fun unbind() {
        cameraProvider?.unbindAll()
        isBound = false
    }

    val isBound: Boolean get() = isBound

    companion object {
        fun create(
            context: Context,
            previewView: PreviewView,
            onFrame: (DetectFrame) -> Unit,
            onError: (Throwable) -> Unit = {}
        ): CameraController =
            CameraController(context, previewView, onFrame, onError)
    }
}

/** A single camera frame handed to the detection engine. */
data class DetectFrame(
    val image: android.media.Image,
    val timestampNs: Long,
    val rotationDegrees: Int
)

internal class FrameAnalyzer(private val onFrame: (DetectFrame) -> Unit) :
    androidx.camera.core.ImageAnalysis.Analyzer {
    override fun analyze(image: androidx.camera.core.ImageProxy) {
        val img = image.image ?: run { image.close(); return }
        onFrame(DetectFrame(img, image.timestamp, image.imageInfo.rotationDegrees))
        image.close()
    }
}

/** Builds and holds a DetectionEngine instance scoped to a session. */
class DetectionEngineFactory {
    fun create(context: Context): com.focus_sentinel.app.camera.detection.DetectionEngine =
        com.focus_sentinel.app.camera.detection.DetectionEngine(context)
}

/** Main-thread executor for CameraX callbacks. */
private class ContextCompatMainExecutor(private val context: Context) : Executor {
    override fun execute(command: Runnable) {
        Handler(Looper.getMainLooper()).post(command)
    }
}
