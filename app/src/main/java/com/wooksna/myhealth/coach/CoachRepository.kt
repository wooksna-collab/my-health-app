package com.wooksna.myhealth.coach

import android.content.Context
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import com.wooksna.myhealth.data.db.ActivityEntity
import com.wooksna.myhealth.data.db.CoachDao
import com.wooksna.myhealth.data.db.ScheduleEntity
import com.wooksna.myhealth.data.db.WorkoutLogEntity
import com.wooksna.myhealth.data.health.HealthConnectAvailability
import com.wooksna.myhealth.data.health.HealthConnectManager
import com.wooksna.myhealth.reminder.ReminderScheduler
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class CoachRepository(
    private val context: Context,
    val dao: CoachDao,
    private val hc: HealthConnectManager,
    val settings: CoachSettingsStore,
) {
    /** 처음 설치 시: 맨손 홈트 20분, 월·수·금 저녁 7시 알림 (계획 화면에서 바꿀 수 있음) */
    suspend fun seedIfNeeded() {
        if (settings.seeded) return
        if (dao.activityCount() == 0) {
            val id = dao.insertActivity(
                ActivityEntity(name = "맨손 홈트", kind = ActivityKind.HOME_WORKOUT.name, minutes = 20)
            )
            listOf(1, 3, 5).forEach { dow ->
                dao.insertSchedule(ScheduleEntity(activityId = id, dayOfWeek = dow, minuteOfDay = 19 * 60))
            }
        }
        settings.seeded = true
        ReminderScheduler.rescheduleAll(context)
    }

    suspend fun saveActivity(
        existing: ActivityEntity?,
        name: String,
        kind: ActivityKind,
        minutes: Int,
        note: String?,
        weekdays: Set<Int>,
        minuteOfDay: Int,
        reminder: Boolean,
    ): Long {
        val id = if (existing == null) {
            dao.insertActivity(ActivityEntity(name = name, kind = kind.name, minutes = minutes, note = note))
        } else {
            dao.updateActivity(existing.copy(name = name, kind = kind.name, minutes = minutes, note = note))
            existing.id
        }
        // 매주 반복 일정은 통째로 다시 만든다 (하루짜리 일정은 그대로 둔다)
        dao.allSchedules().filter { it.activityId == id && it.date == null }.forEach { dao.deleteSchedule(it) }
        weekdays.sorted().forEach { dow ->
            dao.insertSchedule(ScheduleEntity(activityId = id, dayOfWeek = dow, minuteOfDay = minuteOfDay, reminder = reminder))
        }
        ReminderScheduler.rescheduleAll(context)
        return id
    }

    suspend fun archiveActivity(a: ActivityEntity) {
        dao.updateActivity(a.copy(archived = true))
        dao.deleteSchedulesOf(a.id)
        ReminderScheduler.rescheduleAll(context)
    }

    /** 가끔 있는 일정 (예: 12월 27일 골프) */
    suspend fun addOneOff(activityId: Long, date: LocalDate, minuteOfDay: Int, reminder: Boolean) {
        dao.insertSchedule(ScheduleEntity(activityId = activityId, date = date.toString(), minuteOfDay = minuteOfDay, reminder = reminder))
        ReminderScheduler.rescheduleAll(context)
    }

    suspend fun deleteSchedule(s: ScheduleEntity) {
        dao.deleteSchedule(s)
        ReminderScheduler.rescheduleAll(context)
    }

    suspend fun markDone(activity: ActivityEntity, date: LocalDate, effort: String?) {
        dao.insertLog(
            WorkoutLogEntity(
                date = date.toString(), activityId = activity.id, activityName = activity.name,
                kind = activity.kind, startedAt = System.currentTimeMillis(),
                durationSec = activity.minutes * 60, effort = effort, source = "MANUAL",
            )
        )
    }

    private suspend fun canRead(permission: String): Boolean =
        hc.availability() == HealthConnectAvailability.AVAILABLE &&
            runCatching { permission in hc.grantedPermissions() }.getOrDefault(false)

    /** 날짜별 Health Connect 운동 세션 종류 (자동 완료 체크용). 권한이 없으면 빈 값. */
    suspend fun hcExerciseTypes(from: LocalDate, to: LocalDate): Map<LocalDate, List<Int>> {
        if (!canRead(HealthPermission.getReadPermission(ExerciseSessionRecord::class))) return emptyMap()
        val zone = ZoneId.systemDefault()
        return runCatching {
            hc.readRecords(
                ExerciseSessionRecord::class,
                from.atStartOfDay(zone).toInstant(),
                to.plusDays(1).atStartOfDay(zone).toInstant(),
            ).filter { it.metadata.dataOrigin.packageName != context.packageName }
                .groupBy({ it.startTime.atZone(zone).toLocalDate() }, { it.exerciseType })
        }.getOrDefault(emptyMap())
    }

    data class HeartSample(val bpm: Long, val time: Instant)

    /**
     * 최근 심박. 갤럭시 핏 → 삼성 헬스 → Health Connect 로 넘어오는 데 시간이 걸려서
     * 실시간은 아니다 (보통 몇 분 늦음). 너무 오래된 값은 쓰지 않는다.
     */
    suspend fun latestHeartRate(maxAge: Duration = Duration.ofMinutes(10)): HeartSample? {
        if (!canRead(HealthPermission.getReadPermission(HeartRateRecord::class))) return null
        val now = Instant.now()
        return runCatching {
            hc.readRecords(HeartRateRecord::class, now.minus(maxAge), now.plusSeconds(60))
                .flatMap { it.samples }
                .maxByOrNull { it.time }
                ?.let { HeartSample(it.beatsPerMinute, it.time) }
        }.getOrNull()
    }
}
