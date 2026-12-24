package com.focus_sentinel.app.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focus_sentinel.app.domain.model.*
import com.focus_sentinel.app.domain.repository.RepositoryFactory
import com.focus_sentinel.app.domain.usecase.*
import com.focus_sentinel.app.util.DI
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.max

class SessionViewModel : ViewModel() {

    private val repo: RepositoryFactory = DI.repositoryFactory!!
    private val focusScoreCalculator = FocusScoreCalculator()
    private val coach = StudyCoach()

    // UI state
    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState

    private var timer: SessionTimer = SessionTimer.initial()
    private var config: DetectionConfig = DetectionConfig()
    private var sessionId: Long = -1

    var currentSubject: Subject? = null
        private set

    fun init(sessionId: Long, subjectId: Long?, focusMode: FocusMode) {
        this.sessionId = sessionId
        this.config = DetectionConfig()
        this.timer = SessionTimer.initial(focusMode)
        currentSubject = if (subjectId != null) repo.subject.getSubject(subjectId) else null
        _uiState.value = _uiState.value.copy(subject = currentSubject)
    }

    fun startSession() {
        val now = System.currentTimeMillis()
        timer = timer.startSession(now)
        sessionId = repo.session.startSession(currentSubject?.id, timer.focusMode)
        _uiState.value = _uiState.value.copy(
            state = timer.currentState,
            isSessionActive = true
        )
    }

    fun endSession() {
        val now = System.currentTimeMillis()
        timer = timer.endSession(now)
        repo.session.endSession(sessionId)
        _uiState.value = _uiState.value.copy(
            state = SessionState.SESSION_COMPLETED,
            isSessionActive = false
        )
    }

    fun onDetectionResult(result: com.focus_sentinel.app.camera.detection.DetectorResult) {
        val now = System.currentTimeMillis()
        val previous = timer.currentState
        var next = timer

        when (result.status) {
            DetectionStatus.PHONE_INTERACTION ->
                if (previous != SessionState.DISTRACTION_DETECTED) {
                    next = next.pauseToDistraction(now)
                    repo.statistics.insertDistractionEvent(
                        com.focus_sentinel.app.domain.model.DistractionEvent(
                            sessionId = sessionId, occurredAt = now,
                            type = com.focus_sentinel.app.domain.model.DistractionType.PHONE_INTERACTION
                        )
                    )
                }
            DetectionStatus.AWAY, DetectionStatus.SLEEPING ->
                if (previous != SessionState.AWAY_FROM_DESK) {
                    next = next.pauseToAway(now)
                }
            DetectionStatus.OBSTRUCTED, DetectionStatus.CAMERA_LOST ->
                next = next.pauseToCameraUnavailable(now)
            DetectionStatus.STUDYING_ACTIVE, DetectionStatus.READING, DetectionStatus.WRITING,
            DetectionStatus.COMPUTER_STUDY ->
                if (previous != SessionState.STUDYING) next = next.resumeStudying(now)
        }

        timer = next
        _uiState.value = _uiState.value.copy(
            state = timer.currentState,
            detectionStatus = result.status,
            detectionConfidence = result.confidence,
            humanPresent = result.humanPresent,
            phoneDetected = result.phoneDetected,
            phoneInteraction = result.phoneInteraction,
            obstructed = result.obstructed,
            luminance = result.luminance
        )
    }

    fun togglePause() {
        val now = System.currentTimeMillis()
        timer = when (timer.currentState) {
            SessionState.STUDYING -> timer.pauseToDistraction(now)
            else -> timer.resumeStudying(now)
        }
        _uiState.value = _uiState.value.copy(state = timer.currentState)
    }

    fun startBreak() {
        val now = System.currentTimeMillis()
        timer = timer.pauseToBreak(now)
        _uiState.value = _uiState.value.copy(state = timer.currentState, onBreak = true)
    }

    fun endBreak() {
        val now = System.currentTimeMillis()
        timer = timer.resumeStudying(now)
        _uiState.value = _uiState.value.copy(state = timer.currentState, onBreak = false)
    }

    fun setSubject(subject: Subject) {
        currentSubject = subject
        _uiState.value = _uiState.value.copy(subject = subject)
    }

    val verifiedStudyMs: Long get() = timer.verifiedStudyMs
    val wallClockMs: Long get() = timer.wallClockMs
    val distractionMs: Long get() = timer.distractionMs
    val awayMs: Long get() = timer.awayMs
    val focusScore: Int get() = focusScoreCalculator.calculate(timer)
    val phonePickups: Int get() = timer.phonePickups
    val currentState: SessionState get() = timer.currentState
    val focusMode: FocusMode get() = timer.focusMode
}

data class SessionUiState(
    val state: SessionState = SessionState.READY,
    val detectionStatus: com.focus_sentinel.app.camera.detection.DetectionStatus = com.focus_sentinel.app.camera.detection.DetectionStatus.IDLE,
    val detectionConfidence: Float = 0f,
    val humanPresent: Boolean = false,
    val phoneDetected: Boolean = false,
    val phoneInteraction: Boolean = false,
    val obstructed: Boolean = false,
    val luminance: Float = 0.5f,
    val subject: Subject? = null,
    val isSessionActive: Boolean = false,
    val onBreak: Boolean = false
)
