package com.wooksna.myhealth.ui.coach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wooksna.myhealth.coach.SafetySettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetySettingsScreen(vm: CoachViewModel, onBack: () -> Unit) {
    val current = vm.safety.value
    var sys by remember { mutableStateOf(current.bpSystolicLimit?.toString().orEmpty()) }
    var dia by remember { mutableStateOf(current.bpDiastolicLimit?.toString().orEmpty()) }
    var hr by remember { mutableStateOf(current.maxHeartRate?.toString().orEmpty()) }
    var med by remember { mutableStateOf(current.onBpMedication) }
    var voice by remember { mutableStateOf(vm.voiceGuide) }
    var saved by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    fun num(s: String) = s.filter(Char::isDigit).take(3)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("안전 기준") }, navigationIcon = { TextButton(onClick = onBack) { Text("뒤로") } })
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("담당의와 상의해서 정한 값을 넣어 주세요. 앱은 기본 숫자를 정해 두지 않아요.", style = MaterialTheme.typography.bodyMedium)

            Text("아침 혈압 기준값", fontWeight = FontWeight.Bold)
            Text("아침 혈압이 이 값 이상(수축기 또는 이완기 중 하나라도)인 날은 가벼운 운동만 하게 해요.",
                style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(sys, { sys = num(it); saved = false }, label = { Text("수축기 (위)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(dia, { dia = num(it); saved = false }, label = { Text("이완기 (아래)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }

            Text("운동 중 심박 상한", fontWeight = FontWeight.Bold)
            Text("이 값 이상이면 운동을 잠시 멈추고 쉬라고 알려요. 혈압약 중에는 심박을 낮추는 약도 있으니 꼭 담당의와 정하세요. " +
                "갤럭시 핏 심박은 삼성 헬스를 거쳐 몇 분 늦게 들어올 수 있어요.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(hr, { hr = num(it); saved = false }, label = { Text("심박 상한 (bpm)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("혈압약 복용 중", fontWeight = FontWeight.Bold)
                    Text("켜 두면 플랭크처럼 숨 참고 버티는 동작을 빼고 반복 동작 위주로 해요.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(med, { med = it; saved = false })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("음성 안내", fontWeight = FontWeight.Bold)
                    Text("따라 하기 중 다음 동작·자세 요령을 한국어로 읽어 줘요.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(voice, { voice = it; saved = false })
            }
            Text("고강도 동작(버피·점프 스쿼트 등)은 항상 빠져 있어요.", style = MaterialTheme.typography.bodySmall)

            Button(onClick = {
                vm.saveSafety(SafetySettings(sys.toIntOrNull(), dia.toIntOrNull(), hr.toIntOrNull(), med))
                vm.voiceGuide = voice
                saved = true
            }, modifier = Modifier.fillMaxWidth()) { Text("저장") }
            if (saved) Text("저장했어요.", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp))
        }
    }
}
