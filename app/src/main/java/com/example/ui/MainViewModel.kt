package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TraceGuardApp
import com.example.data.local.BrokerEntry
import com.example.data.local.MonitoredIdentifier
import com.example.data.local.MonitorSettings
import com.example.data.local.PrivacyAlert
import com.example.data.model.AppDestination
import com.example.data.model.IdentifierType
import com.example.data.model.LegalFramework
import com.example.data.model.MonitorInterval
import com.example.data.model.QueueState
import com.example.data.model.RemovalStatus
import com.example.data.model.RiskLevel
import com.example.data.model.ScanStatus
import com.example.data.repository.PrivacyRepository
import com.example.data.repository.QueueProgress
import com.example.data.repository.ScanProgress
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PrivacyUiState(
    val identifiers: List<MonitoredIdentifier> = emptyList(),
    val brokers: List<BrokerEntry> = emptyList(),
    val alerts: List<PrivacyAlert> = emptyList(),
    val settings: MonitorSettings = MonitorSettings(),
    val scanProgress: ScanProgress = ScanProgress(),
    val queueProgress: QueueProgress = QueueProgress(),
    val destination: AppDestination = AppDestination.Dashboard,
    val protectionScore: Int = 50,
    val activeExposureCount: Int = 0,
    val queuedCount: Int = 0,
    val inProgressRemovalCount: Int = 0,
    val removedCount: Int = 0,
    val unreadAlertCount: Int = 0,
    val criticalAlertCount: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PrivacyRepository = (application as TraceGuardApp).repository

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Dashboard)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _revealedIds = MutableStateFlow<Set<Long>>(emptySet())
    val revealedIds: StateFlow<Set<Long>> = _revealedIds.asStateFlow()

    val uiState: StateFlow<PrivacyUiState> = combine(
        repository.identifiers,
        repository.brokers,
        repository.alerts,
        repository.settings,
        combine(repository.scanProgress, repository.queueProgress, _destination) { scan, queue, dest ->
            Triple(scan, queue, dest)
        }
    ) { identifiers, brokers, alerts, settings, (scan, queue, dest) ->
        val exposedIds = identifiers.count { it.scanStatus == ScanStatus.EXPOSED.name }
        val activeExposedBrokers = brokers.count { it.removalStatus() == RemovalStatus.EXPOSED }
        val queued = brokers.count {
            it.queueStatus() in listOf(QueueState.QUEUED, QueueState.PREPARING, QueueState.PROBING, QueueState.READY_TO_DISPATCH, QueueState.FAILED)
        }
        val inProgress = brokers.count {
            it.removalStatus() in listOf(RemovalStatus.REQUEST_SENT, RemovalStatus.VERIFYING)
        }
        val removed = brokers.count { it.removalStatus() == RemovalStatus.REMOVED }
        val unreadAlerts = alerts.count { !it.isRead && !it.isResolved }
        val criticalAlerts = alerts.count { !it.isResolved && it.severity == "CRITICAL" }

        val score = computeProtectionScore(
            identifiers = identifiers,
            brokers = brokers,
            exposedCount = exposedIds,
            removedCount = removed,
            inProgressCount = inProgress,
            criticalAlerts = criticalAlerts
        )

        PrivacyUiState(
            identifiers = identifiers,
            brokers = brokers,
            alerts = alerts,
            settings = settings,
            scanProgress = scan,
            queueProgress = queue,
            destination = dest,
            protectionScore = score,
            activeExposureCount = exposedIds + activeExposedBrokers,
            queuedCount = queued,
            inProgressRemovalCount = inProgress,
            removedCount = removed,
            unreadAlertCount = unreadAlerts,
            criticalAlertCount = criticalAlerts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrivacyUiState()
    )

    private fun computeProtectionScore(
        identifiers: List<MonitoredIdentifier>,
        brokers: List<BrokerEntry>,
        exposedCount: Int,
        removedCount: Int,
        inProgressCount: Int,
        criticalAlerts: Int
    ): Int {
        var score = 35
        if (identifiers.isNotEmpty()) score += 15
        val scannedEmails = identifiers.count {
            it.identifierType() == IdentifierType.EMAIL && it.lastScannedAt > 0L
        }
        if (scannedEmails > 0) score += 10
        if (brokers.isNotEmpty()) {
            val progressRatio = (removedCount + inProgressCount * 0.5f) / brokers.size.toFloat()
            score += (progressRatio * 40f).toInt()
        }
        score -= (exposedCount * 10)
        score -= (criticalAlerts * 8)
        return score.coerceIn(10, 100)
    }

    fun navigateTo(dest: AppDestination) {
        _destination.value = dest
    }

    fun navigateBackFromDetail() {
        _destination.value = AppDestination.Removals
    }

    fun toggleReveal(id: Long) {
        _revealedIds.value = _revealedIds.value.toMutableSet().apply {
            if (contains(id)) remove(id) else add(id)
        }
    }

    fun addIdentifier(type: IdentifierType, value: String, label: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.addIdentifier(type, value, label)
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (type == IdentifierType.EMAIL) "Added ${it.maskedValue} and ran live breach check."
                    else "Added ${it.maskedValue} to local watchlist."
                )
                onDone(true)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Unable to save identifier.")
                onDone(false)
            }
        }
    }

    fun deleteIdentifier(id: Long) {
        viewModelScope.launch {
            repository.deleteIdentifier(id)
            _snackbarEvents.tryEmit("Removed item from local vault.")
        }
    }

    fun scanIdentifier(item: MonitoredIdentifier) {
        viewModelScope.launch {
            _snackbarEvents.tryEmit("Checking ${item.maskedValue}...")
            repository.scanSingleIdentifier(item)
            _snackbarEvents.tryEmit("Finished checking ${item.maskedValue}.")
        }
    }

    fun runFullScan() {
        viewModelScope.launch {
            val summary = repository.runFullExposureScan(isBackground = false)
            _snackbarEvents.tryEmit(summary)
        }
    }

    fun addCustomSite(
        name: String,
        url: String,
        privacyEmail: String,
        riskLevel: RiskLevel,
        notes: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.addCustomSite(name, url, privacyEmail, riskLevel, notes)
            result.onSuccess {
                _snackbarEvents.tryEmit("Added ${it.name} to watchlist and probed live status.")
                onDone(true)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Invalid website URL.")
                onDone(false)
            }
        }
    }

    fun queueAllHighRisk() {
        viewModelScope.launch {
            val count = repository.queueHighRiskUnqueuedBrokers(limit = 15)
            _snackbarEvents.tryEmit(
                if (count > 0) "Queued $count broker(s) for automated opt-out preparation."
                else "All eligible brokers are already queued or removed."
            )
        }
    }

    fun runRemovalQueue() {
        viewModelScope.launch {
            val prepared = repository.runAutomatedRemovalQueue()
            if (prepared > 0) {
                _snackbarEvents.tryEmit("Prepared $prepared opt-out request(s) ready for confirmation.")
            } else {
                _snackbarEvents.tryEmit(uiState.value.queueProgress.lastCompletedMessage.ifBlank { "No queued requests to run." })
            }
        }
    }

    fun toggleQueueBroker(broker: BrokerEntry, enqueue: Boolean) {
        viewModelScope.launch {
            repository.toggleQueueBroker(broker, enqueue)
            _snackbarEvents.tryEmit(
                if (enqueue) "${broker.name} added to Removal Queue."
                else "${broker.name} removed from queue."
            )
        }
    }

    fun probeBroker(broker: BrokerEntry) {
        viewModelScope.launch {
            val updated = repository.probeBrokerSite(broker)
            _snackbarEvents.tryEmit("${updated.name}: ${updated.lastProbeSummary}")
        }
    }

    fun updateBrokerStatus(broker: BrokerEntry, status: RemovalStatus) {
        viewModelScope.launch {
            repository.updateBrokerStatus(broker, status)
            _snackbarEvents.tryEmit("${broker.name} marked as ${status.label}.")
        }
    }

    fun toggleBrokerStep(broker: BrokerEntry, index: Int) {
        viewModelScope.launch {
            repository.toggleBrokerStep(broker, index)
        }
    }

    fun deleteCustomSite(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomSite(id)
            navigateBackFromDetail()
            _snackbarEvents.tryEmit("Custom site removed from watchlist.")
        }
    }

    suspend fun generateOptOutLetter(broker: BrokerEntry): String {
        return repository.buildOptOutLetter(broker, uiState.value.identifiers)
    }

    fun markAllAlertsRead() {
        viewModelScope.launch { repository.markAllAlertsRead() }
    }

    fun resolveAlert(id: Long) {
        viewModelScope.launch { repository.resolveAlert(id) }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch { repository.deleteAlert(id) }
    }

    fun markAlertEmailDispatched(alert: PrivacyAlert) {
        viewModelScope.launch { repository.markAlertEmailDispatched(alert) }
    }

    fun sendTestAlert() {
        viewModelScope.launch {
            repository.sendTestRealTimeAlert()
            _snackbarEvents.tryEmit("Test critical alert triggered (check notification shade).")
        }
    }

    fun updatePushAlerts(enabled: Boolean) {
        repository.settingsStore.update { it.copy(pushAlertsEnabled = enabled) }
    }

    fun updateEmailAlerts(enabled: Boolean) {
        repository.settingsStore.update { it.copy(emailAlertsEnabled = enabled) }
    }

    fun updateSsnCardPriority(enabled: Boolean) {
        repository.settingsStore.update { it.copy(ssnCardPriorityAlerts = enabled) }
    }

    fun updateAutoQueue(enabled: Boolean) {
        repository.settingsStore.update { it.copy(autoQueueNewExposures = enabled) }
    }

    fun updateRealTimeMonitor(enabled: Boolean) {
        repository.settingsStore.update { it.copy(realTimeMonitorActive = enabled) }
    }

    fun updateAlertEmail(email: String) {
        repository.settingsStore.update { it.copy(alertEmail = email.trim()) }
    }

    fun updateRequesterName(name: String) {
        repository.settingsStore.update { it.copy(requesterName = name.trim()) }
    }

    fun updateMonitorInterval(interval: MonitorInterval) {
        repository.updateMonitorInterval(interval)
        _snackbarEvents.tryEmit("Monitoring schedule set to ${interval.label}.")
    }

    fun updateLegalFramework(framework: LegalFramework) {
        repository.updateLegalFramework(framework)
        _snackbarEvents.tryEmit("Default legal template set to ${framework.shortCode}.")
    }

    fun wipeAllData() {
        viewModelScope.launch {
            repository.wipeAllVaultData()
            _snackbarEvents.tryEmit("All local vault entries and alerts cleared.")
        }
    }
}
