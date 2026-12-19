package com.wooksna.myhealth.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import kotlin.reflect.KClass

/** Health Connect 사용 가능 상태 */
enum class HealthConnectAvailability {
    /** 사용 가능 */
    AVAILABLE,

    /** 설치·업데이트 필요 (Android 13 이하) */
    NEEDS_INSTALL_OR_UPDATE,

    /** 이 기기에서는 지원하지 않음 */
    NOT_SUPPORTED,
}

/** 앱이 읽는 항목. 화면 표시용 이름과 레코드 타입을 함께 둔다. */
enum class HealthMetric(val label: String, val recordType: KClass<out Record>) {
    HEART_RATE("심박", HeartRateRecord::class),
    RESTING_HEART_RATE("안정 시 심박", RestingHeartRateRecord::class),
    SLEEP("수면", SleepSessionRecord::class),
    STEPS("걸음 수", StepsRecord::class),
    BLOOD_PRESSURE("혈압", BloodPressureRecord::class),
    OXYGEN_SATURATION("혈중산소", OxygenSaturationRecord::class),
    EXERCISE("운동 세션", ExerciseSessionRecord::class);

    val readPermission: String get() = HealthPermission.getReadPermission(recordType)
}

/**
 * Health Connect 접근을 한곳에 모은 클래스.
 * 미밴드(Mi Fitness)와 삼성 헬스가 Health Connect로 보낸 데이터를 읽는다.
 */
class HealthConnectManager(private val context: Context) {

    val readPermissions: Set<String> = HealthMetric.entries.map { it.readPermission }.toSet()

    fun availability(): HealthConnectAvailability =
        when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun grantedPermissions(): Set<String> =
        client.permissionController.getGrantedPermissions()

    fun permissionRequestContract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract()

    /** Play 스토어의 Health Connect 페이지 (설치·업데이트용) */
    fun installIntent(): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(
                "market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
            )
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
        }

    /** Health Connect 설정 화면 (권한을 나중에 바꾸고 싶을 때) */
    fun settingsIntent(): Intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    suspend fun <T : Record> readRecords(type: KClass<T>, start: Instant, end: Instant): List<T> {
        val records = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = type,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageToken = pageToken,
                )
            )
            records += response.records
            pageToken = response.pageToken
        } while (pageToken != null)
        return records
    }

    /** 오늘 걸음 수. 여러 앱이 같은 걸음을 기록해도 Health Connect가 중복을 걸러 합산한다. */
    suspend fun totalSteps(start: Instant, end: Instant): Long? =
        client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(start, end),
            )
        )[StepsRecord.COUNT_TOTAL]

    data class HeartRateStats(val min: Long?, val max: Long?, val avg: Long?)

    suspend fun heartRateStats(start: Instant, end: Instant): HeartRateStats {
        val result = client.aggregate(
            AggregateRequest(
                metrics = setOf(HeartRateRecord.BPM_MIN, HeartRateRecord.BPM_MAX, HeartRateRecord.BPM_AVG),
                timeRangeFilter = TimeRangeFilter.between(start, end),
            )
        )
        return HeartRateStats(
            min = result[HeartRateRecord.BPM_MIN],
            max = result[HeartRateRecord.BPM_MAX],
            avg = result[HeartRateRecord.BPM_AVG],
        )
    }

    companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
    }
}
