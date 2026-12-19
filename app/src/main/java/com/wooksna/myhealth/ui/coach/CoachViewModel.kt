package com.wooksna.myhealth.ui.coach

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wooksna.myhealth.MyHealthApp
import com.wooksna.myhealth.coach.ActivityKind
import com.wooksna.myhealth.coach.SafetySettings
import com.wooksna.myhealth.data.db.ActivityEntity
import com.wooksna.myhealth.data.db.DailySummaryEntity
import com.wooksna.myhealth.data.db.ScheduleEntity
import com.wooksna.myhealth.data.db.WorkoutLogEntity
import com.wooksna.myhealth.data.health.HealthConnectAvailability
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalCoroutinesApi::class)
class CoachViewModel(app: Application) : AndroidViewModel(app) {
    private val container = app as MyHealthApp
    private val repo = container.coachRepository
    private val dao = repo.dao

    val today = MutableStateFlow(LocalDate.now())

    val activities: StateFlow<List<ActivityEntity>> =
        dao.observeActivities().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val schedules: StateFlow<List<ScheduleEntity>> =
        dao.observeSchedules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val weekLogs: StateFlow<List<WorkoutLogEntity>> = today.flatMapLatest {
        val monday = it.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        dao.observeLogs(monday.toString(), monday.plusDays(6).toString())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentLogs: StateFlow<List<WorkoutLogEntity>> =
        dao.observeRecentLogs(15).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val summary: StateFlow<DailySummaryEntity?> = today.flatMapLatest { container.repository.observeDay(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val safety: StateFlow<SafetySettings> = repo.settings.safety

    private val _hcTypes = MutableStateFlow<Map<LocalDate, List<Int>>>(emptyMap())
    val hcTypes: StateFlow<Map<LocalDate, List<Int>>> = _hcTypes.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    var voiceGuide: Boolean
        get() = repo.settings.voiceGuide
        set(v) { repo.settings.voiceGuide = v }

    /** 오늘 아침 혈압과 이번 주 삼성 헬스 운동 기록을 다시 읽는다 */
    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            try {
                val date = LocalDate.now()
                today.value = date
                val hc = container.healthConnect
                if (hc.availability() == HealthConnectAvailability.AVAILABLE) {
                    val granted = runCatching { hc.grantedPermissions() }.getOrDefault(emptySet())
                    if (granted.isNotEmpty()) runCatching { container.repository.refreshDay(date, granted) }
                    val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    _hcTypes.value = repo.hcExerciseTypes(monday, date)
                }
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun saveSafety(s: SafetySettings) = repo.settings.save(s)

    fun markDone(a: ActivityEntity, effort: String?) = viewModelScope.launch { repo.markDone(a, today.value, effort) }

    fun deleteLog(id: Long) = viewModelScope.launch { dao.deleteLog(id) }

    fun saveActivity(
        existing: ActivityEntity?, name: String, kind: ActivityKind, minutes: Int, note: String?,
        weekdays: Set<Int>, minuteOfDay: Int, reminder: Boolean,
    ) = viewModelScope.launch { repo.saveActivity(existing, name, kind, minutes, note, weekdays, minuteOfDay, reminder) }

    fun archiveActivity(a: ActivityEntity) = viewModelScope.launch { repo.archiveActivity(a) }

    fun addOneOff(activityId: Long, date: LocalDate, minuteOfDay: Int, reminder: Boolean) =
        viewModelScope.launch { repo.addOneOff(activityId, date, minuteOfDay, reminder) }

    fun deleteSchedule(s: ScheduleEntity) = viewModelScope.launch { repo.deleteSchedule(s) }
}
