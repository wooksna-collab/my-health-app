package com.wooksna.myhealth.data

import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import com.wooksna.myhealth.data.db.DailySummaryDao
import com.wooksna.myhealth.data.db.DailySummaryEntity
import com.wooksna.myhealth.data.health.HealthConnectManager
import com.wooksna.myhealth.data.health.HealthMetric
import com.wooksna.myhealth.data.health.describe
import com.wooksna.myhealth.data.health.exerciseTypeName
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Health Connect에서 오늘 수치를 읽어 Room에 저장하고, 화면은 Room을 바라본다.
 * (Health Connect를 못 읽는 상황에서도 마지막으로 읽은 값이 보이도록)
 */
class HealthRepository(
    private val hc: HealthConnectManager,
    private val dao: DailySummaryDao,
) {
    fun observeDay(date: LocalDate): Flow<DailySummaryEntity?> = dao.observe(date.toString())

    /**
     * 권한이 있는 항목만 읽어 오늘 요약을 저장한다.
     * 한 항목이 실패해도 나머지는 계속 읽고, 실패한 항목 이름을 돌려준다.
     */
    suspend fun refreshDay(
        date: LocalDate,
        granted: Set<String>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<String> {
        val failures = mutableListOf<String>()
        val dayStart = date.atStartOfDay(zone).toInstant()
        val now = Instant.now()
        val dayEnd = minOf(date.plusDays(1).atStartOfDay(zone).toInstant(), now)

        fun has(m: HealthMetric) = m.readPermission in granted
        suspend fun <T> safe(m: HealthMetric, block: suspend () -> T): T? =
            if (!has(m)) null else try {
                block()
            } catch (e: Exception) {
                failures += "${m.label} (${e.describe()})"
                null
            }

        val steps = safe(HealthMetric.STEPS) { hc.totalSteps(dayStart, dayEnd) }

        val hrStats = safe(HealthMetric.HEART_RATE) { hc.heartRateStats(dayStart, dayEnd) }
        val latestHr = safe(HealthMetric.HEART_RATE) {
            hc.readRecords(HeartRateRecord::class, dayStart, dayEnd)
                .flatMap { it.samples }
                .maxByOrNull { it.time }
        }

        val resting = safe(HealthMetric.RESTING_HEART_RATE) {
            // 안정 시 심박은 하루 한 번 늦게 기록되기도 해서 최근 36시간 중 가장 최근 값을 쓴다
            hc.readRecords(RestingHeartRateRecord::class, now.minus(Duration.ofHours(36)), now)
                .maxByOrNull { it.time }
        }

        val sleep = safe(HealthMetric.SLEEP) {
            val (wStart, wEnd) = SummaryRules.sleepWindow(date, zone)
            val spans = hc.readRecords(
                SleepSessionRecord::class,
                wStart.minus(Duration.ofHours(18)),
                minOf(wEnd, now),
            ).map { s ->
                val awake = s.stages
                    .filter {
                        it.stage == SleepSessionRecord.STAGE_TYPE_AWAKE ||
                            it.stage == SleepSessionRecord.STAGE_TYPE_OUT_OF_BED
                    }
                    .sumOf { Duration.between(it.startTime, it.endTime).toMillis() }
                SummaryRules.SleepSpan(s.startTime, s.endTime, awake)
            }
            SummaryRules.pickMainSleep(spans, wStart, wEnd)
        }

        val bp = safe(HealthMetric.BLOOD_PRESSURE) {
            val readings = hc.readRecords(BloodPressureRecord::class, dayStart, dayEnd).map {
                SummaryRules.BpReading(
                    time = it.time,
                    systolic = it.systolic.inMillimetersOfMercury.roundToInt(),
                    diastolic = it.diastolic.inMillimetersOfMercury.roundToInt(),
                )
            }
            SummaryRules.pickMorningEvening(readings, date, zone)
        }

        val spo2 = safe(HealthMetric.OXYGEN_SATURATION) {
            hc.readRecords(OxygenSaturationRecord::class, dayStart, dayEnd).maxByOrNull { it.time }
        }

        val exercises = safe(HealthMetric.EXERCISE) {
            hc.readRecords(ExerciseSessionRecord::class, dayStart, dayEnd)
        }.orEmpty()
        val exerciseMinutes = exercises.sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }
        val exerciseSummary = exercises
            .sortedBy { it.startTime }
            .joinToString(", ") {
                val name = it.title?.takeIf { t -> t.isNotBlank() } ?: exerciseTypeName(it.exerciseType)
                "$name ${Duration.between(it.startTime, it.endTime).toMinutes()}분"
            }
            .ifBlank { null }

        dao.upsert(
            DailySummaryEntity(
                date = date.toString(),
                steps = steps,
                heartRateLatest = latestHr?.beatsPerMinute,
                heartRateLatestAt = latestHr?.time?.toEpochMilli(),
                heartRateMin = hrStats?.min,
                heartRateMax = hrStats?.max,
                heartRateAvg = hrStats?.avg,
                restingHeartRate = resting?.beatsPerMinute,
                sleepStart = sleep?.start?.toEpochMilli(),
                sleepEnd = sleep?.end?.toEpochMilli(),
                sleepMinutes = sleep?.let { SummaryRules.sleepMinutes(it) },
                bpMorningSystolic = bp?.morning?.systolic,
                bpMorningDiastolic = bp?.morning?.diastolic,
                bpMorningAt = bp?.morning?.time?.toEpochMilli(),
                bpEveningSystolic = bp?.evening?.systolic,
                bpEveningDiastolic = bp?.evening?.diastolic,
                bpEveningAt = bp?.evening?.time?.toEpochMilli(),
                spo2Percent = spo2?.percentage?.value,
                spo2At = spo2?.time?.toEpochMilli(),
                exerciseCount = exercises.size,
                exerciseMinutes = exerciseMinutes,
                exerciseSummary = exerciseSummary,
                updatedAt = now.toEpochMilli(),
            )
        )
        return failures
    }
}
