package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PublicOff
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BrokerEntry
import com.example.data.model.QueueState
import com.example.data.model.RemovalStatus
import com.example.data.model.RiskLevel
import com.example.data.repository.QueueProgress
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.semantic

private enum class RemovalFilter(val label: String) {
    ALL("All"),
    QUEUED("Queue"),
    NEEDS_ACTION("Needs Action"),
    IN_PROGRESS("In Progress"),
    REMOVED("Removed"),
    CUSTOM("Sketchy Sites")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemovalsScreen(
    brokers: List<BrokerEntry>,
    queueProgress: QueueProgress,
    onOpenBroker: (Long) -> Unit,
    onToggleQueue: (BrokerEntry, Boolean) -> Unit,
    onQueueAll: () -> Unit,
    onRunQueue: () -> Unit,
    onAddCustomSite: (String, String, String, RiskLevel, String, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(RemovalFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddSiteSheet by remember { mutableStateOf(false) }

    val queuedCount = remember(brokers) {
        brokers.count {
            it.queueStatus() in listOf(
                QueueState.QUEUED,
                QueueState.PREPARING,
                QueueState.PROBING,
                QueueState.READY_TO_DISPATCH,
                QueueState.FAILED
            )
        }
    }
    val readyCount = remember(brokers) {
        brokers.count { it.queueStatus() == QueueState.READY_TO_DISPATCH }
    }
    val dispatchedCount = remember(brokers) {
        brokers.count { it.removalStatus() in listOf(RemovalStatus.REQUEST_SENT, RemovalStatus.VERIFYING) }
    }
    val failedCount = remember(brokers) {
        brokers.count { it.queueStatus() == QueueState.FAILED }
    }

    val filtered = remember(brokers, selectedFilter, searchQuery) {
        brokers.filter { broker ->
            val matchesFilter = when (selectedFilter) {
                RemovalFilter.ALL -> true
                RemovalFilter.QUEUED -> broker.queueStatus() != QueueState.IDLE
                RemovalFilter.NEEDS_ACTION -> broker.removalStatus() in listOf(RemovalStatus.NEEDS_REVIEW, RemovalStatus.EXPOSED)
                RemovalFilter.IN_PROGRESS -> broker.removalStatus() in listOf(RemovalStatus.REQUEST_SENT, RemovalStatus.VERIFYING)
                RemovalFilter.REMOVED -> broker.removalStatus() == RemovalStatus.REMOVED
                RemovalFilter.CUSTOM -> broker.isCustom
            }
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                broker.name.lowercase().contains(q) ||
                broker.domain.lowercase().contains(q) ||
                broker.brokerCategory().label.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSiteSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("removals_add_site_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add sketchy or compromised site")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Automated Removal Queue Control Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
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
                                    Icons.Filled.AutoMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Removal Queue Engine",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            StatusPill(
                                label = if (queueProgress.isRunning) "RUNNING" else "$queuedCount ACTIVE",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            QueueMetric("Queued", "$queuedCount")
                            QueueMetric("Ready", "$readyCount")
                            QueueMetric("Sent", "$dispatchedCount")
                            QueueMetric("Retry", "$failedCount")
                        }
                        if (queueProgress.isRunning && queueProgress.total > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { queueProgress.processed.toFloat() / queueProgress.total.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Verifying ${queueProgress.currentBrokerName} (${queueProgress.processed}/${queueProgress.total})...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onQueueAll,
                                enabled = !queueProgress.isRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("removals_queue_all_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Queue All")
                            }
                            Button(
                                onClick = onRunQueue,
                                enabled = !queueProgress.isRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("removals_run_queue_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run Queue")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Note: Prepares tracking IDs, verifies domain status, and generates legal opt-out letters. Third-party CAPTCHAs/email links require one-tap confirmation inside each broker card.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search brokers or sketchy domains...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("removals_search_input")
                )
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RemovalFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("removals_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.PublicOff,
                        title = "No Matching Sites",
                        description = if (selectedFilter == RemovalFilter.CUSTOM) {
                            "Add any sketchy or compromised website URL to probe its live status and track takedown requests."
                        } else {
                            "Try clearing the filter or searching another broker name."
                        },
                        action = {
                            if (selectedFilter == RemovalFilter.CUSTOM) {
                                Button(onClick = { showAddSiteSheet = true }) {
                                    Text("Add Sketchy Site")
                                }
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { broker ->
                    BrokerCard(
                        broker = broker,
                        onOpen = { onOpenBroker(broker.id) },
                        onToggleQueue = {
                            val isQueued = broker.queueStatus() != QueueState.IDLE
                            onToggleQueue(broker, !isQueued)
                        }
                    )
                }
            }
        }
    }

    if (showAddSiteSheet) {
        AddCustomSiteSheet(
            onDismiss = { showAddSiteSheet = false },
            onSubmit = { name, url, email, risk, notes ->
                onAddCustomSite(name, url, email, risk, notes) { ok ->
                    if (ok) showAddSiteSheet = false
                }
            }
        )
    }
}

@Composable
private fun QueueMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BrokerCard(
    broker: BrokerEntry,
    onOpen: () -> Unit,
    onToggleQueue: () -> Unit
) {
    val semantic = MaterialTheme.semantic
    val status = broker.removalStatus()
    val queueState = broker.queueStatus()
    val risk = broker.risk()

    val (riskBg, riskFg) = when (risk) {
        RiskLevel.CRITICAL -> semantic.dangerContainer to semantic.danger
        RiskLevel.HIGH -> semantic.warningContainer to semantic.warning
        RiskLevel.MEDIUM -> semantic.infoContainer to semantic.info
        RiskLevel.LOW -> semantic.protectedContainer to semantic.protected
    }

    val (statusBg, statusFg) = when (status) {
        RemovalStatus.REMOVED -> semantic.protectedContainer to semantic.protected
        RemovalStatus.REQUEST_SENT, RemovalStatus.VERIFYING -> semantic.infoContainer to semantic.info
        RemovalStatus.EXPOSED -> semantic.dangerContainer to semantic.danger
        RemovalStatus.NEEDS_REVIEW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val isQueued = queueState != QueueState.IDLE && status != RemovalStatus.REMOVED

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(
                1.dp,
                if (isQueued) MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.large
            )
            .clickable(onClick = onOpen)
            .testTag("broker_card_${broker.id}"),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = broker.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${broker.domain} • ${broker.brokerCategory().label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (status != RemovalStatus.REMOVED) {
                    IconButton(onClick = onToggleQueue) {
                        Icon(
                            imageVector = if (isQueued) Icons.Filled.CheckCircle else Icons.Filled.Queue,
                            contentDescription = if (isQueued) "Remove from queue" else "Add to removal queue",
                            tint = if (isQueued) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open broker details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = risk.label.uppercase(), containerColor = riskBg, contentColor = riskFg)
                StatusPill(label = status.label, containerColor = statusBg, contentColor = statusFg)
                if (queueState != QueueState.IDLE) {
                    StatusPill(
                        label = queueState.label,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (broker.referenceCode.isNotBlank() || broker.lastProbeSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = broker.lastProbeSummary.ifBlank { "Est. ${broker.estimatedDays} days" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (broker.referenceCode.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = broker.referenceCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCustomSiteSheet(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, RiskLevel, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var risk by remember { mutableStateOf(RiskLevel.CRITICAL) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Report Sketchy / Compromised Site",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Site name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Website URL (e.g., https://example-leak.org)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_site_url_input")
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Privacy / Abuse email (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(RiskLevel.CRITICAL, RiskLevel.HIGH, RiskLevel.MEDIUM).forEach { level ->
                    FilterChip(
                        selected = risk == level,
                        onClick = { risk = level },
                        label = { Text(level.label) }
                    )
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / exposed info type") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSubmit(name, url, email, risk, notes) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_site_submit_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Probe Live Status & Add to Queue")
            }
        }
    }
}
