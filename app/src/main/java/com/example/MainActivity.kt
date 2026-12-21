package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.alerts.PrivacyAlertNotifier
import com.example.data.model.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.BrokerDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RemovalsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.TraceGuardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openAlertsOnLaunch = intent?.getStringExtra(PrivacyAlertNotifier.EXTRA_OPEN_TAB) == PrivacyAlertNotifier.TAB_ALERTS
        setContent {
            TraceGuardTheme(darkTheme = true) {
                TraceGuardRoot(openAlertsOnLaunch = openAlertsOnLaunch)
            }
        }
    }
}

private data class NavTab(
    val dest: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val mainTabs = listOf(
    NavTab(AppDestination.Dashboard, "Shield", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_shield"),
    NavTab(AppDestination.Vault, "Vault", Icons.Filled.VpnKey, Icons.Outlined.VpnKey, "nav_vault"),
    NavTab(AppDestination.Removals, "Removals", Icons.Filled.AutoDelete, Icons.Outlined.AutoDelete, "nav_removals"),
    NavTab(AppDestination.Alerts, "Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications, "nav_alerts")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TraceGuardRoot(
    openAlertsOnLaunch: Boolean,
    viewModel: MainViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val revealedIds by viewModel.revealedIds.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openAlertsOnLaunch) {
        if (openAlertsOnLaunch) {
            viewModel.navigateTo(AppDestination.Alerts)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val currentDest = state.destination
    if (currentDest is AppDestination.BrokerDetail) {
        val broker = state.brokers.find { it.id == currentDest.brokerId }
        if (broker != null) {
            BrokerDetailScreen(
                broker = broker,
                identifiers = state.identifiers,
                onBack = { viewModel.navigateBackFromDetail() },
                onProbe = { viewModel.probeBroker(it) },
                onUpdateStatus = { b, status -> viewModel.updateBrokerStatus(b, status) },
                onToggleQueue = { b, enqueue -> viewModel.toggleQueueBroker(b, enqueue) },
                onToggleStep = { b, idx -> viewModel.toggleBrokerStep(b, idx) },
                onDeleteCustom = { viewModel.deleteCustomSite(it) },
                onGenerateLetter = { viewModel.generateOptOutLetter(it) }
            )
            return
        } else {
            LaunchedEffect(Unit) { viewModel.navigateBackFromDetail() }
        }
    }

    val topTitle = when (currentDest) {
        AppDestination.Dashboard -> "TraceGuard"
        AppDestination.Vault -> "Privacy Vault"
        AppDestination.Removals -> "Removal Queue"
        AppDestination.Alerts -> "Monitor & Alerts"
        is AppDestination.BrokerDetail -> "Details"
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                mainTabs.forEach { tab ->
                    val selected = currentDest == tab.dest
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.navigateTo(tab.dest) },
                        modifier = Modifier.testTag(tab.tag),
                        icon = {
                            val badgeCount = if (tab.dest == AppDestination.Alerts) state.unreadAlertCount else 0
                            if (badgeCount > 0) {
                                BadgedBox(badge = { Badge { Text("$badgeCount") } }) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = currentDest, label = "tabCrossfade") { dest ->
                when (dest) {
                    AppDestination.Dashboard -> DashboardScreen(
                        state = state,
                        onScanNow = { viewModel.runFullScan() },
                        onRunQueue = { viewModel.runRemovalQueue() },
                        onQueueHighRisk = { viewModel.queueAllHighRisk() },
                        onNavigate = { viewModel.navigateTo(it) }
                    )
                    AppDestination.Vault -> VaultScreen(
                        identifiers = state.identifiers,
                        revealedIds = revealedIds,
                        onToggleReveal = { viewModel.toggleReveal(it) },
                        onAddIdentifier = { type, value, label, done ->
                            viewModel.addIdentifier(type, value, label, done)
                        },
                        onScanEmail = { viewModel.scanIdentifier(it) },
                        onDeleteIdentifier = { viewModel.deleteIdentifier(it) }
                    )
                    AppDestination.Removals -> RemovalsScreen(
                        brokers = state.brokers,
                        queueProgress = state.queueProgress,
                        onOpenBroker = { viewModel.navigateTo(AppDestination.BrokerDetail(it)) },
                        onToggleQueue = { broker, enqueue -> viewModel.toggleQueueBroker(broker, enqueue) },
                        onQueueAll = { viewModel.queueAllHighRisk() },
                        onRunQueue = { viewModel.runRemovalQueue() },
                        onAddCustomSite = { name, url, email, risk, notes, done ->
                            viewModel.addCustomSite(name, url, email, risk, notes, done)
                        }
                    )
                    AppDestination.Alerts -> AlertsScreen(
                        alerts = state.alerts,
                        settings = state.settings,
                        onOpenBroker = { viewModel.navigateTo(AppDestination.BrokerDetail(it)) },
                        onResolveAlert = { viewModel.resolveAlert(it) },
                        onDeleteAlert = { viewModel.deleteAlert(it) },
                        onMarkAllRead = { viewModel.markAllAlertsRead() },
                        onEmailDispatched = { viewModel.markAlertEmailDispatched(it) },
                        onSendTestAlert = { viewModel.sendTestAlert() },
                        onUpdatePushAlerts = { viewModel.updatePushAlerts(it) },
                        onUpdateEmailAlerts = { viewModel.updateEmailAlerts(it) },
                        onUpdateSsnCardPriority = { viewModel.updateSsnCardPriority(it) },
                        onUpdateAutoQueue = { viewModel.updateAutoQueue(it) },
                        onUpdateRealTimeMonitor = { viewModel.updateRealTimeMonitor(it) },
                        onUpdateAlertEmail = { viewModel.updateAlertEmail(it) },
                        onUpdateRequesterName = { viewModel.updateRequesterName(it) },
                        onUpdateInterval = { viewModel.updateMonitorInterval(it) },
                        onUpdateLegalFramework = { viewModel.updateLegalFramework(it) },
                        onWipeAllData = { viewModel.wipeAllData() }
                    )
                    is AppDestination.BrokerDetail -> Unit
                }
            }
        }
    }
}
