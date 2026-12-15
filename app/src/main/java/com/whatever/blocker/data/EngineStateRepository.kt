package com.whatever.blocker.data

import com.whatever.blocker.data.EngineMappers.buildGroups
import com.whatever.blocker.data.EngineMappers.buildPasses
import com.whatever.blocker.data.EngineMappers.toEngine
import com.whatever.blocker.engine.EngineState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock

class EngineStateRepository(
    private val dao: BlockerDao,
    private val selfProtectedPackages: Set<String>,
    private val clock: Clock = Clock.systemUTC()
) {
    // The nowMs in the pause/pass queries is fixed at subscription; that's fine because the
    // engine re-checks expiry against its own `now` on every evaluation.
    val state: Flow<EngineState> = combine(
        combine(
            dao.observeGroups(),
            dao.observeMembers(),
            dao.observePolicies(),
            dao.observeMindfulnessConfigs()
        ) { g, m, p, c -> buildGroups(g, m, p, c) },
        dao.observeActivePauses(clock.millis()),
        dao.observeUsageRecords(),
        dao.observeActivePasses(clock.millis())
    ) { groups, pauses, usage, passes ->
        EngineState(
            groups = groups,
            pauses = pauses.map { it.toEngine() },
            usageByGroup = usage.associate { it.groupId to it.toEngine() },
            passesByGroup = buildPasses(passes),
            selfProtectedPackages = selfProtectedPackages
        )
    }
}