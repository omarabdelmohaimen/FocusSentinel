package com.focus_sentinel.app.ui.session

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Event
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.focus_sentinel.app.R
import com.focus_sentinel.app.camera.CameraController
import com.focus_sentinel.app.camera.DetectFrame
import com.focus_sentinel.app.camera.detection.DetectionEngine
import com.focus_sentinel.app.domain.model.FocusMode
import com.focus_sentinel.app.ui.focus.FocusScreen
import com.focus_sentinel.app.ui.theme.FocusSentinelTheme
import androidx.compose.ui.platform.LocalContext
import androidx.camera.view.PreviewView

/**
 * Full-screen focus session activity. Binds CameraX and feeds frames into the detection
 * pipeline which drives the SessionViewModel timer state machine.
 */
class FocusSessionActivity : AppCompatActivity() {

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.all { it }) startSession() else finish()
    }

    private lateinit var viewModel: SessionViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[SessionViewModel::class.java]

        val subjectId = intent.getLongExtra("subject_id", -1).takeIf { it >= 0 }
        val modeName = intent.getStringExtra("focus_mode") ?: FocusMode.SMART.name
        viewModel.init(0, subjectId, FocusMode.valueOf(modeName))

        setContent {
            FocusSentinelTheme(darkTheme = true) {
                SessionRoot(sessionVm = viewModel)
            }
        }
    }

    private fun startSession() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
            return
        }
        viewModel.startSession()
    }

    @Composable
    private fun SessionRoot(sessionVm: SessionViewModel) {
        val lifecycleOwner = LocalLifecycleOwner.current
        val context = LocalContext.current
        val previewView = PreviewView(context)

        val controller = remember { CameraController.create(context, previewView) }
        val engine = remember { DetectionEngine(context) }

        DisposableEffect(lifecycleOwner, previewView, controller, engine) {
            var bound = false
            val observer = object : DefaultLifecycleObserver {
                override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
                    if (!bound && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED
                    ) {
                        try {
                            controller.bind(lifecycleOwner, 1) // rear camera default
                            bound = true
                        } catch (e: Exception) {
                            // Camera unavailable; UI reflects camera_unavailable state
                        }
                    }
                }
                override fun onStop(owner: androidx.lifecycle.LifecycleOwner) {
                    if (bound) { controller.unbind(); bound = false }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                controller.unbind()
            }
        }

        FocusScreen(androidx.navigation.NavHostController(this), sessionVm)
    }
}
