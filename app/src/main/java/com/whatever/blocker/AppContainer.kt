package com.whatever.blocker

import android.content.Context
import com.whatever.blocker.service.ForegroundAppDetector
import com.whatever.blocker.service.ServiceStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val serviceStateHolder = ServiceStateHolder()

    val foregroundAppDetector = ForegroundAppDetector(
        context = appContext,
        scope = applicationScope,
        debounceMs = 150L
    )
}