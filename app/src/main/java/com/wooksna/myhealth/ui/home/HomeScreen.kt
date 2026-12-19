package com.wooksna.myhealth.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wooksna.myhealth.data.db.DailySummaryEntity
import com.wooksna.myhealth.data.health.HealthConnectAvailability
import com.wooksna.myhealth.data.health.HealthMetric
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.KOREAN)

private fun Long.toTimeText(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(timeFormat)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onOpenDiagnostics: () -> Unit, vm: HomeViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(vm.permissionContract) {
        vm.onPermissionsResult(it)
    }

    // 앱을 열 때, 그리고 Health Connect 설정에서 돌아올 때마다 새로 읽는다
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("오늘", fontWeight = FontWeight.Bold)
                        Text(
                            LocalDate.now().format(dateFormat),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                },
                actions = {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 16.dp).size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        TextButton(onClick = vm::refresh) { Text("새로고침") }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusBanner(
                state = state,
                onInstall = { context.startSafely(vm.installIntent()) },
                onRequestPermissions = { permissionLauncher.launch(vm.readPermissions) },
            )

            if (state.availability == HealthConnectAvailability.AVAILABLE &&
                state.granted.isNotEmpty() && !state.loading && summary?.hasAnyValue() != true
            ) {
                Banner(
                    title = "오늘 읽어 온 기록이 없어요",
                    body = "삼성 헬스·Mi Fitness가 Health Connect로 데이터를 보내고 있는지 " +
                        "연결 진단에서 확인해 보세요.",
                    action = "연결 진단 열기" to onOpenDiagnostics,
                )
            }

            MetricCards(state = state, s = summary)

            Spacer(Modifier.height(4.dp))
            Text(
                text = summary?.updatedAt?.let { "마지막 업데이트 ${it.toTimeText()} · 출처: Health Connect" }
                    ?: "아직 읽어 온 기록이 없어요",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.availability == HealthConnectAvailability.AVAILABLE) {
                TextButton(onClick = { context.startSafely(vm.settingsIntent()) }) {
                    Text("Health Connect 설정 열기 (권한·연결 앱 관리)")
                }
            }
            TextButton(onClick = onOpenDiagnostics) { Text("연결 진단 (어떤 데이터가 들어와 있는지 보기)") }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusBanner(
    state: HomeUiState,
    onInstall: () -> Unit,
    onRequestPermissions: () -> Unit,
) {
    when (state.availability) {
        null -> Unit
        HealthConnectAvailability.NOT_SUPPORTED -> Banner(
            title = "이 기기에서 Health Connect를 쓸 수 없어요",
            body = "Android 9 이상이 필요합니다.",
        )
        HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE -> Banner(
            title = "Health Connect 설치·업데이트가 필요해요",
            body = "Play 스토어에서 Health Connect를 설치하거나 업데이트한 뒤 돌아와 주세요.",
            action = "Play 스토어 열기" to onInstall,
        )
        HealthConnectAvailability.AVAILABLE -> {
            if (state.missingMetrics.isNotEmpty()) {
                Banner(
                    title = if (state.granted.isEmpty()) "건강 데이터 읽기 권한이 필요해요"
                    else "일부 항목 권한이 꺼져 있어요",
                    body = "허용 안 된 항목: " + state.missingMetrics.joinToString { it.label } +
                        "\n데이터는 이 휴대폰 안에만 저장됩니다.",
                    action = "권한 허용하기" to onRequestPermissions,
                )
            }
        }
    }
    if (state.failedItems.isNotEmpty()) {
        Banner(
            title = "일부 항목을 읽지 못했어요",
            body = state.failedItems.joinToString() + " — 잠시 후 새로고침해 보세요.",
        )
    }
    state.errorMessage?.let { Banner(title = "오류", body = it) }
}

@Composable
private fun Banner(title: String, body: String, action: Pair<String, () -> Unit>? = null) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            action?.let { (label, onClick) -> Button(onClick = onClick) { Text(label) } }
        }
    }
}

@Composable
private fun MetricCards(state: HomeUiState, s: DailySummaryEntity?) {
    fun noPerm(m: HealthMetric) =
        state.availability == HealthConnectAvailability.AVAILABLE && !state.isGranted(m)

    // 혈압 (아침 / 저녁)
    MetricCard(
        title = "혈압",
        noPermission = noPerm(HealthMetric.BLOOD_PRESSURE),
        rows = listOf(
            "아침" to bpText(s?.bpMorningSystolic, s?.bpMorningDiastolic, s?.bpMorningAt),
            "저녁" to bpText(s?.bpEveningSystolic, s?.bpEveningDiastolic, s?.bpEveningAt),
        ),
    )

    MetricCard(
        title = "지난밤 수면",
        noPermission = noPerm(HealthMetric.SLEEP),
        main = s?.sleepMinutes?.let { "${it / 60}시간 ${it % 60}분" },
        sub = if (s?.sleepStart != null && s.sleepEnd != null)
            "${s.sleepStart.toTimeText()} ~ ${s.sleepEnd.toTimeText()}" else null,
    )

    MetricCard(
        title = "안정 시 심박",
        noPermission = noPerm(HealthMetric.RESTING_HEART_RATE),
        main = s?.restingHeartRate?.let { "$it bpm" },
    )

    MetricCard(
        title = "심박",
        noPermission = noPerm(HealthMetric.HEART_RATE),
        main = s?.heartRateLatest?.let { "$it bpm" },
        sub = listOfNotNull(
            s?.heartRateLatestAt?.let { "${it.toTimeText()} 측정" },
            if (s?.heartRateMin != null && s.heartRateMax != null)
                "오늘 ${s.heartRateMin}~${s.heartRateMax}" else null,
            s?.heartRateAvg?.let { "평균 $it" },
        ).joinToString(" · ").ifBlank { null },
    )

    MetricCard(
        title = "걸음 수",
        noPermission = noPerm(HealthMetric.STEPS),
        main = s?.steps?.let { "%,d 걸음".format(it) },
    )

    MetricCard(
        title = "혈중산소",
        noPermission = noPerm(HealthMetric.OXYGEN_SATURATION),
        main = s?.spo2Percent?.let { "%.0f%%".format(it) },
        sub = s?.spo2At?.let { "${it.toTimeText()} 측정" },
    )

    MetricCard(
        title = "오늘 운동",
        noPermission = noPerm(HealthMetric.EXERCISE),
        main = s?.takeIf { it.exerciseCount > 0 }?.let { "${it.exerciseCount}회 · ${it.exerciseMinutes}분" },
        sub = s?.exerciseSummary,
    )
}

private fun DailySummaryEntity.hasAnyValue(): Boolean =
    listOf(steps, heartRateLatest, restingHeartRate, sleepMinutes, bpMorningSystolic,
        bpEveningSystolic, spo2Percent).any { it != null } || exerciseCount > 0

private fun bpText(sys: Int?, dia: Int?, at: Long?): String? =
    if (sys == null || dia == null) null
    else "$sys/$dia mmHg" + (at?.let { " (${it.toTimeText()})" } ?: "")

@Composable
private fun MetricCard(
    title: String,
    noPermission: Boolean,
    main: String? = null,
    sub: String? = null,
    rows: List<Pair<String, String?>>? = null,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when {
                noPermission -> Text("권한 없음", style = MaterialTheme.typography.titleMedium)
                rows != null -> rows.forEach { (label, value) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label,
                            modifier = Modifier.padding(end = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            value ?: "기록 없음",
                            style = if (value != null) MaterialTheme.typography.titleLarge
                            else MaterialTheme.typography.bodyLarge,
                            fontWeight = if (value != null) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
                else -> {
                    Text(
                        main ?: "기록 없음",
                        style = if (main != null) MaterialTheme.typography.headlineSmall
                        else MaterialTheme.typography.bodyLarge,
                        fontWeight = if (main != null) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    sub?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Play 스토어나 설정 화면이 없는 기기: 조용히 무시
    }
}
