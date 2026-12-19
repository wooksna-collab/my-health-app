package com.wooksna.myhealth.coach

data class RoutineStep(
    val exerciseId: String,
    val workSec: Int,
    /** 이 동작 뒤 휴식 (마지막 동작이면 무시) */
    val restSec: Int,
    /** 화면에 보일 구간 이름: 준비운동 / 본운동 1세트 / 정리운동 */
    val section: String,
) {
    val exercise: Exercise get() = ExerciseCatalog[exerciseId]
}

data class Routine(
    val id: String,
    val name: String,
    val description: String,
    val steps: List<RoutineStep>,
) {
    val totalSeconds: Int
        get() = steps.withIndex().sumOf { (i, s) -> s.workSec + if (i == steps.lastIndex) 0 else s.restSec }
    val totalMinutes: Int get() = (totalSeconds + 59) / 60
    val isAllLight: Boolean get() = steps.all { it.exercise.intensity == Intensity.LIGHT }
}

/**
 * 기본 루틴 모음. 운동 종류·시간을 바꾸고 싶으면 여기 목록만 고치면 된다.
 * 강도는 처음엔 중간 강도 위주, 고강도 인터벌은 넣지 않는다 (기획서 4.8).
 */
object Routines {
    private fun section(name: String, workSec: Int, restSec: Int, vararg ids: String) =
        ids.map { RoutineStep(it, workSec, restSec, name) }

    /** 맨손 홈트 기본 루틴 — 약 20분, 중간 강도 */
    val homeBasic = Routine(
        id = "home_basic_20",
        name = "맨손 홈트 기본 (약 20분)",
        description = "준비운동 3분 → 근력·유산소 2세트 → 정리운동. 중간 강도, 숨 참는 동작 없음.",
        steps = listOf(RoutineStep("march", 60, 10, "준비운동")) +
            section("준비운동", 40, 10, "arm_circles", "torso_twist") +
            (1..2).flatMap { set ->
                section("본운동 ${set}세트", 40, 20,
                    "squat", "knee_push_up", "reverse_lunge", "glute_bridge", "bird_dog", "brisk_march", "calf_raise")
            } +
            section("정리운동", 40, 5, "hamstring_stretch", "calf_stretch", "chest_stretch") +
            RoutineStep("deep_breathing", 60, 0, "정리운동"),
    )

    /** 혈압이 기준값 이상인 날 등에 쓰는 가벼운 루틴 — 약 15분 */
    val homeLight = Routine(
        id = "home_light_15",
        name = "가벼운 운동 (약 15분)",
        description = "혈압이 높거나 컨디션이 안 좋은 날. 앉았다 일어서기·벽 푸시업·스트레칭 위주.",
        steps = section("준비운동", 60, 10, "march") +
            section("준비운동", 40, 10, "arm_circles", "torso_twist") +
            (1..2).flatMap { set ->
                section("본운동 ${set}세트", 40, 20, "sit_to_stand", "wall_push_up", "side_leg_raise", "calf_raise", "march")
            } +
            section("정리운동", 40, 5, "hamstring_stretch", "chest_stretch") +
            RoutineStep("deep_breathing", 60, 0, "정리운동"),
    )

    /** 수영·헬스 가기 전 몸풀기 — 약 5분 */
    val warmup = Routine(
        id = "warmup_5",
        name = "운동 전 몸풀기 (약 5분)",
        description = "수영장·헬스장 가기 전에 관절을 데워 줍니다.",
        steps = section("몸풀기", 40, 5, "march", "arm_circles", "torso_twist", "sit_to_stand", "calf_raise", "hamstring_stretch") +
            RoutineStep("deep_breathing", 30, 0, "몸풀기"),
    )

    /** 골프 치기 전 몸풀기 — 약 5분 */
    val golfWarmup = Routine(
        id = "golf_warmup_5",
        name = "골프 전 몸풀기 (약 5분)",
        description = "티오프 전 어깨·몸통·허벅지 뒤를 풀어 줍니다.",
        steps = section("몸풀기", 40, 5, "march", "arm_circles", "torso_twist", "hamstring_stretch", "chest_stretch") +
            RoutineStep("golf_swing_warmup", 60, 0, "몸풀기"),
    )

    val all = listOf(homeBasic, homeLight, warmup, golfWarmup)
    fun find(id: String?): Routine? = all.firstOrNull { it.id == id }
}
