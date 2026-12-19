package com.wooksna.myhealth.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 하루 단위로 Health Connect에서 읽어 온 수치를 휴대폰 안(Room)에 보관한다.
 * 값이 없거나 권한이 없으면 null.
 */
@Entity(tableName = "daily_summary")
data class DailySummaryEntity(
    /** yyyy-MM-dd (기기 시간대 기준) */
    @PrimaryKey val date: String,

    val steps: Long? = null,

    /** 오늘 가장 최근 심박 (bpm) 과 측정 시각 */
    val heartRateLatest: Long? = null,
    val heartRateLatestAt: Long? = null,
    val heartRateMin: Long? = null,
    val heartRateMax: Long? = null,
    val heartRateAvg: Long? = null,

    /** 안정 시 심박 (가장 최근 값, bpm) */
    val restingHeartRate: Long? = null,

    /** 지난밤 수면: 시작·끝 (epoch millis), 총 시간(분) */
    val sleepStart: Long? = null,
    val sleepEnd: Long? = null,
    val sleepMinutes: Long? = null,

    /** 혈압 (mmHg). 아침 = 정오 전 첫 측정, 저녁 = 정오 이후 마지막 측정 */
    val bpMorningSystolic: Int? = null,
    val bpMorningDiastolic: Int? = null,
    val bpMorningAt: Long? = null,
    val bpEveningSystolic: Int? = null,
    val bpEveningDiastolic: Int? = null,
    val bpEveningAt: Long? = null,

    /** 혈중산소 (%) 가장 최근 값 */
    val spo2Percent: Double? = null,
    val spo2At: Long? = null,

    /** 오늘 운동 세션 */
    val exerciseCount: Int = 0,
    val exerciseMinutes: Long = 0,
    /** 예: "걷기 32분, 근력 20분" */
    val exerciseSummary: String? = null,

    /** 마지막으로 Health Connect에서 읽은 시각 (epoch millis) */
    val updatedAt: Long,
)
