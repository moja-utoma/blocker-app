package com.whatever.blocker.ui.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.whatever.blocker.data.GroupRepository
import com.whatever.blocker.engine.RuleGroup
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class GroupsViewModel(private val repository: GroupRepository) : ViewModel() {

    /** null until the first Room emission. */
    val groups: StateFlow<List<RuleGroup>?> = repository.observeGroups()
        .stateIn<List<RuleGroup>?>(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Refreshed every 30 s so "blocking now" follows the schedule while the screen is open. */
    val now: StateFlow<Instant> = flow {
        while (true) {
            emit(Instant.now())
            delay(30_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Instant.now())

    fun setEnabled(groupId: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(groupId, enabled) }
    }
}