package com.wooksna.myhealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wooksna.myhealth.ui.home.HomeScreen
import com.wooksna.myhealth.ui.theme.MyHealthTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyHealthTheme {
                HomeScreen()
            }
        }
    }
}
