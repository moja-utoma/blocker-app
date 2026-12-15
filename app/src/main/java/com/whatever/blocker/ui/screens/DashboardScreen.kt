package com.whatever.blocker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.whatever.blocker.AppContainer
import com.whatever.blocker.engine.activeBlocks
import com.whatever.blocker.service.ServiceState
import com.whatever.blocker.ui.groups.GroupsViewModel
import com.whatever.blocker.ui.groups.appsSummary
import com.whatever.blocker.util.ScheduleFormat
import java.time.ZoneId

@Composable
fun DashboardScreen(
    container: AppContainer,
    onOpenPermissions: () -> Unit,
    onOpenGroups: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: GroupsViewModel = viewModel(
        factory = viewModelFactory { initializer { GroupsViewModel(container.groupRepository) } }
    )
    val groups by viewModel.groups.collectAsState()
    val now by viewModel.now.collectAsState()
    val serviceState by container.serviceStateHolder.state.collectAsState()
    val connected = serviceState is ServiceState.Connected
    val active = groups.orEmpty().activeBlocks(now, ZoneId.systemDefault())

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (connected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (connected) "Blocking is running" else "Blocking is OFF",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!connected) {
                        Text("The accessibility service is not connected, so nothing is being blocked.")
                    }
                    Button(onClick = onOpenPermissions) {
                        Text(if (connected) "Permissions & service" else "Fix now")
                    }
                }
            }
        }

        item { Text("Blocking right now", style = MaterialTheme.typography.titleMedium) }

        if (active.isEmpty()) {
            item { Text("Nothing is blocked at the moment.", style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(active, key = { it.group.id }) { block ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(block.group.name, style = MaterialTheme.typography.titleSmall)
                        Text(appsSummary(block.group, container), style = MaterialTheme.typography.bodyMedium)
                        val end = block.policy.endMinute
                        Text(
                            text = if (end == null) "Always" else "Until ${ScheduleFormat.minute(end)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { OutlinedButton(onClick = onOpenGroups) { Text("Manage groups") } }
    }
}