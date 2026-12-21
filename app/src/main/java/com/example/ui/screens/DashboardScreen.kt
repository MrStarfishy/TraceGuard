package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppDestination
import com.example.data.model.RemovalStatus
import com.example.ui.PrivacyUiState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.ProtectionScoreRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.semantic
import com.example.ui.util.Formatters

@Composable
fun DashboardScreen(
    state: PrivacyUiState,
    onScanNow: () -> Unit,
    onRunQueue: () -> Unit,
    onQueueHighRisk: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MaterialTheme.semantic

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Shield Banner Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        MaterialTheme.shapes.extraLarge
                    ),
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_shield_hero_1797880961830),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.32f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LivePulseDot(active = state.settings.realTimeMonitorActive)
                            StatusPill(
                                label = "ON-DEVICE VAULT",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                leadingIcon = Icons.Outlined.Lock
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ProtectionScoreRing(score = state.protectionScore, size = 110.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Privacy Shield",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (state.activeExposureCount > 0) {
                                        "${state.activeExposureCount} exposure(s) need attention."
                                    } else if (state.identifiers.isEmpty()) {
                                        "Add emails, phones, addresses, SSN or card last-4 to start live checks."
                                    } else {
                                        "Monitoring ${state.identifiers.size} item(s) across live breach & broker feeds."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Last scan: ${Formatters.relativeTime(state.settings.lastFullScanAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onScanNow,
                                enabled = !state.scanProgress.isScanning,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_scan_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                if (state.scanProgress.isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scanning...")
                                } else {
                                    Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scan Now")
                                }
                            }
                            OutlinedButton(
                                onClick = { onNavigate(AppDestination.Vault) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dashboard_add_vault_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.AddModerator, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Data")
                            }
                        }
                        if (state.scanProgress.isScanning && state.scanProgress.stageLabel.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.scanProgress.stageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Urgent Alert Callout (when unread critical alerts exist)
        if (state.criticalAlertCount > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .border(1.dp, semantic.danger.copy(alpha = 0.55f), MaterialTheme.shapes.large)
                        .clickable { onNavigate(AppDestination.Alerts) }
                        .testTag("critical_alert_banner"),
                    color = semantic.dangerContainer
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Critical alert",
                            tint = semantic.danger,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.criticalAlertCount} Critical Exposure Alert(s)",
                                style = MaterialTheme.typography.titleSmall,
                                color = semantic.danger
                            )
                            Text(
                                text = "Tap to inspect details and dispatch push/email security actions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = semantic.danger
                        )
                    }
                }
            }
        }

        // 2x2 Summary KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Monitored",
                        value = "${state.identifiers.size}",
                        subtitle = "Vault items",
                        icon = Icons.Filled.Security,
                        accent = semantic.info,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Vault) }
                    )
                    KpiCard(
                        title = "Exposures",
                        value = "${state.activeExposureCount}",
                        subtitle = if (state.activeExposureCount == 0) "No hits yet" else "Need action",
                        icon = Icons.Filled.WarningAmber,
                        accent = if (state.activeExposureCount > 0) semantic.danger else semantic.protected,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Alerts) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Queued",
                        value = "${state.queuedCount}",
                        subtitle = "${state.inProgressRemovalCount} in progress",
                        icon = Icons.Filled.AutoMode,
                        accent = semantic.warning,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Removals) }
                    )
                    KpiCard(
                        title = "Removed",
                        value = "${state.removedCount}/${state.brokers.size}",
                        subtitle = "Brokers cleared",
                        icon = Icons.Filled.CheckCircle,
                        accent = semantic.protected,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Removals) }
                    )
                }
            }
        }

        // Automated Removal Queue Control Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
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
                                imageVector = Icons.Filled.PlaylistAddCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Automated Removal Queue",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(
                            label = if (state.queueProgress.isRunning) "RUNNING" else "${state.queuedCount} QUEUED",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.queueProgress.isRunning) {
                            "Preparing ${state.queueProgress.currentBrokerName} (${state.queueProgress.processed}/${state.queueProgress.total})..."
                        } else {
                            "Batch-verifies broker opt-out portals, assigns tracking IDs, and prepares ${state.settings.legalFramework.shortCode} deletion requests."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.queueProgress.isRunning && state.queueProgress.total > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { state.queueProgress.processed.toFloat() / state.queueProgress.total.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (state.queuedCount == 0) onQueueHighRisk() else onRunQueue()
                            },
                            enabled = !state.queueProgress.isRunning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_run_queue_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(if (state.queuedCount == 0) "Queue Top Brokers" else "Run Queue (${state.queuedCount})")
                        }
                        OutlinedButton(
                            onClick = { onNavigate(AppDestination.Removals) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dashboard_open_removals_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Review")
                        }
                    }
                }
            }
        }

        // Priority Next Actions
        item {
            SectionHeader(title = "Priority Next Actions")
        }

        val pendingBrokers = state.brokers
            .filter { it.removalStatus() in listOf(RemovalStatus.EXPOSED, RemovalStatus.NEEDS_REVIEW) }
            .take(3)

        if (state.identifiers.isEmpty()) {
            item {
                ActionRowCard(
                    title = "Add your first email or SSN/card last-4",
                    subtitle = "Runs real breach lookups via XposedOrNot and protects sensitive values locally.",
                    icon = Icons.Filled.Shield,
                    tint = semantic.info,
                    onClick = { onNavigate(AppDestination.Vault) }
                )
            }
        }

        item {
            ActionRowCard(
                title = if (state.settings.alertEmail.isNotBlank()) {
                    "Alerts armed for ${state.settings.alertEmail}"
                } else {
                    "Configure instant Push & Email alert delivery"
                },
                subtitle = "Schedule: ${state.settings.monitorInterval.label} • SSN/Card priority alerts ${if (state.settings.ssnCardPriorityAlerts) "ON" else "OFF"}",
                icon = Icons.Filled.NotificationsActive,
                tint = semantic.protected,
                onClick = { onNavigate(AppDestination.Alerts) }
            )
        }

        items(pendingBrokers.size) { idx ->
            val broker = pendingBrokers[idx]
            ActionRowCard(
                title = "Remove listing from ${broker.name}",
                subtitle = "${broker.brokerCategory().label} • Est. ${broker.estimatedDays} days • ${broker.legalBasis}",
                icon = Icons.Filled.WarningAmber,
                tint = semantic.warning,
                onClick = { onNavigate(AppDestination.BrokerDetail(broker.id)) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActionRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
