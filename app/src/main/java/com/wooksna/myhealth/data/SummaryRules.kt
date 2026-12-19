package com.wooksna.myhealth.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * 화면에 보일 값을 고르는 규칙. Health Connect 클래스에 의존하지 않아 단위 테스트가 쉽다.
 */
object SummaryRules {

    /** 아침/저녁을 나누는 시각 */
    val NOON: LocalTime = LocalTime.NOON

    /** "지난밤" 수면으로 볼 범위: 어제 18시 ~ 오늘 18시 사이에 끝난 수면 */
    val SLEEP_WINDOW_START: LocalTime = LocalTime.of(18, 0)

    data class BpReading(val time: Instant, val systolic: Int, val diastolic: Int)

    data class BpOfDay(val morning: BpReading?, val evening: BpReading?)

    /** 아침 = 정오 전 첫 측정, 저녁 = 정오 이후 마지막 측정 */
    fun pickMorningEvening(readings: List<BpReading>, date: LocalDate, zone: ZoneId): BpOfDay {
        val noon = date.atTime(NOON).atZone(zone).toInstant()
        val sorted = readings.sortedBy { it.time }
        return BpOfDay(
            morning = sorted.firstOrNull { it.time < noon },
            evening = sorted.lastOrNull { it.time >= noon },
        )
    }

    data class SleepSpan(val start: Instant, val end: Instant, val awakeMillis: Long = 0)

    fun sleepWindow(date: LocalDate, zone: ZoneId): Pair<Instant, Instant> {
        val start = date.minusDays(1).atTime(SLEEP_WINDOW_START).atZone(zone).toInstant()
        val end = date.atTime(SLEEP_WINDOW_START).atZone(zone).toInstant()
        return start to end
    }

    /**
     * 지난밤 주 수면을 고른다. 미밴드와 삼성 헬스가 같은 잠을 각각 기록할 수 있어
     * 합산하지 않고 가장 긴 수면 하나를 쓴다.
     */
    fun pickMainSleep(spans: List<SleepSpan>, windowStart: Instant, windowEnd: Instant): SleepSpan? =
        spans
            .filter { it.end > windowStart && it.end <= windowEnd }
            .maxByOrNull { it.end.toEpochMilli() - it.start.toEpochMilli() }

    fun sleepMinutes(span: SleepSpan): Long =
        ((span.end.toEpochMilli() - span.start.toEpochMilli() - span.awakeMillis) / 60_000L)
            .coerceAtLeast(0)
}
