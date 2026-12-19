package com.wooksna.myhealth.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wooksna.myhealth.MyHealthApp
import com.wooksna.myhealth.data.db.DailySummaryEntity
import com.wooksna.myhealth.data.health.HealthConnectAvailability
import com.wooksna.myhealth.data.health.HealthMetric
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val availability: HealthConnectAvailability? = null,
    val granted: Set<String> = emptySet(),
    val loading: Boolean = false,
    val failedItems: List<String> = emptyList(),
    val errorMessage: String? = null,
) {
    fun isGranted(metric: HealthMetric) = metric.readPermission in granted
    val missingMetrics: List<HealthMetric>
        get() = HealthMetric.entries.filterNot { isGranted(it) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val container = app as MyHealthApp
    private val hc = container.healthConnect
    private val repo = container.repository

    val permissionContract = hc.permissionRequestContract()
    val readPermissions: Set<String> = hc.readPermissions
    fun installIntent() = hc.installIntent()
    fun settingsIntent() = hc.settingsIntent()

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val today = MutableStateFlow(LocalDate.now())

    val summary: StateFlow<DailySummaryEntity?> = today
        .flatMapLatest { repo.observeDay(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 화면이 다시 보일 때마다 호출: 상태 확인 → 권한 확인 → 오늘 수치 읽기 */
    fun refresh() {
        if (_state.value.loading) return
        viewModelScope.launch {
            val availability = hc.availability()
            _state.update { it.copy(availability = availability, loading = true, errorMessage = null) }
            if (availability != HealthConnectAvailability.AVAILABLE) {
                _state.update { it.copy(loading = false) }
                return@launch
            }
            try {
                val granted = hc.grantedPermissions()
                val date = LocalDate.now()
                today.value = date
                val failures = if (granted.isEmpty()) emptyList() else repo.refreshDay(date, granted)
                _state.update { it.copy(granted = granted, failedItems = failures, loading = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, errorMessage = "Health Connect를 읽지 못했어요: ${e.message}")
                }
            }
        }
    }

    fun onPermissionsResult(@Suppress("UNUSED_PARAMETER") granted: Set<String>) = refresh()
}
