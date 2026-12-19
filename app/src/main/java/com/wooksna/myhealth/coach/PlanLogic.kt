package com.wooksna.myhealth.coach

import com.wooksna.myhealth.data.db.ActivityEntity
import com.wooksna.myhealth.data.db.ScheduleEntity
import com.wooksna.myhealth.data.db.WorkoutLogEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** 어떤 날 해야 할 운동 하나 */
data class PlannedItem(
    val schedule: ScheduleEntity,
    val activity: ActivityEntity,
    val done: Boolean,
    val doneBy: String?,
) {
    val kind: ActivityKind get() = ActivityKind.fromName(activity.kind)
    val time: LocalTime get() = LocalTime.of(schedule.minuteOfDay / 60, schedule.minuteOfDay % 60)
}

fun ActivityKind.Companion.fromName(name: String): ActivityKind =
    ActivityKind.entries.firstOrNull { it.name == name } ?: ActivityKind.OTHER

data class WeekProgress(val days: List<DayProgress>) {
    val planned: Int get() = days.sumOf { it.planned }
    val done: Int get() = days.sumOf { it.done }
}

data class DayProgress(val date: LocalDate, val planned: Int, val done: Int, val extra: Boolean)

object PlanLogic {
    fun appliesTo(s: ScheduleEntity, date: LocalDate): Boolean =
        if (s.date != null) s.date == date.toString() else s.dayOfWeek == date.dayOfWeek.value

    /** 그 시각 이후 가장 가까운 알림 시각. 지난 하루짜리 일정이면 null. */
    fun nextOccurrence(s: ScheduleEntity, now: LocalDateTime): LocalDateTime? {
        val time = LocalTime.of(s.minuteOfDay / 60, s.minuteOfDay % 60)
        s.date?.let {
            val at = LocalDate.parse(it).atTime(time)
            return if (at.isAfter(now)) at else null
        }
        val dow = DayOfWeek.of(s.dayOfWeek ?: return null)
        var at = now.toLocalDate().with(TemporalAdjusters.nextOrSame(dow)).atTime(time)
        if (!at.isAfter(now)) at = at.plusWeeks(1)
        return at
    }

    /**
     * 그날 계획된 운동 목록과 완료 여부.
     * 완료 = 앱 기록(따라 하기·"했음")이 있거나, Health Connect에 같은 종류 운동 세션이 있으면.
     */
    fun itemsFor(
        date: LocalDate,
        schedules: List<ScheduleEntity>,
        activities: List<ActivityEntity>,
        logs: List<WorkoutLogEntity>,
        hcExerciseTypes: List<Int>,
    ): List<PlannedItem> {
        val byId = activities.associateBy { it.id }
        val dayLogs = logs.filter { it.date == date.toString() }
        val usedLogs = mutableSetOf<Long>()
        val usedHc = mutableListOf<Int>().apply { addAll(hcExerciseTypes) }
        return schedules.filter { appliesTo(it, date) }
            .mapNotNull { s -> byId[s.activityId]?.let { s to it } }
            .sortedBy { it.first.minuteOfDay }
            .map { (s, a) ->
                val kind = ActivityKind.fromName(a.kind)
                val log = dayLogs.firstOrNull { it.activityId == a.id && it.id !in usedLogs }
                if (log != null) {
                    usedLogs += log.id
                    PlannedItem(s, a, true, if (log.source == "MANUAL") "직접 체크" else "따라 하기 완료")
                } else {
                    val hc = usedHc.firstOrNull { it in kind.hcTypes }
                    if (hc != null) {
                        usedHc.remove(hc)
                        PlannedItem(s, a, true, "삼성 헬스 기록")
                    } else PlannedItem(s, a, false, null)
                }
            }
    }

    fun weekProgress(
        anyDay: LocalDate,
        schedules: List<ScheduleEntity>,
        activities: List<ActivityEntity>,
        logs: List<WorkoutLogEntity>,
        hcTypesByDate: Map<LocalDate, List<Int>>,
    ): WeekProgress {
        val monday = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return WeekProgress((0L..6L).map { i ->
            val d = monday.plusDays(i)
            val items = itemsFor(d, schedules, activities, logs, hcTypesByDate[d].orEmpty())
            val dayLogCount = logs.count { it.date == d.toString() }
            DayProgress(d, items.size, items.count { it.done },
                extra = items.isEmpty() && (dayLogCount > 0 || hcTypesByDate[d].orEmpty().isNotEmpty()))
        })
    }
}
