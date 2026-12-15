package com.whatever.blocker.ui.groups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.whatever.blocker.AppContainer
import com.whatever.blocker.engine.GroupMode
import com.whatever.blocker.util.ScheduleDays
import com.whatever.blocker.util.ScheduleFormat
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupEditorScreen(
    container: AppContainer,
    groupId: Long,
    onClose: () -> Unit
) {
    val viewModel: GroupEditorViewModel = viewModel(
        key = "group-editor-$groupId",
        factory = viewModelFactory {
            initializer { GroupEditorViewModel(container.groupRepository, groupId) }
        }
    )
    val state by viewModel.state.collectAsState()
    val taken by viewModel.takenByOthers.collectAsState()
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.finished) { if (state.finished) onClose() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (groupId == 0L) "New group" else "Edit group") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (groupId != 0L) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete group")
                        }
                    }
                    TextButton(onClick = viewModel::save) { Text("Save") }
                }
            )
        }
    ) { padding ->
        if (!state.loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::setName,
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("When to block", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.mode == GroupMode.SINGLE,
                            onClick = { viewModel.setMode(GroupMode.SINGLE) },
                            label = { Text("Always") }
                        )
                        FilterChip(
                            selected = state.mode == GroupMode.SCHEDULED,
                            onClick = { viewModel.setMode(GroupMode.SCHEDULED) },
                            label = { Text("On a schedule") }
                        )
                    }
                }
            }

            item { Text("Apps in this group", style = MaterialTheme.typography.titleSmall) }
            items(state.apps, key = { it }) { pkg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(container.installedApps.labelOf(pkg), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            pkg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.removeApp(pkg) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove $pkg")
                    }
                }
            }
            item {
                OutlinedButton(onClick = { showPicker = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("  Add apps")
                }
            }

            item {
                OutlinedTextField(
                    value = state.reason,
                    onValueChange = viewModel::setReason,
                    label = { Text("Message shown when blocked (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.mode == GroupMode.SCHEDULED) {
                item { Text("Blocked during", style = MaterialTheme.typography.titleSmall) }
                items(state.windows, key = { it.key }) { window ->
                    WindowCard(
                        window = window,
                        onToggleDay = { viewModel.toggleDay(window.key, it) },
                        onStart = { viewModel.setStart(window.key, it) },
                        onEnd = { viewModel.setEnd(window.key, it) },
                        onRemove = { viewModel.removeWindow(window.key) }
                    )
                }
                item {
                    OutlinedButton(onClick = viewModel::addWindow) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("  Add time window")
                    }
                }
            }

            state.error?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (showPicker) {
        AppPickerDialog(
            installedApps = container.installedApps,
            initialSelection = state.apps.toSet(),
            takenByOthers = taken,
            onDismiss = { showPicker = false },
            onDone = {
                viewModel.setApps(it)
                showPicker = false
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete group?") },
            text = { Text("Its rules stop applying immediately.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

private enum class TimeTarget { START, END }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WindowCard(
    window: WindowDraft,
    onToggleDay: (DayOfWeek) -> Unit,
    onStart: (Int) -> Unit,
    onEnd: (Int) -> Unit,
    onRemove: () -> Unit
) {
    var picking by remember { mutableStateOf<TimeTarget?>(null) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayOfWeek.values().forEach { day ->
                        FilterChip(
                            selected = ScheduleDays.contains(window.daysMask, day),
                            onClick = { onToggleDay(day) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) }
                        )
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove window")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { picking = TimeTarget.START }) {
                    Text("From ${ScheduleFormat.minute(window.startMinute)}")
                }
                OutlinedButton(onClick = { picking = TimeTarget.END }) {
                    Text("To ${ScheduleFormat.minute(window.endMinute)}")
                }
            }
            if (window.startMinute > window.endMinute) {
                Text(
                    "Ends the next day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    picking?.let { target ->
        TimeDialog(
            initialMinute = if (target == TimeTarget.START) window.startMinute else window.endMinute,
            onDismiss = { picking = null },
            onConfirm = { minute ->
                if (target == TimeTarget.START) onStart(minute) else onEnd(minute)
                picking = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = initialMinute / 60,
        initialMinute = initialMinute % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(timeState.hour * 60 + timeState.minute) }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = { TimePicker(state = timeState) }
    )
}