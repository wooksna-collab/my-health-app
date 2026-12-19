package com.wooksna.myhealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.wooksna.myhealth.ui.diagnostics.DiagnosticsScreen
import com.wooksna.myhealth.ui.home.HomeScreen
import com.wooksna.myhealth.ui.theme.MyHealthTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyHealthTheme {
                var showDiagnostics by rememberSaveable { mutableStateOf(false) }
                if (showDiagnostics) {
                    DiagnosticsScreen(onBack = { showDiagnostics = false })
                } else {
                    HomeScreen(onOpenDiagnostics = { showDiagnostics = true })
                }
            }
        }
    }
}
