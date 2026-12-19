package com.wooksna.myhealth.ui.coach

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wooksna.myhealth.coach.ActivityKind
import com.wooksna.myhealth.coach.DayMode
import com.wooksna.myhealth.coach.PlanLogic
import com.wooksna.myhealth.coach.PlannedItem
import com.wooksna.myhealth.coach.Routine
import com.wooksna.myhealth.coach.Routines
import com.wooksna.myhealth.coach.SafetyDecision
import com.wooksna.myhealth.coach.SafetyRules
import com.wooksna.myhealth.coach.SafetySettings
import com.wooksna.myhealth.coach.fromName
import com.wooksna.myhealth.data.db.ActivityEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)
private val timeFormat = DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN)

/** 따라 하기를 시작할 때 넘기는 정보 */
data class WorkoutRequest(val routine: Routine, val activity: ActivityEntity?, val kind: ActivityKind)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    vm: CoachViewModel,
    onStartWorkout: (WorkoutRequest) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenSafety: () -> Unit,
    onOpenHealth: () -> Unit,
) {
    val today by vm.today.collectAsStateWithLifecycle()
    val activities by vm.activities.collectAsStateWithLifecycle()
    val schedules by vm.schedules.collectAsStateWithLifecycle()
    val weekLogs by vm.weekLogs.collectAsStateWithLifecycle()
    val recentLogs by vm.recentLogs.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()
    val safety by vm.safety.collectAsStateWithLifecycle()
    val hcTypes by vm.hcTypes.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    val decision = SafetyRules.decide(safety, summary?.bpMorningSystolic, summary?.bpMorningDiastolic)
    val items = PlanLogic.itemsFor(today, schedules, activities, weekLogs, hcTypes[today].orEmpty())
    val week = PlanLogic.weekProgress(today, schedules, activities, weekLogs, hcTypes)
    var askEffortFor by remember { mutableStateOf<ActivityEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("오늘 운동", fontWeight = FontWeight.Bold)
                        Text(today.format(dateFormat), style = MaterialTheme.typography.bodyMedium)
                    }
                },
                actions = {
                    if (refreshing) CircularProgressIndicator(Modifier.padding(end = 16.dp).size(24.dp), strokeWidth = 2.dp)
                    else TextButton(onClick = vm::refresh) { Text("새로고침") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NotificationPermissionCard()
            SafetyCard(decision, safety, onOpenSafety)

            if (items.isEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("오늘은 계획된 운동이 없어요", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("쉬는 날이에요. 그래도 몸을 움직이고 싶다면:", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val home = SafetyRules.effectiveRoutine(Routines.homeBasic, safety, decision.mode)
                            Button(onClick = { onStartWorkout(WorkoutRequest(home, null, ActivityKind.HOME_WORKOUT)) }) { Text("홈트 ${home.totalMinutes}분") }
                            OutlinedButton(onClick = { onStartWorkout(WorkoutRequest(SafetyRules.effectiveRoutine(Routines.homeLight, safety, decision.mode), null, ActivityKind.HOME_WORKOUT)) }) { Text("가볍게 15분") }
                        }
                    }
                }
            } else {
                items.forEach { item ->
                    PlannedCard(item, decision, safety,
                        onStart = onStartWorkout,
                        onDone = { askEffortFor = item.activity })
                }
            }

            WeekCard(week)
            NextScheduleLine(schedules, activities)
            RecentLogs(recentLogs, onDelete = vm::deleteLog)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onOpenPlan, modifier = Modifier.weight(1f)) { Text("운동 계획·일정") }
                OutlinedButton(onClick = onOpenSafety, modifier = Modifier.weight(1f)) { Text("안전 기준") }
            }
            TextButton(onClick = onOpenHealth) { Text("오늘 건강 수치 보기 (Health Connect)") }
            Spacer(Modifier.height(16.dp))
        }
    }

    askEffortFor?.let { a ->
        AlertDialog(
            onDismissRequest = { askEffortFor = null },
            title = { Text("${a.name} 했음") },
            text = { Text("힘들었나요?") },
            confirmButton = {
                Row {
                    EFFORTS.forEach { (code, label) ->
                        TextButton(onClick = { vm.markDone(a, code); askEffortFor = null }) { Text(label) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { askEffortFor = null }) { Text("취소") } },
        )
    }
}

@Composable
private fun NotificationPermissionCard() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    if (granted) return
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("운동 시간 알림을 받으려면 허용이 필요해요", fontWeight = FontWeight.Bold)
            Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("알림 허용") }
        }
    }
}

@Composable
private fun SafetyCard(decision: SafetyDecision, safety: SafetySettings, onOpenSafety: () -> Unit) {
    val light = decision.mode == DayMode.LIGHT_ONLY
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (light) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (light) "오늘은 가벼운 운동만" else "오늘 컨디션", fontWeight = FontWeight.Bold)
            decision.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (safety.maxHeartRate == null) {
                Text("심박 상한을 넣으면 운동 중 심박이 높을 때 쉬라고 알려 드려요.", style = MaterialTheme.typography.bodySmall)
            }
            if (decision.needsSetup || safety.maxHeartRate == null) {
                Button(onClick = onOpenSafety) { Text("기준값 입력") }
            }
        }
    }
}

@Composable
private fun PlannedCard(
    item: PlannedItem,
    decision: SafetyDecision,
    safety: SafetySettings,
    onStart: (WorkoutRequest) -> Unit,
    onDone: () -> Unit,
) {
    val kind = item.kind
    val baseRoutine = kind.routine
    val routine = baseRoutine?.let {
        if (kind == ActivityKind.HOME_WORKOUT) SafetyRules.effectiveRoutine(it, safety, decision.mode)
        else SafetyRules.effectiveRoutine(it, safety, DayMode.NORMAL)
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${kind.emoji} ${item.activity.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                Text(item.time.format(timeFormat), style = MaterialTheme.typography.titleMedium)
            }
            if (item.done) {
                Text("✓ 완료 · ${item.doneBy}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            if (kind == ActivityKind.HOME_WORKOUT && routine != null) {
                Text("${routine.name} · 동작 ${routine.steps.size}개", style = MaterialTheme.typography.bodyMedium)
                if (routine.id != baseRoutine?.id) {
                    Text("혈압 기준값 때문에 오늘은 가벼운 루틴으로 바꿨어요.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Text("약 ${item.activity.minutes}분", style = MaterialTheme.typography.bodyMedium)
                if (decision.mode == DayMode.LIGHT_ONLY) {
                    Text("혈압이 기준값 이상인 날이에요. 오늘은 평소보다 가볍고 짧게 하세요.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
                kind.tips.take(2).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                item.activity.note?.takeIf { it.isNotBlank() }?.let { Text("메모: $it", style = MaterialTheme.typography.bodySmall) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (routine != null) {
                    Button(onClick = { onStart(WorkoutRequest(routine, item.activity, kind)) }) {
                        Text(if (kind == ActivityKind.HOME_WORKOUT) "따라 하기 시작" else "몸풀기 따라 하기")
                    }
                }
                if (!item.done) OutlinedButton(onClick = onDone) { Text("했음") }
            }
        }
    }
}

@Composable
private fun WeekCard(week: com.wooksna.myhealth.coach.WeekProgress) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (week.planned > 0) "이번 주 ${week.done}/${week.planned} 완료 (${week.done * 100 / week.planned}%)" else "이번 주 계획 없음",
                fontWeight = FontWeight.Bold,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val todayDate = LocalDate.now()
                week.days.forEach { d ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN),
                            fontWeight = if (d.date == todayDate) FontWeight.Bold else FontWeight.Normal)
                        val (bg, mark) = when {
                            d.planned > 0 && d.done >= d.planned -> MaterialTheme.colorScheme.primary to "✓"
                            d.planned > 0 && d.date.isBefore(todayDate) -> MaterialTheme.colorScheme.errorContainer to "✗"
                            d.planned > 0 -> MaterialTheme.colorScheme.secondaryContainer to "${d.planned - d.done}"
                            d.extra -> MaterialTheme.colorScheme.tertiary to "+"
                            else -> Color.Transparent to "·"
                        }
                        Box(Modifier.size(32.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                            Text(mark, color = if (bg == MaterialTheme.colorScheme.primary || bg == MaterialTheme.colorScheme.tertiary)
                                MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextScheduleLine(schedules: List<com.wooksna.myhealth.data.db.ScheduleEntity>, activities: List<ActivityEntity>) {
    val now = LocalDateTime.now()
    val byId = activities.associateBy { it.id }
    val next = schedules.mapNotNull { s -> byId[s.activityId]?.let { a -> PlanLogic.nextOccurrence(s, now)?.let { it to a } } }
        .minByOrNull { it.first } ?: return
    val (at, a) = next
    val day = when (at.toLocalDate()) {
        now.toLocalDate() -> "오늘"
        now.toLocalDate().plusDays(1) -> "내일"
        else -> at.toLocalDate().format(dateFormat)
    }
    Text("다음 일정: $day ${at.toLocalTime().format(timeFormat)} ${ActivityKind.fromName(a.kind).emoji} ${a.name}",
        style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun RecentLogs(logs: List<com.wooksna.myhealth.data.db.WorkoutLogEntity>, onDelete: (Long) -> Unit) {
    if (logs.isEmpty()) return
    var confirm by remember { mutableStateOf<Long?>(null) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("최근 운동 기록", fontWeight = FontWeight.Bold)
            logs.forEach { l ->
                val time = Instant.ofEpochMilli(l.startedAt).atZone(ZoneId.systemDefault())
                val detail = buildList {
                    add("${l.durationSec / 60}분")
                    if (l.source == "FOLLOW_ALONG") add("동작 ${l.completedSteps}/${l.totalSteps}") else add("직접 체크")
                    effortLabel(l.effort)?.let { add(it) }
                    l.maxHeartRate?.let { add("최고 ${it}bpm") }
                }.joinToString(" · ")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${time.format(DateTimeFormatter.ofPattern("M/d (E)", Locale.KOREAN))} ${ActivityKind.fromName(l.kind).emoji} ${l.activityName}")
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { confirm = l.id }) { Text("삭제") }
                }
            }
        }
    }
    confirm?.let { id ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("이 기록을 지울까요?") },
            confirmButton = { TextButton(onClick = { onDelete(id); confirm = null }) { Text("지우기") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("취소") } },
        )
    }
}
