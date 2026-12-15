package com.whatever.blocker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.whatever.blocker.BlockerApplication
import com.whatever.blocker.data.DebugSeeder
import kotlinx.coroutines.launch

@Composable
fun DebugRulesPanel(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as BlockerApplication).container }
    val scope = rememberCoroutineScope()

    // Survives navigating to other screens and back
    var packageName by rememberSaveable { mutableStateOf("") }

    // What the blocking engine is really using right now
    val engineState by container.engineState.collectAsState()
    val targets = engineState?.groups.orEmpty()
        .flatMap { group -> group.members.map { it.target } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Debug: test hard block", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = packageName,
            onValueChange = { packageName = it },
            label = { Text("Package name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = packageName.isNotBlank(),
                onClick = {
                    scope.launch {
                        DebugSeeder.seedAlwaysBlock(container.database.blockerDao(), packageName)
                    }
                }
            ) { Text("Block always") }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        DebugSeeder.clearAll(container.database.blockerDao())
                    }
                }
            ) { Text("Clear rules") }
        }
        Text(
            text = when {
                engineState == null -> "Loading rules…"
                targets.isEmpty() -> "No rules active"
                else -> "Blocked now: " + targets.joinToString()
            },
            style = MaterialTheme.typography.bodySmall
        )
    }
}