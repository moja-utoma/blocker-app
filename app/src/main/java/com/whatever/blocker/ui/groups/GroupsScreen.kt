package com.whatever.blocker.ui.groups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.whatever.blocker.AppContainer
import com.whatever.blocker.engine.GroupMode
import com.whatever.blocker.engine.RuleGroup
import com.whatever.blocker.engine.activeBlocks
import com.whatever.blocker.util.ScheduleFormat
import java.time.ZoneId

@Composable
fun GroupsScreen(
    container: AppContainer,
    onNewGroup: () -> Unit,
    onEditGroup: (Long) -> Unit
) {
    val viewModel: GroupsViewModel = viewModel(
        factory = viewModelFactory { initializer { GroupsViewModel(container.groupRepository) } }
    )
    val groups by viewModel.groups.collectAsState()
    val now by viewModel.now.collectAsState()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onNewGroup) {
                Icon(Icons.Filled.Add, contentDescription = "New group")
            }
        }
    ) { padding ->
        val list = groups
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No groups yet. Tap + to block some apps.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> {
                val activeIds = list.activeBlocks(now, ZoneId.systemDefault()).map { it.group.id }.toSet()
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.id }) { group ->
                        GroupCard(
                            group = group,
                            container = container,
                            status = when {
                                !group.enabled -> "Disabled"
                                group.id in activeIds -> "Blocking now"
                                else -> "Not active right now"
                            },
                            onClick = { onEditGroup(group.id) },
                            onToggle = { viewModel.setEnabled(group.id, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupCard(
    group: RuleGroup,
    container: AppContainer,
    status: String,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(group.name, style = MaterialTheme.typography.titleMedium)
                Text(appsSummary(group, container), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = if (group.mode == GroupMode.SINGLE) {
                        "Always blocked"
                    } else {
                        group.policies.joinToString("; ") { ScheduleFormat.window(it) }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    status,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (status == "Blocking now") MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = group.enabled, onCheckedChange = onToggle)
        }
    }
}

internal fun appsSummary(group: RuleGroup, container: AppContainer): String {
    val labels = group.members.map { container.installedApps.labelOf(it.target) }
    val shown = labels.take(3).joinToString(", ")
    return if (labels.size > 3) "$shown +${labels.size - 3}" else shown
}