package com.whatever.blocker

import android.content.Context
import java.time.Clock

/**
 * Manual dependency container. Grows as phases land:
 * Phase 1: ServiceStateHolder
 * Phase 2: Room database, DAOs, repositories, RuleEvaluationEngine
 * Phase 4b: PauseManager, etc.
 */
class AppContainer(val appContext: Context) {

    /** Single injectable clock; tests substitute a fixed one. */
    val clock: Clock = Clock.systemDefaultZone()
}