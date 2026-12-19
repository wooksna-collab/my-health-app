package com.wooksna.myhealth.coach

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 안전 기준값 등 설정 (휴대폰 안 SharedPreferences) */
class CoachSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("coach_settings", Context.MODE_PRIVATE)
    private val _safety = MutableStateFlow(load())
    val safety: StateFlow<SafetySettings> = _safety.asStateFlow()

    var voiceGuide: Boolean
        get() = prefs.getBoolean("voice", true)
        set(v) = prefs.edit { putBoolean("voice", v) }

    var seeded: Boolean
        get() = prefs.getBoolean("seeded", false)
        set(v) = prefs.edit { putBoolean("seeded", v) }

    private fun load() = SafetySettings(
        bpSystolicLimit = prefs.getInt("bp_sys", 0).takeIf { it > 0 },
        bpDiastolicLimit = prefs.getInt("bp_dia", 0).takeIf { it > 0 },
        maxHeartRate = prefs.getInt("hr_max", 0).takeIf { it > 0 },
        onBpMedication = prefs.getBoolean("bp_med", true),
    )

    fun save(s: SafetySettings) {
        prefs.edit {
            putInt("bp_sys", s.bpSystolicLimit ?: 0)
            putInt("bp_dia", s.bpDiastolicLimit ?: 0)
            putInt("hr_max", s.maxHeartRate ?: 0)
            putBoolean("bp_med", s.onBpMedication)
        }
        _safety.value = s
    }
}
