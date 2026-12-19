package com.wooksna.myhealth.ui.coach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wooksna.myhealth.coach.ActivityKind
import com.wooksna.myhealth.coach.fromName
import com.wooksna.myhealth.data.db.ActivityEntity
import com.wooksna.myhealth.data.db.ScheduleEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_NAMES = listOf("월", "화", "수", "목", "금", "토", "일")
private val oneOffFormat = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)

fun minuteText(m: Int): String {
    val h = m / 60
    val min = m % 60
    val ampm = if (h < 12) "오전" else "오후"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$ampm $h12:%02d".format(min)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(vm: CoachViewModel, onBack: () -> Unit) {
    val activities by vm.activities.collectAsStateWithLifecycle()
    val schedules by vm.schedules.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ActivityEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var oneOffFor by remember { mutableStateOf<ActivityEntity?>(null) }
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("운동 계획·일정") },
                navigationIcon = { TextButton(onClick = onBack) { Text("뒤로") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("하는 운동마다 매주 요일·시각을 정하면 그 시각에 알림이 와요. 골프처럼 가끔 하는 운동은 날짜를 지정해 넣으세요.",
                style = MaterialTheme.typography.bodyMedium)
            activities.forEach { a ->
                val kind = ActivityKind.fromName(a.kind)
                val mine = schedules.filter { it.activityId == a.id }
                val weekly = mine.filter { it.date == null }.sortedBy { it.dayOfWeek }
                val oneOffs = mine.filter { it.date != null }.sortedBy { it.date }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${kind.emoji} ${a.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f))
                            Text("약 ${a.minutes}분", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            if (weekly.isEmpty()) "매주 일정 없음"
                            else "매주 " + weekly.joinToString("·") { DAY_NAMES[(it.dayOfWeek ?: 1) - 1] } +
                                " " + minuteText(weekly.first().minuteOfDay) +
                                if (weekly.first().reminder) " · 알림 켬" else " · 알림 끔",
                        )
                        oneOffs.forEach { s ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("📅 ${LocalDate.parse(s.date).format(oneOffFormat)} ${minuteText(s.minuteOfDay)}" +
                                    if (s.reminder) " · 알림" else "", modifier = Modifier.weight(1f))
                                TextButton(onClick = { vm.deleteSchedule(s) }) { Text("삭제") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { editing = a }) { Text("바꾸기") }
                            OutlinedButton(onClick = { oneOffFor = a }) { Text("날짜 지정 추가") }
                        }
                    }
                }
            }
            Button(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) { Text("+ 운동 추가 (수영, 헬스, 골프, 걷기…)") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (creating || editing != null) {
        val target = editing
        ActivityEditor(
            existing = target,
            existingSchedules = schedules.filter { target != null && it.activityId == target.id && it.date == null },
            onDismiss = { creating = false; editing = null },
            onSave = { name, kind, minutes, note, days, minuteOfDay, reminder ->
                vm.saveActivity(target, name, kind, minutes, note, days, minuteOfDay, reminder)
                creating = false; editing = null
            },
            onArchive = target?.let { { vm.archiveActivity(it); editing = null } },
        )
    }
    oneOffFor?.let { a ->
        OneOffDialog(
            defaultMinute = schedules.firstOrNull { it.activityId == a.id }?.minuteOfDay ?: (7 * 60),
            onDismiss = { oneOffFor = null },
            onSave = { date, minute, reminder -> vm.addOneOff(a.id, date, minute, reminder); oneOffFor = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActivityEditor(
    existing: ActivityEntity?,
    existingSchedules: List<ScheduleEntity>,
    onDismiss: () -> Unit,
    onSave: (String, ActivityKind, Int, String?, Set<Int>, Int, Boolean) -> Unit,
    onArchive: (() -> Unit)?,
) {
    var kind by remember { mutableStateOf(existing?.let { ActivityKind.fromName(it.kind) } ?: ActivityKind.SWIM) }
    var name by remember { mutableStateOf(existing?.name ?: kind.label) }
    var minutesText by remember { mutableStateOf((existing?.minutes ?: kind.defaultMinutes).toString()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var days by remember { mutableStateOf(existingSchedules.mapNotNull { it.dayOfWeek }.toSet()) }
    var minuteOfDay by remember { mutableIntStateOf(existingSchedules.firstOrNull()?.minuteOfDay ?: (19 * 60)) }
    var reminder by remember { mutableStateOf(existingSchedules.firstOrNull()?.reminder ?: true) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "운동 추가" else "운동 바꾸기") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("종류", fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = {
                                if (name.isBlank() || name == kind.label) name = k.label
                                if (existing == null) minutesText = k.defaultMinutes.toString()
                                kind = k
                            },
                            label = { Text("${k.emoji} ${k.label}") },
                        )
                    }
                }
                OutlinedTextField(name, { name = it }, label = { Text("이름 (예: 학교 수영장)") }, singleLine = true)
                OutlinedTextField(minutesText, { minutesText = it.filter(Char::isDigit).take(3) }, label = { Text("시간 (분)") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Text("매주 하는 요일 (가끔 하면 비워 두고 날짜 지정)", fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DAY_NAMES.forEachIndexed { i, d ->
                        val dow = i + 1
                        FilterChip(selected = dow in days, onClick = { days = if (dow in days) days - dow else days + dow }, label = { Text(d) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("시각", modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { pickTime = true }) { Text(minuteText(minuteOfDay)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("그 시각에 알림", modifier = Modifier.weight(1f))
                    Switch(reminder, { reminder = it })
                }
                OutlinedTextField(note, { note = it }, label = { Text("메모 (선택)") })
                if (onArchive != null) {
                    TextButton(onClick = { confirmArchive = true }) { Text("이 운동 그만두기 (목록에서 빼기)", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (minutesText.toIntOrNull() ?: 0) > 0,
                onClick = { onSave(name.trim(), kind, minutesText.toInt(), note.trim().ifBlank { null }, days, minuteOfDay, reminder) },
            ) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )

    if (pickTime) TimeDialog(minuteOfDay, onDismiss = { pickTime = false }) { minuteOfDay = it; pickTime = false }
    if (confirmArchive && onArchive != null) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text("${existing?.name} 그만두기") },
            text = { Text("일정과 알림이 모두 지워져요. 지난 기록은 남아요.") },
            confirmButton = { TextButton(onClick = { confirmArchive = false; onArchive() }) { Text("그만두기") } },
            dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("취소") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(state) },
        confirmButton = { TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) { Text("확인") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneOffDialog(defaultMinute: Int, onDismiss: () -> Unit, onSave: (LocalDate, Int, Boolean) -> Unit) {
    val todayUtcMillis = LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = todayUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayUtcMillis
        },
    )
    var step by remember { mutableIntStateOf(0) }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var minute by remember { mutableIntStateOf(defaultMinute) }
    var reminder by remember { mutableStateOf(true) }

    when (step) {
        0 -> DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        step = 1
                    }
                }) { Text("다음") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
        ) { DatePicker(dateState) }
        1 -> {
            val state = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = false)
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(date?.format(oneOffFormat) ?: "") },
                text = {
                    Column {
                        TimePicker(state)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("그 시각에 알림", modifier = Modifier.weight(1f))
                            Switch(reminder, { reminder = it })
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        minute = state.hour * 60 + state.minute
                        date?.let { onSave(it, minute, reminder) }
                    }) { Text("저장") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
            )
        }
    }
}
