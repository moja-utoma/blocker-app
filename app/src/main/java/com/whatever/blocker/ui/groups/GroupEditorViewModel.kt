package com.whatever.blocker.ui.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.whatever.blocker.data.GroupRepository
import com.whatever.blocker.engine.GroupMember
import com.whatever.blocker.engine.GroupMode
import com.whatever.blocker.engine.PolicyRule
import com.whatever.blocker.engine.RuleGroup
import com.whatever.blocker.engine.TargetType
import com.whatever.blocker.util.ScheduleDays
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek

data class WindowDraft(
    val key: Long,          // stable id for the list UI
    val policyId: Long,     // 0 = not saved yet
    val daysMask: Int,
    val startMinute: Int,
    val endMinute: Int
)

data class EditorState(
    val loaded: Boolean = false,
    val name: String = "",
    val enabled: Boolean = true,
    val mode: GroupMode = GroupMode.SINGLE,
    val apps: List<String> = emptyList(),   // package names
    val reason: String = "",
    val singlePolicyId: Long = 0L,
    val windows: List<WindowDraft> = emptyList(),
    val error: String? = null,
    val finished: Boolean = false
)

class GroupEditorViewModel(
    private val repository: GroupRepository,
    private val groupId: Long   // 0 = new group
) : ViewModel() {

    private val _state = MutableStateFlow(EditorState(loaded = groupId == 0L))
    val state: StateFlow<EditorState> = _state.asStateFlow()

    /** package -> name of the other group that already owns it (those can't be picked). */
    val takenByOthers: StateFlow<Map<String, String>> = repository.observeGroups()
        .map { groups ->
            groups.filter { it.id != groupId }
                .flatMap { g -> g.members.filter { it.type == TargetType.APP }.map { it.target to g.name } }
                .toMap()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private var nextKey = 1L

    init {
        if (groupId != 0L) viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val group = repository.getGroup(groupId)
        if (group == null) {
            _state.update { it.copy(loaded = true, error = "Group not found") }
            return
        }
        val scheduled = group.mode == GroupMode.SCHEDULED
        _state.value = EditorState(
            loaded = true,
            name = group.name,
            enabled = group.enabled,
            mode = group.mode,
            apps = group.members.filter { it.type == TargetType.APP }.map { it.target },
            reason = group.policies.firstOrNull()?.hardBlockReason.orEmpty(),
            singlePolicyId = if (scheduled) 0L else group.policies.firstOrNull()?.id ?: 0L,
            windows = if (scheduled) {
                group.policies.map {
                    WindowDraft(nextKey++, it.id, it.daysBitmask ?: 0, it.startMinute ?: 0, it.endMinute ?: 0)
                }
            } else emptyList()
        )
    }

    fun setName(value: String) = _state.update { it.copy(name = value, error = null) }
    fun setReason(value: String) = _state.update { it.copy(reason = value) }

    fun setMode(mode: GroupMode) = _state.update { s ->
        val windows = if (mode == GroupMode.SCHEDULED && s.windows.isEmpty()) listOf(defaultWindow()) else s.windows
        s.copy(mode = mode, windows = windows, error = null)
    }

    /** Replaces the app list, keeping the existing order and appending new ones alphabetically. */
    fun setApps(selected: Set<String>) = _state.update { s ->
        val kept = s.apps.filter { it in selected }
        val added = (selected - s.apps.toSet()).sorted()
        s.copy(apps = kept + added, error = null)
    }

    fun removeApp(packageName: String) = _state.update { it.copy(apps = it.apps - packageName) }

    fun addWindow() = _state.update { it.copy(windows = it.windows + defaultWindow(), error = null) }
    fun removeWindow(key: Long) = _state.update { s -> s.copy(windows = s.windows.filterNot { it.key == key }) }
    fun toggleDay(key: Long, day: DayOfWeek) =
        updateWindow(key) { it.copy(daysMask = it.daysMask xor ScheduleDays.bitFor(day)) }
    fun setStart(key: Long, minute: Int) = updateWindow(key) { it.copy(startMinute = minute) }
    fun setEnd(key: Long, minute: Int) = updateWindow(key) { it.copy(endMinute = minute) }

    private fun updateWindow(key: Long, transform: (WindowDraft) -> WindowDraft) = _state.update { s ->
        s.copy(windows = s.windows.map { if (it.key == key) transform(it) else it }, error = null)
    }

    private fun defaultWindow() = WindowDraft(
        key = nextKey++,
        policyId = 0L,
        daysMask = ScheduleDays.maskOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
        ),
        startMinute = 9 * 60,
        endMinute = 17 * 60
    )

    fun save() {
        val s = _state.value
        if (s.apps.isEmpty()) {
            _state.update { it.copy(error = "Add at least one app") }
            return
        }
        val reason = s.reason.trim().ifEmpty { null }
        val policies = when (s.mode) {
            GroupMode.SINGLE -> listOf(
                PolicyRule(id = s.singlePolicyId, groupId = groupId, hardBlock = true, hardBlockReason = reason)
            )
            GroupMode.SCHEDULED -> s.windows.map {
                PolicyRule(
                    id = it.policyId,
                    groupId = groupId,
                    daysBitmask = it.daysMask,
                    startMinute = it.startMinute,
                    endMinute = it.endMinute,
                    hardBlock = true,
                    hardBlockReason = reason
                )
            }
        }
        val group = RuleGroup(
            id = groupId,
            name = s.name,
            enabled = s.enabled,
            mode = s.mode,
            members = s.apps.map { GroupMember(groupId, TargetType.APP, it) },
            policies = policies
        )
        viewModelScope.launch {
            repository.save(group).fold(
                onSuccess = { _state.update { it.copy(finished = true, error = null) } },
                onFailure = { e -> _state.update { it.copy(error = e.message ?: "Could not save") } }
            )
        }
    }

    fun delete() {
        viewModelScope.launch {
            repository.delete(groupId)
            _state.update { it.copy(finished = true) }
        }
    }
}