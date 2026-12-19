package com.wooksna.myhealth.coach

import androidx.health.connect.client.records.ExerciseSessionRecord

/**
 * 운동 종류. 새 운동(예: 자전거)이 생기면 여기 한 줄 추가하면 계획 화면에서 고를 수 있다.
 * [routineId]: 앱이 따라 하기로 안내하는 루틴 (홈트는 본 운동, 그 외는 가기 전 몸풀기)
 * [hcTypes]: 삼성 헬스→Health Connect 운동 기록 중 이 종류로 보는 것 (자동 완료 체크용)
 */
enum class ActivityKind(
    val label: String,
    val emoji: String,
    val defaultMinutes: Int,
    val routineId: String?,
    val hcTypes: Set<Int>,
    val tips: List<String>,
) {
    HOME_WORKOUT(
        "맨손 홈트", "🏠", 20, Routines.homeBasic.id,
        setOf(ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS, ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
            ExerciseSessionRecord.EXERCISE_TYPE_EXERCISE_CLASS),
        listOf("앱의 따라 하기를 켜고 그림·음성 안내대로 하세요.", "말은 할 수 있지만 노래는 어려운 정도가 적당합니다."),
    ),
    GYM(
        "헬스", "🏋️", 50, Routines.warmup.id,
        setOf(ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL, ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY,
            ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL),
        listOf(
            "숨을 참고 무겁게 드는 대신, 적당한 무게로 12~15회 반복하세요.",
            "들어 올릴 때 내쉬고, 내릴 때 들이쉬세요.",
            "세트 사이 1분 이상 쉬고, 유산소 10~15분으로 마무리하세요.",
            "처음 몇 주는 가벼운 무게로 자세부터 익히세요.",
        ),
    ),
    SWIM(
        "수영", "🏊", 40, Routines.warmup.id,
        setOf(ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL, ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER),
        listOf(
            "물에 들어가기 전 몸풀기를 하세요.",
            "처음 5분은 천천히, 쉬엄쉬엄 왕복하세요.",
            "숨이 많이 차면 레인 끝에서 충분히 쉬세요.",
            "다시 시작하는 첫 몇 주는 20~30분이면 충분합니다.",
        ),
    ),
    GOLF(
        "골프", "⛳", 240, Routines.golfWarmup.id,
        setOf(ExerciseSessionRecord.EXERCISE_TYPE_GOLF),
        listOf(
            "티오프 전에 골프 몸풀기를 하세요.",
            "가능하면 카트 대신 걸어서 이동하면 좋은 유산소 운동이 됩니다.",
            "더운 날은 물을 자주 마시고, 그늘에서 쉬세요.",
        ),
    ),
    WALK(
        "걷기", "🚶", 30, null,
        setOf(ExerciseSessionRecord.EXERCISE_TYPE_WALKING, ExerciseSessionRecord.EXERCISE_TYPE_HIKING),
        listOf("조금 숨이 찰 정도로 빠르게 걸으세요.", "갤럭시 핏에서 걷기 운동을 시작하면 자동으로 기록됩니다."),
    ),
    OTHER(
        "기타", "✨", 30, Routines.warmup.id, emptySet(),
        listOf("운동 전 몸풀기를 하고, 처음에는 중간 강도로 하세요."),
    ),
    ;

    val routine: Routine? get() = Routines.find(routineId)

    companion object
}
