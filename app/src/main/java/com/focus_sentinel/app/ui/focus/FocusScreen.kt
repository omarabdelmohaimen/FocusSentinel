package com.focus_sentinel.app.ui.focus

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.camera.view.PreviewView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.focus_sentinel.app.camera.CameraController
import com.focus_sentinel.app.camera.DetectFrame
import com.focus_sentinel.app.camera.detection.DetectionStatus
import com.focus_sentinel.app.domain.model.FocusMode
import com.focus_sentinel.app.domain.model.SessionState
import com.focus_sentinel.app.ui.session.SessionViewModel
import com.focus_sentinel.app.ui.theme.FocusSentinelTheme

@Composable
fun FocusScreen(
    navController: androidx.navigation.NavHostController,
    sessionVm: SessionViewModel = viewModel()
) {
    FocusSentinelTheme(darkTheme = true) {
        val state by sessionVm.uiState.collectAsState()
        val scope = rememberCoroutineScope()

        var cameraBound by remember { mutableBooleanOf(false) }
        var frontCamera by remember { mutableStateOf(false) }
        val previewView = PreviewView(LocalView.current.context)

        // Bind camera once when session starts
        LaunchedEffect(sessionVm.currentState) {
            if (sessionVm.currentState == SessionState.STUDYING && !cameraBound) {
                // The actual CameraController binding is orchestrated by FocusSessionActivity
                // via a ViewModel-provided controller. Here we just mark UI ready.
                cameraBound = true
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .paddingTop(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(androidx.compose.material3.Icons.Default.ArrowBack, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = state.subject?.name ?: "Focus Session",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Score ${sessionVm.focusScore}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Divider()

            // Timer + detection status
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large verified timer
                Text(
                    text = formatTime(sessionVm.verifiedStudyMs),
                    style = MaterialTheme.typography.copy(displayLarge = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 64.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    ).displayLarge),
                    color = if (sessionVm.currentState == SessionState.STUDYING)
                        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "of ${formatTime(sessionVm.wallClockMs)} elapsed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Detection status chip
                val statusText = when (sessionVm.currentState) {
                    SessionState.STUDYING -> "Studying — verified"
                    SessionState.DISTRACTION_DETECTED -> "Distraction — paused"
                    SessionState.AWAY_FROM_DESK -> "Away from desk — paused"
                    SessionState.ON_BREAK -> "On break"
                    SessionState.CAMERA_UNAVAILABLE -> "Camera unavailable"
                    SessionState.SESSION_COMPLETED -> "Completed"
                    SessionState.READY -> "Ready"
                }
                val statusColor = when (sessionVm.currentState) {
                    SessionState.STUDYING -> MaterialTheme.colorScheme.primary
                    SessionState.DISTRACTION_DETECTED, SessionState.AWAY_FROM_DESK -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Badge(
                    badgeContent = { Text(statusText, style = MaterialTheme.typography.labelSmall.copy(color = Color.White)) },
                    colors = BadgeDefaults.badgeColors(containerColor = statusColor),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = when (sessionVm.currentState) {
                            SessionState.STUDYING -> androidx.compose.material3.Icons.Default.CheckCircle
                            SessionState.DISTRACTION_DETECTED -> androidx.compose.material3.Icons.Default.Warning
                            SessionState.AWAY_FROM_DESK -> androidx.compose.material3.Icons.Default.DirectionsRun
                            SessionState.ON_BREAK -> androidx.compose.material3.Icons.Default.Coffee
                            SessionState.CAMERA_UNAVAILABLE -> androidx.compose.material3.Icons.Default.CameraOff
                            SessionState.SESSION_COMPLETED -> androidx.compose.material3.Icons.Default.CheckCircle
                            SessionState.READY -> androidx.compose.material3.Icons.Default.PauseCircle
                        },
                        contentDescription = null
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Confidence: ${"%.0f".format(sessionVm.detectionConfidence * 100)}%  |  " +
                        "Phone: ${if (sessionVm.phoneInteraction) "IN HAND" else if (sessionVm.phoneDetected) "ON DESK" else "—"}  |  " +
                        "Human: ${if (sessionVm.humanPresent) "present" else "away"}  |  " +
                        "Light: ${"%.0f".format(sessionVm.luminance * 100)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Divider()

            // Live camera preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .padding(16.dp)
                    .clip(RoundedRectangleShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { context ->
                        PreviewView(context).apply {
                            layoutParams = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams(
                                androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.MATCH_PARENT,
                                androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) { preview ->
                    // placeholder; real binding done in FocusSessionActivity
                }
                if (!cameraBound) {
                    Text("Camera preview hidden. Tap to show.", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Subject selector
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Subject", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = { /* open subject picker */ }) {
                    Text(state.subject?.name ?: "Select subject")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Controls
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
            ) {
                Button(onClick = { sessionVm.togglePause() }) {
                    Text(if (sessionVm.currentState == SessionState.STUDYING) "Pause" else "Resume")
                }
                Button(onClick = { sessionVm.startBreak() }) {
                    Text("Break")
                }
                Button(onClick = { sessionVm.endSession() }, colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )) {
                    Text("End Session")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun formatTime(ms: Long): String {
    val h = ms / 3_600_000
    val m = (ms % 3_600_000) / 60_000
    val s = (ms % 60_000) / 1000
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
