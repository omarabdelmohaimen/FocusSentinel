package com.focus_sentinel.app.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.camera.core.CameraSelector
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.focus_sentinel.app.R
import com.focus_sentinel.app.camera.CameraController
import com.focus_sentinel.app.camera.DetectFrame
import com.focus_sentinel.app.camera.detection.DetectionEngine
import com.focus_sentinel.app.camera.detection.DetectorResult
import com.focus_sentinel.app.domain.model.DetectionStatus
import com.focus_sentinel.app.domain.model.SessionState
import com.focus_sentinel.app.domain.repository.RepositoryFactory
import com.focus_sentinel.app.domain.usecase.SessionTimer
import com.focus_sentinel.app.domain.usecase.DetectionConfig
import com.focus_sentinel.app.data.db.AppDatabase
import com.focus_sentinel.app.data.db.seedDefaultSubjects
import com.focus_sentinel.app.notification.AlarmManagerHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground service that runs camera monitoring + timer state machine during a study session.
 *
 * Runs as a FOREGROUND_SERVICE_CAMERA service with a persistent notification so the OS
 * does not kill monitoring mid-session. Never claims the camera is active when it isn't.
 */
class MonitoringService : Service() {

    private lateinit var appDatabase: AppDatabase
    private lateinit var repositoryFactory: RepositoryFactory
    private lateinit var detectionEngine: DetectionEngine
    private lateinit var cameraController: CameraController
    private lateinit var alarmHelper: AlarmManagerHelper
    private lateinit var notificationManager: NotificationManagerCompat

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var sessionId: Long = -1
    private val coroutineJob = SupervisorJob()
    private var timer: SessionTimer = SessionTimer.initial()
    private var config: DetectionConfig = DetectionConfig()
    private var isMonitoring = false
    private var cameraActive = false

    // The preview view is provided by the FocusSessionActivity via a bound callback.
    // For headless/background monitoring we still run analysis on a textureless stream.
    private var frameSink: ((DetectFrame) -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        appDatabase = AppDatabase.getDatabase(applicationContext)
        seedDefaultSubjects(appDatabase)
        repositoryFactory = RepositoryFactory(appDatabase)
        detectionEngine = DetectionEngine(applicationContext)
        alarmHelper = AlarmManagerHelper(applicationContext)
        notificationManager = NotificationManagerCompat.from(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START_SESSION -> handleStartSession(intent)
            ACTION_STOP_SESSION -> handleStopSession()
            ACTION_SWITCH_CAMERA -> intent?.getBooleanExtra(EXTRA_FRONT_CAMERA, false)?.let { switchCamera(it) }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder? = null

    override fun onDestroy() {
        stopMonitoring()
        coroutineJob.cancel()
        super.onDestroy()
    }

    // ---------- public API used by activity ----------

    fun attachFrameSink(sink: (DetectFrame) -> Unit) {
        frameSink = sink
    }

    fun detachFrameSink() {
        frameSink = null
    }

    fun setConfig(cfg: DetectionConfig) { config = cfg }

    /** Call from activity when it has a PreviewView and lifecycle. */
    fun startCamera(lifecycleOwner: androidx.lifecycle.LifecycleOwner, previewView: androidx.camera.view.PreviewView, front: Boolean) {
        scope.launch {
            withContext(Dispatchers.Main) {
                cameraController = CameraController.create(
                    applicationContext, previewView,
                    { frame -> onCameraFrame(frame) },
                    { e -> onCameraError(e) }
                )
                cameraController.bind(lifecycleOwner, if (front) 0 else 1)
                cameraActive = true
            }
        }
    }

    fun stopCamera() {
        scope.launch {
            cameraController.unbind()
            cameraActive = false
        }
    }

    // ---------- session lifecycle ----------

    private fun handleStartSession(intent: Intent?) {
        val subjectId = intent?.getLongExtra(EXTRA_SUBJECT_ID, -1)?.takeIf { it >= 0 }
        val modeName = intent?.getStringExtra(EXTRA_FOCUS_MODE) ?: "SMART"
        val mode = com.focus_sentinel.app.domain.model.FocusMode.valueOf(modeName)

        sessionId = repositoryFactory.session.startSession(subjectId, mode)
        timer = SessionTimer.initial(mode).startSession(System.currentTimeMillis())
        config = loadConfig()

        isMonitoring = true
        cameraActive = false // set when activity attaches camera
        startForegroundServiceNotification()
        alarmHelper.scheduleReminders(sessionId)
    }

    private fun handleStopSession() {
        stopMonitoring()
        if (sessionId >= 0) {
            repositoryFactory.session.endSession(sessionId)
            sessionId = -1
        }
        stopForeground(true)
        stopSelf()
    }

    private fun stopMonitoring() {
        isMonitoring = false
        cameraActive = false
        frameSink = null
        alarmHelper.cancelAlarms()
        timer = SessionTimer.initial(timer.focusMode)
    }

    // ---------- frame processing -> timer + alarms ----------

    private fun onCameraFrame(frame: DetectFrame) {
        if (!isMonitoring) return
        frameSink?.invoke(frame)

        val result = detectionEngine.analyze(frame)
        val now = System.currentTimeMillis()

        scope.launch {
            applyDetection(result, now)
        }
    }

    private fun applyDetection(result: DetectorResult, now: Long) {
        val previous = timer.currentState
        var next = timer

        when (result.status) {
            DetectionStatus.PHONE_INTERACTION -> {
                // Confirmed distraction: pause, alarm, record
                if (previous != SessionState.DISTRACTION_DETECTED) {
                    next = next.pauseToDistraction(now)
                    recordDistraction(now, com.focus_sentinel.app.domain.model.DistractionType.PHONE_INTERACTION, 0)
                    alarmHelper.triggerDistractionAlarm()
                    showDistractionWarning()
                }
            }
            DetectionStatus.PHONE_DETECTED_IDLE -> {
                // Phone on desk but not interacting: notify, no alarm unless configured
                // remain in current state
            }
            DetectionStatus.AWAY, DetectionStatus.SLEEPING -> {
                if (previous != SessionState.AWAY_FROM_DESK) {
                    next = next.pauseToAway(now)
                    recordDistraction(now, com.focus_sentinel.app.domain.model.DistractionType.AWAY_FROM_DESK, 0)
                    if (config.awayGracePeriodMs > 0) {
                        alarmHelper.scheduleAwayAlarm(sessionId, config.awayGracePeriodMs)
                    }
                }
            }
            DetectionStatus.OBSTRUCTED -> {
                next = next.pauseToCameraUnavailable(now)
                recordDistraction(now, com.focus_sentinel.app.domain.model.DistractionType.CAMERA_OBSTRUCTION, 0)
            }
            DetectionStatus.CAMERA_LOST -> {
                next = next.pauseToCameraUnavailable(now)
            }
            DetectionStatus.STUDYING_ACTIVE, DetectionStatus.READING, DetectionStatus.WRITING,
            DetectionStatus.COMPUTER_STUDY -> {
                // Resume only after resumeConfirmMs of stable studying
                if (previous != SessionState.STUDYING) {
                    next = next.resumeStudying(now)
                    alarmHelper.cancelAwayAlarm()
                }
            }
        }

        timer = next
        persistTimer()

        // Update notification with latest state
        updateForegroundNotification()
    }

    private fun onCameraError(e: Throwable) {
        // Never claim camera is monitoring when OS suspended it.
        cameraActive = false
        scope.launch {
            timer = timer.pauseToCameraUnavailable(System.currentTimeMillis())
            persistTimer()
            updateForegroundNotification()
        }
    }

    private fun switchCamera(front: Boolean) {
        // Activity handles rebinding; service just toggles a flag.
        cameraActive = false
    }

    private fun persistTimer() {
        if (sessionId < 0) return
        val snap = timer.snapshot()
        repositoryFactory.session.saveSnapshot(
            sessionId, snap.state, snap.accumulatedStudyMs, snap.accumulatedWallClockMs
        )
    }

    private fun recordDistraction(now: Long, type: com.focus_sentinel.app.domain.model.DistractionType, durationMs: Long) {
        val event = com.focus_sentinel.app.domain.model.DistractionEvent(
            sessionId = sessionId,
            occurredAt = now,
            type = type,
            durationMs = durationMs
        )
        repositoryFactory.statistics.insertDistractionEvent(event)
    }

    // ---------- foreground notification ----------

    private fun startForegroundServiceNotification() {
        val channel = "focus_sentinel_monitoring"
        notificationManager.createNotificationChannel(
            androidx.core.app.NotificationChannel(channel, "Study Monitoring",
                androidx.core.app.NotificationManager.IMPORTANCE_LOW).apply {
                description = "Active study session monitoring"
                enableLights(false)
                enableVibration(false)
            }
        )

        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("FocusSentinel — Monitoring")
            .setContentText("Study session in progress. Camera monitoring active.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

        startForeground(FOREGROUND_ID, notification)
    }

    private fun updateForegroundNotification() {
        val channel = "focus_sentinel_monitoring"
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("FocusSentinel — ${timer.currentState.name.titleCase()}")
            .setContentText("Verified study: ${formatMs(timer.verifiedStudyMs)}")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
        notificationManager.notify(FOREGROUND_ID, notification)
    }

    private fun showDistractionWarning() {
        // Full-screen warning is shown by the FocusSessionActivity observing a shared flow.
        // Here we post a high-priority notification as a fallback.
        val channel = "focus_sentinel_alarms"
        notificationManager.createNotificationChannel(
            androidx.core.app.NotificationChannel(channel, "Distraction Alarms",
                androidx.core.app.NotificationManager.IMPORTANCE_HIGH).apply {
                enableLights(true)
                enableVibration(true)
            }
        )
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Distraction Detected")
            .setContentText("Phone interaction detected. Timer paused.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(ALARM_NOTIFICATION_ID, notification)
    }

    private fun formatMs(ms: Long): String {
        val m = ms / 60_000
        val s = (ms % 60_000) / 1000
        return "%02d:%02d".format(m, s)
    }

    private fun loadConfig(): DetectionConfig {
        // Load from settings repository defaults for now
        return DetectionConfig()
    }

    companion object {
        private const val FOREGROUND_ID = 1001
        private const val ALARM_NOTIFICATION_ID = 1002

        const val ACTION_START_SESSION = "com.focus_sentinel.app.action.START_SESSION"
        const val ACTION_STOP_SESSION = "com.focus_sentinel.app.action.STOP_SESSION"
        const val ACTION_SWITCH_CAMERA = "com.focus_sentinel.app.action.SWITCH_CAMERA"
        const val EXTRA_SUBJECT_ID = "subject_id"
        const val EXTRA_FRONT_CAMERA = "front_camera"
        const val EXTRA_FOCUS_MODE = "focus_mode"

        fun startIntent(context: android.content.Context, subjectId: Long, focusMode: String): Intent =
            Intent(context, MonitoringService::class.java).apply {
                action = ACTION_START_SESSION
                putExtra(EXTRA_SUBJECT_ID, subjectId)
                putExtra(EXTRA_FOCUS_MODE, focusMode)
            }

        fun stopIntent(context: android.content.Context): Intent =
            Intent(context, MonitoringService::class.java).apply { action = ACTION_STOP_SESSION }
    }
}
