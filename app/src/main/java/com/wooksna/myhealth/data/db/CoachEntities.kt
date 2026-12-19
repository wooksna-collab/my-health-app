package com.wooksna.myhealth.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 내가 하는 운동 하나 (예: 맨손 홈트, 수영, 헬스, 골프). 종류는 coach.ActivityKind 이름. */
@Entity(tableName = "activity")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String,
    val minutes: Int,
    val note: String? = null,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * 운동 일정. 매주 반복(dayOfWeek 1=월…7=일) 또는 특정 날짜 하루(date = yyyy-MM-dd) 중 하나.
 * minuteOfDay = 시작 시각(자정부터 분). reminder = 그 시각에 알림.
 */
@Entity(tableName = "schedule", indices = [Index("activityId")])
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityId: Long,
    val dayOfWeek: Int? = null,
    val date: String? = null,
    val minuteOfDay: Int,
    val reminder: Boolean = true,
)

/** 운동 기록 (따라 하기로 끝냈거나 "했음"을 누른 것) */
@Entity(tableName = "workout_log", indices = [Index("date")])
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val date: String,
    val activityId: Long?,
    val activityName: String,
    val kind: String,
    val startedAt: Long,
    val durationSec: Int,
    val completedSteps: Int = 0,
    val totalSteps: Int = 0,
    /** EASY / OK / HARD (힘들었나요?) */
    val effort: String? = null,
    val maxHeartRate: Long? = null,
    /** FOLLOW_ALONG / MANUAL */
    val source: String,
)
