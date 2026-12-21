package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.alerts.PrivacyAlertNotifier
import com.example.data.local.MonitorSettings
import com.example.data.local.PrivacyAlert
import com.example.data.model.AlertSeverity
import com.example.data.model.LegalFramework
import com.example.data.model.MonitorInterval
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.semantic
import com.example.ui.util.Formatters

private enum class AlertFilter(val label: String) {
    ALL("All"),
    CRITICAL("Critical"),
    ACTION("Action Needed"),
    RESOLVED("Resolved")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    alerts: List<PrivacyAlert>,
    settings: MonitorSettings,
    onOpenBroker: (Long) -> Unit,
    onResolveAlert: (Long) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onEmailDispatched: (PrivacyAlert) -> Unit,
    onSendTestAlert: () -> Unit,
    onUpdatePushAlerts: (Boolean) -> Unit,
    onUpdateEmailAlerts: (Boolean) -> Unit,
    onUpdateSsnCardPriority: (Boolean) -> Unit,
    onUpdateAutoQueue: (Boolean) -> Unit,
    onUpdateRealTimeMonitor: (Boolean) -> Unit,
    onUpdateAlertEmail: (String) -> Unit,
    onUpdateRequesterName: (String) -> Unit,
    onUpdateInterval: (MonitorInterval) -> Unit,
    onUpdateLegalFramework: (LegalFramework) -> Unit,
    onWipeAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = MaterialTheme.semantic
    var filter by remember { mutableStateOf(AlertFilter.ALL) }
    var showSettings by remember { mutableStateOf(false) }
    var hasNotifPerm by remember {
        mutableStateOf(PrivacyAlertNotifier.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        onUpdatePushAlerts(granted)
    }

    val filtered = remember(alerts, filter) {
        alerts.filter { alert ->
            when (filter) {
                AlertFilter.ALL -> !alert.isResolved
                AlertFilter.CRITICAL -> !alert.isResolved && alert.alertSeverity() in listOf(AlertSeverity.CRITICAL, AlertSeverity.HIGH)
                AlertFilter.ACTION -> !alert.isResolved && alert.alertSeverity() == AlertSeverity.ACTION_REQUIRED
                AlertFilter.RESOLVED -> alert.isResolved
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Real-Time Alert Status & Controls Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        MaterialTheme.shapes.large
                    ),
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (settings.pushAlertsEnabled && hasNotifPerm) {
                                    Icons.Filled.NotificationsActive
                                } else Icons.Filled.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Real-Time Alerts",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("alerts_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Alert & monitor settings")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = if (settings.pushAlertsEnabled && hasNotifPerm) "PUSH READY" else "ENABLE PUSH",
                            containerColor = if (settings.pushAlertsEnabled && hasNotifPerm) semantic.protectedContainer else semantic.warningContainer,
                            contentColor = if (settings.pushAlertsEnabled && hasNotifPerm) semantic.protected else semantic.warning
                        )
                        StatusPill(
                            label = settings.monitorInterval.label.uppercase(),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (settings.alertEmail.isNotBlank()) {
                            "Instant email digest target: ${settings.alertEmail} • SSN/Card breach correlation ${if (settings.ssnCardPriorityAlerts) "ON" else "OFF"}."
                        } else {
                            "Set an alert email in Settings to dispatch instant structured breach digests."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("alerts_enable_push_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text("Enable Push")
                            }
                        } else {
                            Button(
                                onClick = onSendTestAlert,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("alerts_test_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text("Test Alert")
                            }
                        }
                        OutlinedButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("alerts_mark_read_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Read")
                        }
                    }
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AlertFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Shield,
                    title = if (filter == AlertFilter.RESOLVED) "No Resolved Alerts" else "All Clear",
                    description = "TraceGuard continuously correlates newly discovered breaches and sketchy site checks against your Vault. No alerts match this filter right now."
                )
            }
        } else {
            items(filtered, key = { it.id }) { alert ->
                AlertItemCard(
                    alert = alert,
                    recipientEmail = settings.alertEmail,
                    onOpenBroker = { alert.linkedBrokerId?.let(onOpenBroker) },
                    onEmailAlert = {
                        val intent = PrivacyAlertNotifier.buildEmailAlertIntent(alert, settings.alertEmail)
                        Formatters.launchIntentSafely(context, intent, "No email app found.")
                        onEmailDispatched(alert)
                    },
                    onResolve = { onResolveAlert(alert.id) },
                    onDelete = { onDeleteAlert(alert.id) }
                )
            }
        }
    }

    if (showSettings) {
        MonitorSettingsSheet(
            settings = settings,
            hasNotificationPermission = hasNotifPerm,
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onDismiss = { showSettings = false },
            onUpdatePushAlerts = onUpdatePushAlerts,
            onUpdateEmailAlerts = onUpdateEmailAlerts,
            onUpdateSsnCardPriority = onUpdateSsnCardPriority,
            onUpdateAutoQueue = onUpdateAutoQueue,
            onUpdateRealTimeMonitor = onUpdateRealTimeMonitor,
            onUpdateAlertEmail = onUpdateAlertEmail,
            onUpdateRequesterName = onUpdateRequesterName,
            onUpdateInterval = onUpdateInterval,
            onUpdateLegalFramework = onUpdateLegalFramework,
            onWipeAllData = {
                onWipeAllData()
                showSettings = false
            }
        )
    }
}

@Composable
private fun AlertItemCard(
    alert: PrivacyAlert,
    recipientEmail: String,
    onOpenBroker: () -> Unit,
    onEmailAlert: () -> Unit,
    onResolve: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = MaterialTheme.semantic
    val sev = alert.alertSeverity()
    val (accent, container) = when (sev) {
        AlertSeverity.CRITICAL -> semantic.danger to semantic.dangerContainer
        AlertSeverity.HIGH -> semantic.warning to semantic.warningContainer
        AlertSeverity.ACTION_REQUIRED -> semantic.info to semantic.infoContainer
        AlertSeverity.INFO -> semantic.protected to semantic.protectedContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (!alert.isResolved && sev == AlertSeverity.CRITICAL) accent.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.large
            ),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = sev.label.uppercase(),
                    containerColor = container,
                    contentColor = accent,
                    leadingIcon = if (sev == AlertSeverity.CRITICAL) Icons.Filled.WarningAmber else null
                )
                Text(
                    text = Formatters.relativeTime(alert.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = alert.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (alert.recommendedAction.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Action: ${alert.recommendedAction}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append(alert.source)
                        if (alert.pushSent) append(" • Push Sent")
                        if (alert.emailDispatched) append(" • Email Opened")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete alert",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEmailAlert,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (recipientEmail.isNotBlank()) "Email Alert" else "Share Digest")
                }
                if (alert.linkedBrokerId != null) {
                    Button(
                        onClick = onOpenBroker,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text("View Broker")
                    }
                } else if (!alert.isResolved) {
                    Button(
                        onClick = onResolve,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Resolve")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonitorSettingsSheet(
    settings: MonitorSettings,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onDismiss: () -> Unit,
    onUpdatePushAlerts: (Boolean) -> Unit,
    onUpdateEmailAlerts: (Boolean) -> Unit,
    onUpdateSsnCardPriority: (Boolean) -> Unit,
    onUpdateAutoQueue: (Boolean) -> Unit,
    onUpdateRealTimeMonitor: (Boolean) -> Unit,
    onUpdateAlertEmail: (String) -> Unit,
    onUpdateRequesterName: (String) -> Unit,
    onUpdateInterval: (MonitorInterval) -> Unit,
    onUpdateLegalFramework: (LegalFramework) -> Unit,
    onWipeAllData: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var emailDraft by remember(settings.alertEmail) { mutableStateOf(settings.alertEmail) }
    var nameDraft by remember(settings.requesterName) { mutableStateOf(settings.requesterName) }
    var confirmWipe by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Monitor & Alert Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = emailDraft,
                onValueChange = {
                    emailDraft = it
                    onUpdateAlertEmail(it)
                },
                label = { Text("Alert notification email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nameDraft,
                onValueChange = {
                    nameDraft = it
                    onUpdateRequesterName(it)
                },
                label = { Text("Your name (for CCPA/GDPR letters)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SettingSwitchRow(
                title = "Push Notifications",
                subtitle = if (hasNotificationPermission) "Instant alerts in Android notification shade" else "Tap to grant notification permission",
                checked = settings.pushAlertsEnabled && hasNotificationPermission,
                onCheckedChange = { checked ->
                    if (checked && !hasNotificationPermission) onRequestNotificationPermission()
                    else onUpdatePushAlerts(checked)
                }
            )
            SettingSwitchRow(
                title = "SSN & Card Priority Correlation",
                subtitle = "Elevate breaches reporting SSN or financial data to Critical alerts",
                checked = settings.ssnCardPriorityAlerts,
                onCheckedChange = onUpdateSsnCardPriority
            )
            SettingSwitchRow(
                title = "Email Alert Digest Prompts",
                subtitle = "Enable one-tap structured email dispatch on exposure alerts",
                checked = settings.emailAlertsEnabled,
                onCheckedChange = onUpdateEmailAlerts
            )
            SettingSwitchRow(
                title = "Auto-Queue Exposed Brokers",
                subtitle = "Automatically add top-risk brokers when exposures are detected",
                checked = settings.autoQueueNewExposures,
                onCheckedChange = onUpdateAutoQueue
            )
            SettingSwitchRow(
                title = "Live Monitoring Status",
                subtitle = "Run background breach checks on the schedule below",
                checked = settings.realTimeMonitorActive,
                onCheckedChange = onUpdateRealTimeMonitor
            )

            Text("Background Scan Schedule", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MonitorInterval.entries.forEach { interval ->
                    FilterChip(
                        selected = settings.monitorInterval == interval,
                        onClick = { onUpdateInterval(interval) },
                        label = { Text(interval.label) }
                    )
                }
            }

            Text("Default Removal Law Template", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegalFramework.entries.forEach { fw ->
                    FilterChip(
                        selected = settings.legalFramework == fw,
                        onClick = { onUpdateLegalFramework(fw) },
                        label = { Text(fw.shortCode) }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Privacy & Live Capabilities Disclosure: TraceGuard stores all vault items strictly on-device and never saves raw SSNs or full card numbers. Live email breach lookups use the public XposedOrNot API and HTTP probes check real website status. Automated dark-web forum crawling and silent SMTP email delivery require a server-side backend, so TraceGuard uses instant local push alerts plus pre-filled email digests.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedButton(
                onClick = { confirmWipe = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Wipe All Local Vault Data", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Wipe All Local Data?") },
            text = { Text("This deletes all monitored identifiers, alerts, and custom sites from this device and resets the broker checklist.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmWipe = false
                    onWipeAllData()
                }) {
                    Text("Wipe Everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
