package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MonitoredIdentifier
import com.example.data.model.IdentifierType
import com.example.data.model.ScanStatus
import com.example.data.security.PrivacySecurity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.semantic
import com.example.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    identifiers: List<MonitoredIdentifier>,
    revealedIds: Set<Long>,
    onToggleReveal: (Long) -> Unit,
    onAddIdentifier: (IdentifierType, String, String, (Boolean) -> Unit) -> Unit,
    onScanEmail: (MonitoredIdentifier) -> Unit,
    onDeleteIdentifier: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf<IdentifierType?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<MonitoredIdentifier?>(null) }

    val filtered = remember(identifiers, selectedFilter) {
        if (selectedFilter == null) identifiers
        else identifiers.filter { it.identifierType() == selectedFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("vault_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add monitored identifier")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Privacy-by-design assurance bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        MaterialTheme.shapes.medium
                    ),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Zero-knowledge local vault: raw SSNs and full card numbers are never stored or transmitted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All (${identifiers.size})") },
                    modifier = Modifier.testTag("vault_filter_all")
                )
                IdentifierType.entries.forEach { type ->
                    val count = identifiers.count { it.identifierType() == type }
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = type },
                        label = { Text("${type.shortLabel} ($count)") },
                        modifier = Modifier.testTag("vault_filter_${type.name.lowercase()}")
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStatePanel(
                        icon = Icons.Filled.Shield,
                        title = if (selectedFilter == null) "Your Privacy Vault is Empty" else "No ${selectedFilter!!.displayName}s Yet",
                        description = "Add emails for live breach scans, addresses & phones for exact broker searches, or SSN / card last-4 fingerprints for real-time breach correlation alerts.",
                        action = {
                            Button(
                                onClick = { showAddSheet = true },
                                modifier = Modifier.testTag("vault_empty_add_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Protected Data")
                            }
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        VaultIdentifierCard(
                            item = item,
                            isRevealed = revealedIds.contains(item.id),
                            onToggleReveal = { onToggleReveal(item.id) },
                            onScan = { onScanEmail(item) },
                            onWebSearch = {
                                val searchTarget = if (item.identifierType().sensitiveAlwaysMasked) {
                                    item.label
                                } else {
                                    item.localValue
                                }
                                Formatters.openBrowser(
                                    context,
                                    PrivacySecurity.buildExposureSearchUrl(searchTarget)
                                )
                            },
                            onDelete = { pendingDelete = item }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddIdentifierSheet(
            initialType = selectedFilter ?: IdentifierType.EMAIL,
            onDismiss = { showAddSheet = false },
            onSubmit = { type, value, label ->
                onAddIdentifier(type, value, label) { ok ->
                    if (ok) showAddSheet = false
                }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove from Vault?") },
            text = {
                Text("Stop monitoring ${target.label} (${target.maskedValue})? This deletes its local record immediately.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteIdentifier(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VaultIdentifierCard(
    item: MonitoredIdentifier,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onScan: () -> Unit,
    onWebSearch: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = MaterialTheme.semantic
    val type = item.identifierType()
    val statusEnum = runCatching { ScanStatus.valueOf(item.scanStatus) }.getOrDefault(ScanStatus.NEVER_SCANNED)

    val (badgeBg, badgeFg) = when (statusEnum) {
        ScanStatus.CLEAN -> semantic.protectedContainer to semantic.protected
        ScanStatus.EXPOSED -> semantic.dangerContainer to semantic.danger
        ScanStatus.SCANNING -> semantic.infoContainer to semantic.info
        ScanStatus.MONITORED -> semantic.infoContainer to semantic.info
        ScanStatus.OFFLINE_ERROR -> semantic.warningContainer to semantic.warning
        ScanStatus.NEVER_SCANNED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForType(type),
                        contentDescription = type.displayName,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isRevealed && !type.sensitiveAlwaysMasked) item.localValue else item.maskedValue,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!type.sensitiveAlwaysMasked) {
                    IconButton(onClick = onToggleReveal) {
                        Icon(
                            imageVector = if (isRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (isRevealed) "Mask value" else "Reveal value",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete monitored item",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = if (statusEnum == ScanStatus.EXPOSED && item.breachCount > 0) {
                        "${item.breachCount} Breach(es)"
                    } else statusEnum.label,
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
                Text(
                    text = "SHA: ${item.sha256Fingerprint.take(10)}…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.breachDetails.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = semantic.dangerContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Reported Breaches:",
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.danger
                        )
                        item.breachDetails.split("|").take(4).forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (type == IdentifierType.EMAIL) {
                    Button(
                        onClick = onScan,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check Breaches")
                    }
                }
                OutlinedButton(
                    onClick = onWebSearch,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Web Search")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddIdentifierSheet(
    initialType: IdentifierType,
    onDismiss: () -> Unit,
    onSubmit: (IdentifierType, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(initialType) }
    var rawValue by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }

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
                text = "Add to Privacy Vault",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IdentifierType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            rawValue = ""
                        },
                        label = { Text(type.shortLabel) }
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label (e.g., Personal Email, Home Chase Card)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_identifier_label_input")
            )

            OutlinedTextField(
                value = rawValue,
                onValueChange = { rawValue = it },
                label = {
                    Text(
                        when (selectedType) {
                            IdentifierType.EMAIL -> "Email address"
                            IdentifierType.PHONE -> "Phone number"
                            IdentifierType.ADDRESS -> "Street address, City, State"
                            IdentifierType.SSN -> "Last 4 digits (or 9 digits — auto-masked)"
                            IdentifierType.CARD -> "Last 4 digits (or full # — Luhn-checked & masked)"
                        }
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = when (selectedType) {
                        IdentifierType.EMAIL -> KeyboardType.Email
                        IdentifierType.PHONE -> KeyboardType.Phone
                        IdentifierType.SSN, IdentifierType.CARD -> KeyboardType.NumberPassword
                        IdentifierType.ADDRESS -> KeyboardType.Text
                    }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_identifier_value_input")
            )

            Text(
                text = selectedType.privacyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = { onSubmit(selectedType, rawValue, label) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_identifier_submit_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(if (selectedType == IdentifierType.EMAIL) "Save & Run Live Breach Scan" else "Save Protected Fingerprint")
            }
        }
    }
}

private fun iconForType(type: IdentifierType): ImageVector = when (type) {
    IdentifierType.EMAIL -> Icons.Filled.Email
    IdentifierType.PHONE -> Icons.Filled.Phone
    IdentifierType.ADDRESS -> Icons.Filled.Home
    IdentifierType.SSN -> Icons.Filled.Badge
    IdentifierType.CARD -> Icons.Filled.CreditCard
}
