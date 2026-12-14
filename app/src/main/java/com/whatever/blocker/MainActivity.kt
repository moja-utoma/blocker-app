package com.whatever.blocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.whatever.blocker.ui.navigation.BlockerRoot
import com.whatever.blocker.ui.theme.BlockerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as BlockerApplication).container

        setContent {
            BlockerTheme {
                BlockerRoot(
                    serviceStateHolder = container.serviceStateHolder,
                    foregroundAppDetector = container.foregroundAppDetector,
                )
            }
        }
    }
}
