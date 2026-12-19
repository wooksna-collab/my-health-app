package com.wooksna.myhealth.data.health

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import java.time.Duration
import java.time.Instant

/** 항목 하나의 진단 결과 */
data class MetricDiagnosis(
    val metric: HealthMetric,
    val granted: Boolean,
    /** 최근 [DIAG_DAYS]일 기록 수 (권한 없거나 오류면 null) */
    val recordCount: Int? = null,
    /** 기록을 넣은 앱 이름과 기록 수 */
    val sources: List<Pair<String, Int>> = emptyList(),
    val latestAt: Instant? = null,
    val error: String? = null,
)

data class HealthDiagnosis(
    val availability: HealthConnectAvailability,
    val androidVersion: String,
    val grantedCount: Int,
    val metrics: List<MetricDiagnosis>,
    val checkedAt: Instant,
)

const val DIAG_DAYS = 7L

private fun Record.timeOf(): Instant = when (this) {
    is HeartRateRecord -> endTime
    is SleepSessionRecord -> endTime
    is StepsRecord -> endTime
    is ExerciseSessionRecord -> endTime
    is BloodPressureRecord -> time
    is RestingHeartRateRecord -> time
    is OxygenSaturationRecord -> time
    else -> Instant.EPOCH
}

private fun Context.appLabel(packageName: String): String = try {
    val info = packageManager.getApplicationInfo(packageName, 0)
    "${packageManager.getApplicationLabel(info)} ($packageName)"
} catch (_: PackageManager.NameNotFoundException) {
    packageName
}

/**
 * Health Connect에 실제로 어떤 데이터가 들어와 있는지 확인한다.
 * "기록 없음"이 앱 문제인지, 삼성 헬스·Mi Fitness가 Health Connect로 안 보내는 문제인지 가르는 용도.
 */
suspend fun HealthConnectManager.diagnose(context: Context): HealthDiagnosis {
    val now = Instant.now()
    val availability = availability()
    val android = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}"
    if (availability != HealthConnectAvailability.AVAILABLE) {
        return HealthDiagnosis(availability, android, 0, emptyList(), now)
    }
    val granted = try {
        grantedPermissions()
    } catch (e: Exception) {
        return HealthDiagnosis(
            availability, android, 0,
            HealthMetric.entries.map { MetricDiagnosis(it, false, error = "권한 확인 실패: ${e.describe()}") },
            now,
        )
    }
    val start = now.minus(Duration.ofDays(DIAG_DAYS))
    val metrics = HealthMetric.entries.map { m ->
        if (m.readPermission !in granted) {
            MetricDiagnosis(m, granted = false)
        } else try {
            val records = readRecords(m.recordType, start, now)
            MetricDiagnosis(
                metric = m,
                granted = true,
                recordCount = records.size,
                sources = records
                    .groupingBy { it.metadata.dataOrigin.packageName }
                    .eachCount()
                    .entries.sortedByDescending { it.value }
                    .map { context.appLabel(it.key) to it.value },
                latestAt = records.maxOfOrNull { it.timeOf() },
            )
        } catch (e: Exception) {
            MetricDiagnosis(m, granted = true, error = e.describe())
        }
    }
    return HealthDiagnosis(availability, android, granted.size, metrics, now)
}

fun Throwable.describe(): String = "${this::class.java.simpleName}: ${message ?: "(메시지 없음)"}"
