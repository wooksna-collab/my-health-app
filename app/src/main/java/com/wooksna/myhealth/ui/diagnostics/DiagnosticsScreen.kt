package com.wooksna.myhealth.ui.diagnostics

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wooksna.myhealth.MyHealthApp
import com.wooksna.myhealth.data.health.DIAG_DAYS
import com.wooksna.myhealth.data.health.HealthConnectAvailability
import com.wooksna.myhealth.data.health.HealthDiagnosis
import com.wooksna.myhealth.data.health.diagnose
import com.wooksna.myhealth.data.health.describe
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fmt = DateTimeFormatter.ofPattern("M/d HH:mm", Locale.KOREAN)
private fun Instant.text() = atZone(ZoneId.systemDefault()).format(fmt)

/** Health Connect 연결 상태와 실제로 들어와 있는 데이터를 보여 주는 진단 화면 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val hc = (context.applicationContext as MyHealthApp).healthConnect

    var reloadKey by remember { mutableIntStateOf(0) }
    var diagnosis by remember { mutableStateOf<HealthDiagnosis?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        try {
            diagnosis = hc.diagnose(context)
        } catch (e: Exception) {
            error = e.describe()
        }
        loading = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(hc.permissionRequestContract()) {
        reloadKey++
    }

    fun open(intent: Intent) = try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("연결 진단") },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ 홈") } },
                actions = { TextButton(onClick = { reloadKey++ }, enabled = !loading) { Text("다시 확인") } },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (loading) CircularProgressIndicator()
            error?.let { Text("진단 실패: $it", color = MaterialTheme.colorScheme.error) }

            diagnosis?.let { d ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Health Connect: " + when (d.availability) {
                            HealthConnectAvailability.AVAILABLE -> "사용 가능"
                            HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE -> "설치·업데이트 필요"
                            HealthConnectAvailability.NOT_SUPPORTED -> "지원 안 됨"
                        }, fontWeight = FontWeight.Bold)
                        Text("허용된 읽기 권한: ${d.grantedCount} / ${hc.readPermissions.size}")
                        Text(d.androidVersion, style = MaterialTheme.typography.bodySmall)
                        Text("확인 시각 ${d.checkedAt.text()} · 최근 ${DIAG_DAYS}일 기록 기준",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }

                Text(
                    "아래에 \"기록 0건\"이면 이 앱 문제가 아니라, 삼성 헬스·Mi Fitness가 아직 Health Connect로 " +
                        "데이터를 보내지 않는 상태입니다. 출처 앱 이름을 보면 어느 앱이 보내고 있는지 알 수 있어요.",
                    style = MaterialTheme.typography.bodyMedium,
                )

                d.metrics.forEach { m ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(m.metric.label, fontWeight = FontWeight.Bold)
                            when {
                                !m.granted -> Text("권한 없음", color = MaterialTheme.colorScheme.error)
                                m.error != null -> Text("읽기 오류: ${m.error}", color = MaterialTheme.colorScheme.error)
                                else -> {
                                    Text("기록 ${m.recordCount}건" +
                                        (m.latestAt?.let { " · 가장 최근 ${it.text()}" } ?: ""))
                                    m.sources.forEach { (app, count) ->
                                        Text("  출처: $app — ${count}건", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(onClick = { permissionLauncher.launch(hc.readPermissions) }, modifier = Modifier.fillMaxWidth()) {
                Text("권한 다시 요청하기")
            }
            OutlinedButton(onClick = { open(hc.settingsIntent()) }, modifier = Modifier.fillMaxWidth()) {
                Text("Health Connect 설정 열기")
            }
            context.packageManager.getLaunchIntentForPackage("com.sec.android.app.shealth")?.let { intent ->
                OutlinedButton(onClick = { open(intent) }, modifier = Modifier.fillMaxWidth()) {
                    Text("삼성 헬스 열기")
                }
            }
        }
    }
}
