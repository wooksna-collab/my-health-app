package com.wooksna.myhealth

import com.wooksna.myhealth.coach.DayMode
import com.wooksna.myhealth.coach.ExerciseCatalog
import com.wooksna.myhealth.coach.Intensity
import com.wooksna.myhealth.coach.PlanLogic
import com.wooksna.myhealth.coach.Routines
import com.wooksna.myhealth.coach.SafetyRules
import com.wooksna.myhealth.coach.SafetySettings
import com.wooksna.myhealth.data.db.ActivityEntity
import com.wooksna.myhealth.data.db.ScheduleEntity
import com.wooksna.myhealth.data.db.WorkoutLogEntity
import androidx.health.connect.client.records.ExerciseSessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class CoachRulesTest {
    private val limits = SafetySettings(bpSystolicLimit = 150, bpDiastolicLimit = 95, maxHeartRate = 130)

    @Test fun noLimitsMeansSetupNeededAndNoRestriction() {
        val d = SafetyRules.decide(SafetySettings(), 170, 100)
        assertEquals(DayMode.NORMAL, d.mode)
        assertTrue(d.needsSetup)
    }

    @Test fun bpAtOrAboveLimitMeansLightOnly() {
        assertEquals(DayMode.LIGHT_ONLY, SafetyRules.decide(limits, 150, 80).mode)
        assertEquals(DayMode.LIGHT_ONLY, SafetyRules.decide(limits, 130, 95).mode)
        assertEquals(DayMode.NORMAL, SafetyRules.decide(limits, 149, 94).mode)
        assertEquals(DayMode.NORMAL, SafetyRules.decide(limits, null, null).mode)
    }

    @Test fun lightDaySwapsToAllLightRoutine() {
        val r = SafetyRules.effectiveRoutine(Routines.homeBasic, limits, DayMode.LIGHT_ONLY)
        assertEquals(Routines.homeLight.id, r.id)
        assertTrue(r.steps.all { it.exercise.intensity == Intensity.LIGHT })
    }

    @Test fun highIntensityAndBreathHoldingNeverAllowedOnMedication() {
        assertFalse(SafetyRules.isAllowed(ExerciseCatalog["burpee"], limits, DayMode.NORMAL))
        assertFalse(SafetyRules.isAllowed(ExerciseCatalog["plank"], limits, DayMode.NORMAL))
        assertTrue(SafetyRules.isAllowed(ExerciseCatalog["plank"], limits.copy(onBpMedication = false), DayMode.NORMAL))
        Routines.all.forEach { r ->
            assertEquals(r.steps, SafetyRules.effectiveRoutine(r, limits, DayMode.NORMAL).steps)
        }
    }

    @Test fun basicRoutineIsAboutTwentyMinutes() {
        assertTrue(Routines.homeBasic.totalMinutes in 18..23)
        assertTrue(Routines.homeLight.totalMinutes in 12..17)
    }

    @Test fun heartRateWarning() {
        assertTrue(SafetyRules.heartRateTooHigh(131, limits))
        assertFalse(SafetyRules.heartRateTooHigh(120, limits))
        assertFalse(SafetyRules.heartRateTooHigh(200, SafetySettings()))
    }

    private val home = ActivityEntity(id = 1, name = "맨손 홈트", kind = "HOME_WORKOUT", minutes = 20)
    private val golf = ActivityEntity(id = 2, name = "골프", kind = "GOLF", minutes = 240)
    private val monday = LocalDate.of(2026, 12, 21)

    @Test fun weeklyAndOneOffSchedules() {
        val s = listOf(
            ScheduleEntity(id = 1, activityId = 1, dayOfWeek = 1, minuteOfDay = 19 * 60),
            ScheduleEntity(id = 2, activityId = 2, date = "2026-12-21", minuteOfDay = 7 * 60),
        )
        val items = PlanLogic.itemsFor(monday, s, listOf(home, golf), emptyList(), emptyList())
        assertEquals(listOf("골프", "맨손 홈트"), items.map { it.activity.name })
        assertTrue(PlanLogic.itemsFor(monday.plusDays(1), s, listOf(home, golf), emptyList(), emptyList()).isEmpty())
        assertEquals(1, PlanLogic.itemsFor(monday.plusWeeks(1), s, listOf(home, golf), emptyList(), emptyList()).size)
    }

    @Test fun doneByLogOrHealthConnect() {
        val s = listOf(
            ScheduleEntity(id = 1, activityId = 1, dayOfWeek = 1, minuteOfDay = 19 * 60),
            ScheduleEntity(id = 2, activityId = 2, date = "2026-12-21", minuteOfDay = 7 * 60),
        )
        val log = WorkoutLogEntity(id = 9, date = "2026-12-21", activityId = 1, activityName = "맨손 홈트", kind = "HOME_WORKOUT",
            startedAt = 0, durationSec = 1200, source = "FOLLOW_ALONG")
        val items = PlanLogic.itemsFor(monday, s, listOf(home, golf), listOf(log), listOf(ExerciseSessionRecord.EXERCISE_TYPE_GOLF))
        assertTrue(items.all { it.done })
        val week = PlanLogic.weekProgress(monday.plusDays(3), s, listOf(home, golf), listOf(log),
            mapOf(monday to listOf(ExerciseSessionRecord.EXERCISE_TYPE_GOLF)))
        assertEquals(2, week.planned)
        assertEquals(2, week.done)
    }

    @Test fun nextOccurrence() {
        val weekly = ScheduleEntity(id = 1, activityId = 1, dayOfWeek = 1, minuteOfDay = 19 * 60)
        // 월요일 20시 → 다음 주 월요일 19시
        assertEquals(LocalDateTime.of(2026, 12, 28, 19, 0), PlanLogic.nextOccurrence(weekly, monday.atTime(20, 0)))
        assertEquals(LocalDateTime.of(2026, 12, 21, 19, 0), PlanLogic.nextOccurrence(weekly, monday.atTime(8, 0)))
        val oneOff = ScheduleEntity(id = 2, activityId = 2, date = "2026-12-21", minuteOfDay = 7 * 60)
        assertNull(PlanLogic.nextOccurrence(oneOff, monday.atTime(8, 0)))
    }
}
