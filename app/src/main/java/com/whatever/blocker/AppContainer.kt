package com.whatever.blocker

import android.content.Context
import com.whatever.blocker.data.BlockerDatabase
import com.whatever.blocker.data.GlobalPreferencesRepository
import com.whatever.blocker.engine.RuleEvaluationEngine
import com.whatever.blocker.service.ForegroundAppDetector
import com.whatever.blocker.service.ServiceStateHolder
import com.whatever.blocker.data.EngineStateRepository
import com.whatever.blocker.engine.EngineState
import com.whatever.blocker.util.SelfProtection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.ZoneId

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val serviceStateHolder = ServiceStateHolder()

    val foregroundAppDetector = ForegroundAppDetector(
        context = appContext,
        scope = applicationScope,
        debounceMs = 150L
    )

    val database: BlockerDatabase by lazy { BlockerDatabase.create(appContext) }
    val globalPreferences = GlobalPreferencesRepository(appContext)
    val ruleEngine = RuleEvaluationEngine(ZoneId.systemDefault())
    val engineStateRepository by lazy {
        EngineStateRepository(
            dao = database.blockerDao(),
            selfProtectedPackages = SelfProtection.compute(appContext)
        )
    }
    val engineState: StateFlow<EngineState?> by lazy {
        engineStateRepository.state.stateIn<EngineState?>(
            applicationScope,
            SharingStarted.Eagerly,
            null
        )
    }
}