package com.wooksna.myhealth.ui.coach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wooksna.myhealth.coach.ActivityKind
import com.wooksna.myhealth.coach.Exercise
import com.wooksna.myhealth.coach.Routine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    routine: Routine,
    activityId: Long?,
    activityName: String,
    kind: ActivityKind,
    note: String?,
    onClose: () -> Unit,
    vm: WorkoutViewModel = viewModel(key = "workout-${routine.id}-$activityId"),
) {
    LaunchedEffect(routine.id) { vm.load(routine, activityId, activityName, kind) }
    val s by vm.state.collectAsStateWithLifecycle()
    var confirmStop by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Exercise?>(null) }

    val running = s.phase in setOf(Phase.PREPARE, Phase.WORK, Phase.REST)
    // 운동하는 동안 화면이 꺼지지 않게
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { if (running) confirmStop = true else onClose() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(routine.name) },
                navigationIcon = {
                    TextButton(onClick = { if (running) confirmStop = true else onClose() }) { Text("닫기") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when (s.phase) {
                Phase.PREVIEW -> Preview(routine, kind, note, s, onStart = vm::start, onDetail = { detail = it })
                Phase.DONE -> Finished(s, onEffort = vm::setEffort, onClose = onClose)
                else -> Running(s, onPause = vm::togglePause, onSkip = vm::skip, onStop = { confirmStop = true }, onDetail = { detail = it })
            }
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("운동을 그만할까요?") },
            text = { Text("지금까지 한 동작은 기록됩니다.") },
            confirmButton = { TextButton(onClick = { confirmStop = false; vm.stopEarly() }) { Text("그만하기") } },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text("계속하기") } },
        )
    }
    detail?.let { ExerciseDetailDialog(it) { detail = null } }
}

@Composable
private fun Preview(routine: Routine, kind: ActivityKind, note: String?, s: WorkoutState, onStart: () -> Unit, onDetail: (Exercise) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(routine.description, style = MaterialTheme.typography.bodyMedium)
            Text("총 ${routine.totalMinutes}분 · 동작 ${routine.steps.size}개", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (kind != ActivityKind.HOME_WORKOUT) {
                Spacer(Modifier.height(8.dp))
                TipCard("${kind.emoji} ${kind.label} 요령", kind.tips + listOfNotNull(note?.takeIf { it.isNotBlank() }?.let { "메모: $it" }))
            }
            if (s.ttsMissing) {
                Spacer(Modifier.height(8.dp))
                Text("음성 안내를 쓸 수 없어요. 설정 > 일반 > 텍스트 음성 변환에서 한국어 음성을 받아 주세요.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("따라 하기 시작", fontSize = 18.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text("동작을 누르면 그림과 자세 설명을 볼 수 있어요.", style = MaterialTheme.typography.bodySmall)
        }
        itemsIndexed(routine.steps) { i, step ->
            Column {
                if (i == 0 || routine.steps[i - 1].section != step.section) {
                    Text(step.section, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                }
                Card(Modifier.fillMaxWidth().clickable { onDetail(step.exercise) }) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        ExerciseFigure(step.exercise, animate = false, modifier = Modifier.size(56.dp))
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text("${i + 1}. ${step.exercise.name}", fontWeight = FontWeight.SemiBold)
                            Text("${step.workSec}초" + if (step.restSec > 0 && i < routine.steps.lastIndex) " · 휴식 ${step.restSec}초" else "",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun Running(s: WorkoutState, onPause: () -> Unit, onSkip: () -> Unit, onStop: () -> Unit, onDetail: (Exercise) -> Unit) {
    val step = s.step ?: return
    val ex = step.exercise
    val label = when (s.phase) {
        Phase.PREPARE -> "준비"
        Phase.REST -> "휴식 · 다음 동작"
        else -> step.section
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LinearProgressIndicator(
            progress = { (s.completedSteps.toFloat() / s.totalSteps.coerceAtLeast(1)) },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        Text("${s.index + 1} / ${s.totalSteps} · $label", style = MaterialTheme.typography.labelLarge)
        Text(ex.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        ExerciseFigure(
            ex, animate = s.phase == Phase.WORK && !s.paused,
            modifier = Modifier.fillMaxWidth(0.8f).aspectRatio(1f).clickable { onDetail(ex) },
        )
        Text(
            "%d:%02d".format(s.remainingSec.coerceAtLeast(0) / 60, s.remainingSec.coerceAtLeast(0) % 60),
            fontSize = 64.sp, fontWeight = FontWeight.Bold,
            color = if (s.phase == Phase.WORK) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
        )
        LinearProgressIndicator(
            progress = { 1f - s.remainingSec.toFloat() / s.phaseTotalSec },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(ex.voiceCue, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        HeartLine(s)
        s.heartWarning?.let {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        if (s.paused && s.heartWarning == null) Text("일시 정지됨", color = MaterialTheme.colorScheme.error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onStop) { Text("그만") }
            Button(onClick = onPause, modifier = Modifier.weight(1f)) { Text(if (s.paused) "다시 시작" else "잠시 멈춤") }
            OutlinedButton(onClick = onSkip) { Text("건너뛰기") }
        }
        TextButton(onClick = { onDetail(ex) }) { Text("자세 설명·주의점 보기") }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HeartLine(s: WorkoutState) {
    val text = when {
        s.heartRate == null -> "심박: 최근 10분 기록 없음 (갤럭시 핏 → 삼성 헬스 동기화 대기)"
        else -> {
            val age = s.heartRateAgeSec ?: 0
            val ago = if (age < 60) "${age}초 전" else "${age / 60}분 전"
            "심박 ${s.heartRate} bpm · $ago 측정"
        }
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

@Composable
private fun Finished(s: WorkoutState, onEffort: (String) -> Unit, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("수고하셨어요!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("${s.elapsedSec / 60}분 ${s.elapsedSec % 60}초 · 동작 ${s.completedSteps}/${s.totalSteps}개 완료")
        s.maxHeartRateSeen?.let { Text("운동 중 최고 심박 $it bpm (삼성 헬스 기록 기준)", style = MaterialTheme.typography.bodySmall) }
        if (s.completedSteps == 0) {
            Text("완료한 동작이 없어 기록하지 않았어요.")
        } else {
            Text(if (s.savedLogId != null) "운동 기록을 저장하고 오늘 운동을 체크했어요." else "저장 중…", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("힘들었나요?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EFFORTS.forEach { (code, label) ->
                    val selected = s.effort == code
                    if (selected) Button(onClick = { onEffort(code) }) { Text(label) }
                    else OutlinedButton(onClick = { onEffort(code) }, enabled = s.savedLogId != null) { Text(label) }
                }
            }
            if (s.effort == "HARD") Text("다음에는 가벼운 루틴이나 휴식을 늘려 보세요.", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClose, colors = ButtonDefaults.buttonColors()) { Text("오늘 화면으로") }
    }
}

val EFFORTS = listOf("EASY" to "쉬움", "OK" to "적당", "HARD" to "힘듦")
fun effortLabel(code: String?) = EFFORTS.firstOrNull { it.first == code }?.second

@Composable
fun TipCard(title: String, lines: List<String>) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            lines.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
fun ExerciseDetailDialog(ex: Exercise, onDismiss: () -> Unit) {
    val uri = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ex.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExerciseFigure(ex, animate = true, modifier = Modifier.fillMaxWidth().aspectRatio(1.3f))
                Text("자세", fontWeight = FontWeight.Bold)
                ex.steps.forEachIndexed { i, line -> Text("${i + 1}. $line") }
                Text("주의점", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                ex.cautions.forEach { Text("• $it") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기") } },
        dismissButton = { TextButton(onClick = { uri.openUri(ex.youtubeUrl) }) { Text("유튜브에서 영상 찾기") } },
    )
}
