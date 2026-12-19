package com.wooksna.myhealth.ui.coach

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wooksna.myhealth.MyHealthApp
import com.wooksna.myhealth.coach.ActivityKind
import com.wooksna.myhealth.coach.CoachRepository
import com.wooksna.myhealth.coach.Routine
import com.wooksna.myhealth.coach.RoutineStep
import com.wooksna.myhealth.coach.SafetyRules
import com.wooksna.myhealth.data.db.WorkoutLogEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

enum class Phase { PREVIEW, PREPARE, WORK, REST, DONE }

data class WorkoutState(
    val routine: Routine? = null,
    val activityName: String = "",
    val phase: Phase = Phase.PREVIEW,
    /** 지금(또는 쉬는 동안 다음) 동작 번호 */
    val index: Int = 0,
    val remainingSec: Int = 0,
    val phaseTotalSec: Int = 1,
    val paused: Boolean = false,
    val completedSteps: Int = 0,
    val elapsedSec: Int = 0,
    val heartRate: Long? = null,
    val heartRateAgeSec: Long? = null,
    val maxHeartRateSeen: Long? = null,
    val heartWarning: String? = null,
    val savedLogId: Long? = null,
    val effort: String? = null,
    val ttsReady: Boolean = false,
    val ttsMissing: Boolean = false,
) {
    val step: RoutineStep? get() = routine?.steps?.getOrNull(index)
    val totalSteps: Int get() = routine?.steps?.size ?: 0
}

/** 따라 하기: 운동/휴식 타이머 + 한국어 음성 안내 + 심박 확인 */
class WorkoutViewModel(app: Application) : AndroidViewModel(app) {
    private val repo: CoachRepository = (app as MyHealthApp).coachRepository
    private val settings = repo.settings

    private val _state = MutableStateFlow(WorkoutState())
    val state: StateFlow<WorkoutState> = _state.asStateFlow()

    private var activityId: Long? = null
    private var kind: ActivityKind = ActivityKind.HOME_WORKOUT
    private var startedAt: Instant? = null
    private var ticker: Job? = null
    private var hrJob: Job? = null
    private var lastWarnedSample: Instant? = null

    private var tts: TextToSpeech? = null

    fun load(routine: Routine, activityId: Long?, activityName: String, kind: ActivityKind) {
        if (_state.value.routine != null) return
        this.activityId = activityId
        this.kind = kind
        _state.update { it.copy(routine = routine, activityName = activityName) }
        if (settings.voiceGuide) initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(getApplication()) { status ->
            val t = tts ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val r = t.setLanguage(Locale.KOREAN)
                val ok = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                t.setSpeechRate(0.95f)
                _state.update { it.copy(ttsReady = ok, ttsMissing = !ok) }
            } else {
                _state.update { it.copy(ttsMissing = true) }
            }
        }
    }

    private fun say(text: String, flush: Boolean = false) {
        if (!_state.value.ttsReady) return
        tts?.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, text.hashCode().toString())
    }

    fun start() {
        val r = _state.value.routine ?: return
        startedAt = Instant.now()
        val first = r.steps.first().exercise
        enter(Phase.PREPARE, 0, 10)
        say("${r.name.substringBefore(" (")}를 시작합니다. 첫 동작은 ${first.name}입니다. ${first.voiceCue}", flush = true)
        ticker = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                if (!_state.value.paused) tick()
            }
        }
        hrJob = viewModelScope.launch {
            while (isActive) {
                checkHeartRate()
                delay(20_000)
            }
        }
    }

    private fun enter(phase: Phase, index: Int, seconds: Int) {
        _state.update { it.copy(phase = phase, index = index, remainingSec = seconds, phaseTotalSec = maxOf(seconds, 1)) }
    }

    private fun tick() {
        _state.update { it.copy(remainingSec = it.remainingSec - 1, elapsedSec = it.elapsedSec + 1) }
        val s = _state.value
        val step = s.step ?: return
        if (s.phase == Phase.WORK && step.workSec >= 30 && s.remainingSec == step.workSec / 2) {
            if (step.exerciseId in SWITCH_SIDES) say("반대쪽으로 바꾸세요.")
            else if (step.workSec >= 40) say("절반 지났어요. 숨 참지 마세요.")
        }
        if (s.remainingSec in 1..3 && s.phase != Phase.PREVIEW) say(COUNT[s.remainingSec])
        if (s.remainingSec <= 0) advance()
    }

    private fun advance() {
        val s = _state.value
        val r = s.routine ?: return
        when (s.phase) {
            Phase.PREPARE -> startWork(s.index)
            Phase.WORK -> {
                val done = s.completedSteps + 1
                _state.update { it.copy(completedSteps = done) }
                val step = r.steps[s.index]
                val next = r.steps.getOrNull(s.index + 1)
                when {
                    next == null -> finish()
                    step.restSec > 0 -> {
                        enter(Phase.REST, s.index + 1, step.restSec)
                        val sectionChange = next.section != step.section
                        say(
                            (if (sectionChange) "${next.section}입니다. " else "휴식. ") +
                                "다음 동작은 ${next.exercise.name}입니다.",
                        )
                    }
                    else -> startWork(s.index + 1)
                }
            }
            Phase.REST -> startWork(s.index)
            else -> Unit
        }
    }

    private fun startWork(index: Int) {
        val step = _state.value.routine?.steps?.getOrNull(index) ?: return finish()
        enter(Phase.WORK, index, step.workSec)
        say("시작. ${step.exercise.voiceCue}")
    }

    fun togglePause() {
        val paused = !_state.value.paused
        _state.update { it.copy(paused = paused, heartWarning = if (!paused) null else it.heartWarning) }
        say(if (paused) "잠시 멈춥니다." else "다시 시작합니다.", flush = true)
    }

    fun skip() {
        val s = _state.value
        if (s.phase == Phase.WORK) {
            // 건너뛴 동작은 완료로 세지 않는다
            val r = s.routine ?: return
            val next = s.index + 1
            if (next > r.steps.lastIndex) finish() else {
                enter(Phase.REST, next, 5)
                say("다음 동작은 ${r.steps[next].exercise.name}입니다.", flush = true)
            }
        } else if (s.phase == Phase.REST || s.phase == Phase.PREPARE) {
            startWork(s.index)
        }
    }

    fun stopEarly() = finish()

    private suspend fun checkHeartRate() {
        val sample = repo.latestHeartRate() ?: run {
            _state.update { it.copy(heartRate = null, heartRateAgeSec = null) }
            return
        }
        val age = Duration.between(sample.time, Instant.now()).seconds.coerceAtLeast(0)
        _state.update {
            it.copy(
                heartRate = sample.bpm, heartRateAgeSec = age,
                maxHeartRateSeen = if (startedAt != null && sample.time.isAfter(startedAt)) maxOf(it.maxHeartRateSeen ?: 0, sample.bpm) else it.maxHeartRateSeen,
            )
        }
        val safety = settings.safety.value
        if (SafetyRules.heartRateTooHigh(sample.bpm, safety) && sample.time != lastWarnedSample &&
            _state.value.phase in setOf(Phase.WORK, Phase.REST, Phase.PREPARE)
        ) {
            lastWarnedSample = sample.time
            _state.update {
                it.copy(
                    paused = true,
                    heartWarning = "심박 ${sample.bpm}bpm — 상한 ${safety.maxHeartRate}bpm 이상이에요. 숨이 고를 때까지 쉬었다가 다시 시작하세요.",
                )
            }
            say("심박이 높아요. 잠시 쉬면서 숨을 고르세요. 괜찮아지면 다시 시작을 누르세요.", flush = true)
        }
    }

    private fun finish() {
        if (_state.value.phase == Phase.DONE) return
        ticker?.cancel()
        hrJob?.cancel()
        val s = _state.value
        _state.update { it.copy(phase = Phase.DONE, paused = false, heartWarning = null) }
        val r = s.routine ?: return
        val complete = s.completedSteps >= r.steps.size
        say(if (complete) "수고하셨습니다. 오늘 운동을 모두 마쳤어요." else "여기까지 기록할게요. 수고하셨습니다.", flush = true)
        if (s.completedSteps == 0) return
        viewModelScope.launch {
            val id = repo.dao.insertLog(
                WorkoutLogEntity(
                    date = LocalDate.now().toString(),
                    activityId = activityId,
                    activityName = s.activityName,
                    kind = kind.name,
                    startedAt = (startedAt ?: Instant.now()).toEpochMilli(),
                    durationSec = s.elapsedSec,
                    completedSteps = s.completedSteps,
                    totalSteps = r.steps.size,
                    maxHeartRate = s.maxHeartRateSeen,
                    source = "FOLLOW_ALONG",
                )
            )
            _state.update { it.copy(savedLogId = id) }
        }
    }

    fun setEffort(effort: String) {
        val id = _state.value.savedLogId ?: return
        _state.update { it.copy(effort = effort) }
        viewModelScope.launch { repo.dao.setEffort(id, effort) }
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
    }

    companion object {
        private val SWITCH_SIDES = setOf("hamstring_stretch", "calf_stretch", "side_leg_raise")
        private val COUNT = arrayOf("", "하나", "둘", "셋")
    }
}
