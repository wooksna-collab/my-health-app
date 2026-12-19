package com.wooksna.myhealth.coach

/** 사용자가 담당의와 상의해 직접 입력하는 기준값. 앱은 기본 숫자를 정해 두지 않는다. */
data class SafetySettings(
    val bpSystolicLimit: Int? = null,
    val bpDiastolicLimit: Int? = null,
    /** 운동 중 심박 상한 (bpm) */
    val maxHeartRate: Int? = null,
    /** 혈압약 복용 중이면 숨 참고 버티는 동작을 뺀다 */
    val onBpMedication: Boolean = true,
)

enum class DayMode { NORMAL, LIGHT_ONLY }

data class SafetyDecision(
    val mode: DayMode,
    /** 화면에 보여 줄 한 줄 설명 */
    val message: String?,
    /** 기준값을 아직 안 넣었는지 */
    val needsSetup: Boolean,
)

/**
 * 기획서 4.8 기본 안전 규칙. AI 제안이 생겨도 이 규칙이 우선한다.
 *  1. 아침 혈압이 기준값 이상이면 가벼운 운동만
 *  2. 혈압약 복용 중이면 숨 참는 정적 동작 제외 (반복 위주)
 *  3. 고강도 동작·인터벌은 기본 제외
 *  4. 운동 중 심박이 상한을 넘으면 휴식 안내
 */
object SafetyRules {

    fun decide(settings: SafetySettings, morningSystolic: Int?, morningDiastolic: Int?): SafetyDecision {
        val sysLimit = settings.bpSystolicLimit
        val diaLimit = settings.bpDiastolicLimit
        if (sysLimit == null && diaLimit == null) {
            return SafetyDecision(DayMode.NORMAL, "혈압 기준값을 아직 넣지 않았어요. 담당의와 정한 값을 설정에서 입력해 주세요.", needsSetup = true)
        }
        if (morningSystolic == null || morningDiastolic == null) {
            return SafetyDecision(DayMode.NORMAL, "오늘 아침 혈압 기록이 없어요. 운동 전에 한 번 재 보면 더 안전해요.", needsSetup = false)
        }
        val over = (sysLimit != null && morningSystolic >= sysLimit) ||
            (diaLimit != null && morningDiastolic >= diaLimit)
        return if (over) {
            SafetyDecision(
                DayMode.LIGHT_ONLY,
                "아침 혈압 $morningSystolic/$morningDiastolic 이 기준값 이상이라 오늘은 가벼운 운동만 해요.",
                needsSetup = false,
            )
        } else {
            SafetyDecision(DayMode.NORMAL, "아침 혈압 $morningSystolic/$morningDiastolic · 기준값 미만, 평소대로 해요.", needsSetup = false)
        }
    }

    /** 이 동작을 오늘 해도 되는지 */
    fun isAllowed(ex: Exercise, settings: SafetySettings, mode: DayMode): Boolean = when {
        ex.intensity == Intensity.HIGH -> false
        ex.isometricHold && settings.onBpMedication -> false
        mode == DayMode.LIGHT_ONLY && ex.intensity != Intensity.LIGHT -> false
        else -> true
    }

    /**
     * 오늘 실제로 할 루틴. 가벼운 날인데 루틴에 중간 강도 동작이 있으면 가벼운 루틴으로 통째로 바꾸고,
     * 그 밖에는 허용 안 되는 동작만 뺀다.
     */
    fun effectiveRoutine(routine: Routine, settings: SafetySettings, mode: DayMode): Routine {
        if (mode == DayMode.LIGHT_ONLY && !routine.isAllLight) {
            return effectiveRoutine(Routines.homeLight, settings, mode)
        }
        val kept = routine.steps.filter { isAllowed(it.exercise, settings, mode) }
        return if (kept.size == routine.steps.size) routine else routine.copy(steps = kept)
    }

    fun heartRateTooHigh(bpm: Long?, settings: SafetySettings): Boolean {
        val max = settings.maxHeartRate ?: return false
        return bpm != null && bpm >= max
    }
}
