package com.whatever.blocker.engine

data class EngineState(
    val groups: List<RuleGroup>,
    val pauses: List<ActivePause>,
    val usageByGroup: Map<Long, GroupUsage>,
    val passesByGroup: Map<Long, ActivePass>,
    val selfProtectedPackages: Set<String>
)
