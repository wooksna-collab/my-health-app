package com.wooksna.myhealth.data.health

import androidx.health.connect.client.records.ExerciseSessionRecord

/** 자주 쓰는 운동 종류의 한국어 이름. 목록에 없으면 "운동". */
fun exerciseTypeName(type: Int): String = when (type) {
    ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "걷기"
    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "달리기"
    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "러닝머신"
    ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "자전거"
    ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "실내 자전거"
    ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "등산"
    ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> "수영"
    ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "근력 운동"
    ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "웨이트"
    ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> "맨손 운동"
    ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "인터벌"
    ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "요가"
    ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> "필라테스"
    ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> "스트레칭"
    ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> "일립티컬"
    ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING -> "계단 오르기"
    ExerciseSessionRecord.EXERCISE_TYPE_BADMINTON -> "배드민턴"
    ExerciseSessionRecord.EXERCISE_TYPE_TABLE_TENNIS -> "탁구"
    ExerciseSessionRecord.EXERCISE_TYPE_GOLF -> "골프"
    else -> "운동"
}
