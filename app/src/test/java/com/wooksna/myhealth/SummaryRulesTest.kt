package com.wooksna.myhealth

import com.wooksna.myhealth.data.SummaryRules
import com.wooksna.myhealth.data.SummaryRules.BpReading
import com.wooksna.myhealth.data.SummaryRules.SleepSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SummaryRulesTest {
    private val zone = ZoneId.of("Asia/Seoul")
    private val day = LocalDate.of(2026, 12, 19)
    private fun at(d: LocalDate, h: Int, m: Int = 0) = d.atTime(h, m).atZone(zone).toInstant()

    @Test
    fun morningIsFirstBeforeNoon_eveningIsLastAfterNoon() {
        val readings = listOf(
            BpReading(at(day, 21), 128, 82),
            BpReading(at(day, 7), 135, 88),
            BpReading(at(day, 8), 130, 85),
            BpReading(at(day, 19), 125, 80),
        )
        val bp = SummaryRules.pickMorningEvening(readings, day, zone)
        assertEquals(135, bp.morning?.systolic)
        assertEquals(128, bp.evening?.systolic)
    }

    @Test
    fun noEveningReading() {
        val bp = SummaryRules.pickMorningEvening(listOf(BpReading(at(day, 7), 130, 85)), day, zone)
        assertEquals(130, bp.morning?.systolic)
        assertNull(bp.evening)
    }

    @Test
    fun mainSleepIsLongestInWindow_andDuplicatesAreNotSummed() {
        val yesterday = day.minusDays(1)
        val (ws, we) = SummaryRules.sleepWindow(day, zone)
        val spans = listOf(
            SleepSpan(at(yesterday, 23, 30), at(day, 6, 30)), // 삼성 헬스 7h
            SleepSpan(at(yesterday, 23, 40), at(day, 6, 20)), // 다른 앱(예: OMRON)의 중복 기록
            SleepSpan(at(yesterday, 14), at(yesterday, 14, 30)), // 어제 낮잠: 범위 밖
        )
        val main = SummaryRules.pickMainSleep(spans, ws, we)!!
        assertEquals(7 * 60L, SummaryRules.sleepMinutes(main))
    }

    @Test
    fun awakeTimeIsSubtracted() {
        val span = SleepSpan(at(day, 0), at(day, 7), awakeMillis = 30 * 60_000L)
        assertEquals(390L, SummaryRules.sleepMinutes(span))
    }
}
