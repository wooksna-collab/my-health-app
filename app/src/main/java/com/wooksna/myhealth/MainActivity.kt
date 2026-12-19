package com.wooksna.myhealth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wooksna.myhealth.ui.coach.CoachViewModel
import com.wooksna.myhealth.ui.coach.PlanScreen
import com.wooksna.myhealth.ui.coach.SafetySettingsScreen
import com.wooksna.myhealth.ui.coach.TodayScreen
import com.wooksna.myhealth.ui.coach.WorkoutRequest
import com.wooksna.myhealth.ui.coach.WorkoutScreen
import com.wooksna.myhealth.ui.diagnostics.DiagnosticsScreen
import com.wooksna.myhealth.ui.home.HomeScreen
import com.wooksna.myhealth.ui.theme.MyHealthTheme

private sealed interface Screen {
    data object Today : Screen
    data object Plan : Screen
    data object Safety : Screen
    data object Health : Screen
    data object Diagnostics : Screen
    data class Workout(val request: WorkoutRequest) : Screen
}

class MainActivity : ComponentActivity() {
    private var screen by mutableStateOf<Screen>(Screen.Today)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyHealthTheme {
                val coachVm: CoachViewModel = viewModel()
                when (val s = screen) {
                    Screen.Today -> TodayScreen(
                        vm = coachVm,
                        onStartWorkout = { screen = Screen.Workout(it) },
                        onOpenPlan = { screen = Screen.Plan },
                        onOpenSafety = { screen = Screen.Safety },
                        onOpenHealth = { screen = Screen.Health },
                    )
                    Screen.Plan -> PlanScreen(coachVm, onBack = { screen = Screen.Today })
                    Screen.Safety -> SafetySettingsScreen(coachVm, onBack = { screen = Screen.Today })
                    Screen.Health -> {
                        BackHandler { screen = Screen.Today }
                        HomeScreen(onOpenDiagnostics = { screen = Screen.Diagnostics })
                    }
                    Screen.Diagnostics -> DiagnosticsScreen(onBack = { screen = Screen.Health })
                    is Screen.Workout -> WorkoutScreen(
                        routine = s.request.routine,
                        activityId = s.request.activity?.id,
                        activityName = s.request.activity?.name ?: s.request.kind.label,
                        kind = s.request.kind,
                        note = s.request.activity?.note,
                        onClose = { screen = Screen.Today },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // 알림을 눌러 들어오면 오늘 운동 화면으로 (운동 중이면 그대로 둔다)
        if (intent.getBooleanExtra(EXTRA_OPEN_TODAY, false) && screen !is Screen.Workout) screen = Screen.Today
    }

    companion object {
        const val EXTRA_OPEN_TODAY = "open_today"
    }
}
