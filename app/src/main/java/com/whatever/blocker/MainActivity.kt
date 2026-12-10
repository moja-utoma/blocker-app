package com.whatever.blocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.whatever.blocker.ui.screens.HealthAndDebugScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as BlockerApplication).container

        setContent {
            MaterialTheme {
                HealthAndDebugScreen(
                    serviceStateHolder = container.serviceStateHolder,
                    foregroundAppDetector = container.foregroundAppDetector
                )
            }
        }
    }
}