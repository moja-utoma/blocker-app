package com.whatever.blocker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.whatever.blocker.BuildConfig
import com.whatever.blocker.service.ForegroundAppDetector
import com.whatever.blocker.service.ForegroundEvent
import com.whatever.blocker.service.ServiceState
import com.whatever.blocker.service.ServiceStateHolder
import com.whatever.blocker.util.DeviceHealthStatus
import com.whatever.blocker.util.HealthStatusChecker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthAndDebugScreen(
    serviceStateHolder: ServiceStateHolder,
    foregroundAppDetector: ForegroundAppDetector,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val serviceState by serviceStateHolder.state.collectAsState()
    val currentForeground by foregroundAppDetector.currentForeground.collectAsState()
    val debugLog by foregroundAppDetector.debugLog.collectAsState()

    var healthStatus by remember { mutableStateOf(HealthStatusChecker.check(context)) }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Re-check system settings whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                healthStatus = HealthStatusChecker.check(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val showDebugTab = BuildConfig.DEBUG

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Service Health & Setup") },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showDebugTab) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Health & Permissions") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Debug Log (${debugLog.size})") }
                    )
                }
            }

            if (selectedTab == 0 || !showDebugTab) {
                HealthTabContent(
                    serviceState = serviceState,
                    healthStatus = healthStatus,
                    currentForeground = currentForeground,
                    onOpenAccessibilitySettings = {
                        context.startActivity(HealthStatusChecker.accessibilitySettingsIntent())
                    },
                    onOpenAppInfo = {
                        context.startActivity(HealthStatusChecker.appDetailsSettingsIntent(context))
                    },
                    onOpenBatterySettings = {
                        context.startActivity(HealthStatusChecker.batteryOptimizationIntent(context))
                    },
                    onOpenOverlaySettings = {
                        context.startActivity(HealthStatusChecker.overlaySettingsIntent(context))
                    }
                )
            } else {
                DebugLogTabContent(
                    events = debugLog,
                    onClear = { foregroundAppDetector.clearDebugLog() }
                )
            }
        }
    }
}

@Composable
private fun HealthTabContent(
    serviceState: ServiceState,
    healthStatus: DeviceHealthStatus,
    currentForeground: ForegroundEvent?,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit
) {
    val isConnected = serviceState is ServiceState.Connected

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Service Status Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isConnected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isConnected) "Accessibility Service: Connected" else "Accessibility Service: Disconnected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            isConnected -> "Active and monitoring foreground window changes."
                            healthStatus.isAccessibilityEnabledInSettings ->
                                "Enabled in Settings, but process is not bound (may have crashed or been force-stopped). Toggle off and back on in Accessibility settings."
                            else -> "Required to detect foreground apps, inspect browser URLs, and display blocking overlays."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onOpenAccessibilitySettings) {
                        Text(if (isConnected) "Manage in Accessibility Settings" else "Enable Accessibility Service")
                    }
                }
            }
        }

        // 2. Android 13+ Restricted Settings Callout
        if (healthStatus.isAndroid13OrAbove && !isConnected) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Sideloaded APK? (Android 13+ Restricted Settings)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "If the Accessibility toggle is greyed out with \"Restricted setting\":\n" +
                                    "1. Tap Open App Info below.\n" +
                                    "2. Tap the top-right ⋮ menu → Allow restricted settings.\n" +
                                    "3. Return to Accessibility Settings and enable the service.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onOpenAppInfo) {
                            Text("Open App Info")
                        }
                    }
                }
            }
        }

        // 3. Battery / Unrestricted Background Status
        item {
            StatusRowCard(
                title = "Unrestricted Background Execution",
                statusText = if (healthStatus.isBatteryOptimizationIgnored) "Unrestricted" else "Optimized (May be killed)",
                isHealthy = healthStatus.isBatteryOptimizationIgnored,
                description = "Prevents Android from killing the accessibility service or resetting active lockouts in the background.",
                actionLabel = if (healthStatus.isBatteryOptimizationIgnored) null else "Allow Unrestricted",
                onAction = onOpenBatterySettings
            )
        }

        // 4. Overlay Permission Status (Informational — TYPE_ACCESSIBILITY_OVERLAY needs no extra permission)
//        item {
//            StatusRowCard(
//                title = "Overlay Capability",
//                statusText = if (isConnected) {
//                    "Ready (Accessibility Overlay)"
//                } else if (healthStatus.isOverlayPermissionGranted) {
//                    "Standard Overlay Granted"
//                } else {
//                    "Uses Accessibility Overlay once enabled"
//                },
//                isHealthy = isConnected || healthStatus.isOverlayPermissionGranted,
//                description = "Blocking gates render via TYPE_ACCESSIBILITY_OVERLAY automatically when the Accessibility Service is connected.",
//                actionLabel = if (healthStatus.isOverlayPermissionGranted) null else "Optional: Grant Display Over Apps",
//                onAction = onOpenOverlaySettings
//            )
//        }

        // 5. Quick Live Readout
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Last Detected Foreground App",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentForeground?.packageName ?: "None yet (switch to another app to test)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace
                    )
                    if (currentForeground?.className != null) {
                        Text(
                            text = currentForeground.className,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRowCard(
    title: String,
    statusText: String,
    isHealthy: Boolean,
    description: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isHealthy) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun DebugLogTabContent(
    events: List<ForegroundEvent>,
    onClear: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live Foreground Events (IME & SystemUI filtered)",
                style = MaterialTheme.typography.labelMedium
            )
            TextButton(onClick = onClear) {
                Text("Clear")
            }
        }
        HorizontalDivider()

        if (events.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No foreground events recorded yet.\nEnable the service and switch between apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(events, key = { "${it.timestamp}-${it.packageName}-${it.className}" }) { event ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${formatter.format(Date(event.timestamp))}  ${event.packageName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                        if (event.className != null) {
                            Text(
                                text = "  └ ${event.className}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}