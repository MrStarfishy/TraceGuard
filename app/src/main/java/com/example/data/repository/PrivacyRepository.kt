package com.example.data.repository

import android.content.Context
import com.example.data.alerts.PrivacyAlertNotifier
import com.example.data.local.AppDatabase
import com.example.data.local.BrokerEntry
import com.example.data.local.MonitoredIdentifier
import com.example.data.local.MonitorSettings
import com.example.data.local.PrivacyAlert
import com.example.data.local.SettingsStore
import com.example.data.model.AlertSeverity
import com.example.data.model.BrokerCategory
import com.example.data.model.IdentifierType
import com.example.data.model.LegalFramework
import com.example.data.model.MonitorInterval
import com.example.data.model.QueueState
import com.example.data.model.RemovalStatus
import com.example.data.model.RiskLevel
import com.example.data.model.ScanStatus
import com.example.data.network.BreachCheckResult
import com.example.data.network.ExposureScanner
import com.example.data.removal.LegalTemplates
import com.example.data.security.PrivacySecurity
import com.example.data.worker.PrivacyMonitorWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

data class QueueProgress(
    val isRunning: Boolean = false,
    val total: Int = 0,
    val processed: Int = 0,
    val currentBrokerName: String = "",
    val lastCompletedMessage: String = ""
)

data class ScanProgress(
    val isScanning: Boolean = false,
    val stageLabel: String = "",
    val lastResultBanner: String = ""
)

class PrivacyRepository(
    private val context: Context,
    private val db: AppDatabase,
    val settingsStore: SettingsStore,
    private val scanner: ExposureScanner = ExposureScanner()
) {
    private val identifierDao = db.identifierDao()
    private val brokerDao = db.brokerDao()
    private val alertDao = db.alertDao()

    val identifiers: Flow<List<MonitoredIdentifier>> = identifierDao.observeAll()
    val brokers: Flow<List<BrokerEntry>> = brokerDao.observeAll()
    val alerts: Flow<List<PrivacyAlert>> = alertDao.observeAll()
    val settings: StateFlow<MonitorSettings> = settingsStore.settings

    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    private val _queueProgress = MutableStateFlow(QueueProgress())
    val queueProgress: StateFlow<QueueProgress> = _queueProgress.asStateFlow()

    suspend fun ensureSeeded() {
        if (brokerDao.count() == 0) {
            brokerDao.insertAll(AppDatabase.defaultBrokers())
        }
    }

    fun observeBroker(id: Long): Flow<BrokerEntry?> = brokerDao.observeById(id)

    suspend fun addIdentifier(
        type: IdentifierType,
        rawInput: String,
        label: String
    ): Result<MonitoredIdentifier> {
        val trimmed = rawInput.trim()
        val displayLabel = label.trim().ifBlank { type.displayName }

        val (localVal, maskedVal, fingerprint) = when (type) {
            IdentifierType.EMAIL -> {
                if (!PrivacySecurity.isValidEmail(trimmed)) {
                    return Result.failure(IllegalArgumentException("Enter a valid email address."))
                }
                Triple(
                    trimmed.lowercase(),
                    PrivacySecurity.maskEmail(trimmed),
                    PrivacySecurity.sha256Fingerprint(trimmed)
                )
            }
            IdentifierType.PHONE -> {
                if (!PrivacySecurity.isValidPhone(trimmed)) {
                    return Result.failure(IllegalArgumentException("Enter a valid 7–15 digit phone number."))
                }
                Triple(
                    trimmed,
                    PrivacySecurity.maskPhone(trimmed),
                    PrivacySecurity.sha256Fingerprint(trimmed.filter { it.isDigit() })
                )
            }
            IdentifierType.ADDRESS -> {
                if (!PrivacySecurity.isValidAddress(trimmed)) {
                    return Result.failure(IllegalArgumentException("Enter a street address with at least 8 characters."))
                }
                Triple(
                    trimmed,
                    PrivacySecurity.maskAddress(trimmed),
                    PrivacySecurity.sha256Fingerprint(trimmed)
                )
            }
            IdentifierType.SSN -> {
                if (!PrivacySecurity.isValidSsnInput(trimmed)) {
                    return Result.failure(IllegalArgumentException("Enter only the last 4 digits (or 9 digits to auto-mask to last 4)."))
                }
                val (masked, safeToken) = PrivacySecurity.maskSsn(trimmed)
                Triple(safeToken, masked, PrivacySecurity.sha256Fingerprint(trimmed.filter { it.isDigit() }))
            }
            IdentifierType.CARD -> {
                val validation = PrivacySecurity.validateCard(trimmed)
                if (!validation.isValid) {
                    return Result.failure(IllegalArgumentException(validation.error ?: "Invalid card number."))
                }
                val masked = "${validation.brand} •••• ${validation.last4}"
                Triple(masked, masked, PrivacySecurity.sha256Fingerprint(trimmed.filter { it.isDigit() }))
            }
        }

        val initialStatus = if (type.sensitiveAlwaysMasked) {
            ScanStatus.MONITORED.name
        } else {
            ScanStatus.NEVER_SCANNED.name
        }

        val entity = MonitoredIdentifier(
            type = type.name,
            label = displayLabel,
            localValue = localVal,
            maskedValue = maskedVal,
            sha256Fingerprint = fingerprint,
            scanStatus = initialStatus
        )
        val id = identifierDao.insert(entity)
        val saved = entity.copy(id = id)

        if (type == IdentifierType.EMAIL && settings.value.alertEmail.isBlank()) {
            settingsStore.update { it.copy(alertEmail = localVal) }
        }

        if (type == IdentifierType.EMAIL) {
            scanSingleIdentifier(saved)
        } else if (type.sensitiveAlwaysMasked) {
            createAlert(
                title = "${type.shortLabel} Fingerprint Added to Watchlist",
                message = "$displayLabel ($maskedVal) is guarded locally via SHA-256 fingerprint. Raw values are never stored or transmitted.",
                severity = AlertSeverity.INFO,
                source = "Local Vault Guard",
                linkedIdentifierId = id,
                matchedDataTypes = type.displayName,
                recommendedAction = "Run a live email breach scan to cross-check if any linked breach exposed ${type.shortLabel.lowercase()} records."
            )
        }
        return Result.success(saved)
    }

    suspend fun deleteIdentifier(id: Long) {
        identifierDao.deleteById(id)
    }

    suspend fun scanSingleIdentifier(item: MonitoredIdentifier): BreachCheckResult? {
        if (item.identifierType() != IdentifierType.EMAIL) {
            return null
        }
        identifierDao.update(item.copy(scanStatus = ScanStatus.SCANNING.name))
        val result = scanner.checkEmailBreaches(item.localValue)
        val now = System.currentTimeMillis()
        when (result) {
            is BreachCheckResult.Clean -> {
                identifierDao.update(
                    item.copy(
                        scanStatus = ScanStatus.CLEAN.name,
                        breachCount = 0,
                        breachDetails = "",
                        exposedDataClasses = "",
                        lastScannedAt = now
                    )
                )
            }
            is BreachCheckResult.Exposed -> {
                identifierDao.update(
                    item.copy(
                        scanStatus = ScanStatus.EXPOSED.name,
                        breachCount = result.breachNames.size,
                        breachDetails = result.detailsSummary.joinToString("|"),
                        exposedDataClasses = result.exposedDataClasses.joinToString(", "),
                        lastScannedAt = now
                    )
                )
                handleExposureCorrelation(item, result)
            }
            is BreachCheckResult.Error -> {
                identifierDao.update(
                    item.copy(
                        scanStatus = ScanStatus.OFFLINE_ERROR.name,
                        lastScannedAt = now
                    )
                )
            }
        }
        return result
    }

    private suspend fun handleExposureCorrelation(
        emailItem: MonitoredIdentifier,
        result: BreachCheckResult.Exposed
    ) {
        val currentSettings = settings.value
        val classesLower = result.exposedDataClasses.map { it.lowercase() }
        val allVaultItems = identifierDao.getAll()

        val ssnExposed = classesLower.any {
            it.contains("social security") || it.contains("ssn") || it.contains("government id")
        }
        val cardExposed = classesLower.any {
            it.contains("credit") || it.contains("debit") || it.contains("bank") ||
                it.contains("financial") || it.contains("payment")
        }
        val phoneExposed = classesLower.any { it.contains("phone") || it.contains("mobile") }
        val addressExposed = classesLower.any { it.contains("address") || it.contains("physical") || it.contains("location") }

        val matchedLabels = mutableListOf(emailItem.maskedValue)
        var severity = AlertSeverity.HIGH
        val actions = mutableListOf("Rotate passwords reused on ${emailItem.maskedValue}.")

        if (ssnExposed) {
            severity = AlertSeverity.CRITICAL
            allVaultItems.filter { it.identifierType() == IdentifierType.SSN }.forEach {
                matchedLabels.add(it.maskedValue)
            }
            actions.add("Place a credit freeze with Equifax, Experian, and TransUnion immediately.")
        }
        if (cardExposed) {
            severity = AlertSeverity.CRITICAL
            allVaultItems.filter { it.identifierType() == IdentifierType.CARD }.forEach {
                matchedLabels.add(it.maskedValue)
            }
            actions.add("Contact your card issuer to replace affected cards and review recent charges.")
        }
        if (phoneExposed) {
            allVaultItems.filter { it.identifierType() == IdentifierType.PHONE }.forEach {
                matchedLabels.add(it.maskedValue)
            }
            actions.add("Enable SIM-swap protection and app-based 2FA.")
        }
        if (addressExposed) {
            allVaultItems.filter { it.identifierType() == IdentifierType.ADDRESS }.forEach {
                matchedLabels.add(it.maskedValue)
            }
            actions.add("Run automated data broker opt-outs for street address listings.")
        }

        val sampleBreaches = result.breachNames.take(4).joinToString(", ")
        val extra = if (result.breachNames.size > 4) " +${result.breachNames.size - 4} more" else ""
        val title = when {
            ssnExposed || cardExposed -> "CRITICAL: High-Risk Breach Linked (${emailItem.maskedValue})"
            else -> "${result.breachNames.size} Breach(es) Found (${emailItem.maskedValue})"
        }
        val msg = "Found in: $sampleBreaches$extra. Correlated vault items: ${matchedLabels.distinct().joinToString(", ")}." +
            if (result.exposedDataClasses.isNotEmpty()) " Reported exposed data: ${result.exposedDataClasses.take(5).joinToString(", ")}." else ""

        createAlert(
            title = title,
            message = msg,
            severity = severity,
            source = "XposedOrNot Live Breach API",
            linkedIdentifierId = emailItem.id,
            matchedDataTypes = result.exposedDataClasses.joinToString(", ").ifBlank { "Email address" },
            recommendedAction = actions.joinToString(" "),
            sendPush = currentSettings.pushAlertsEnabled &&
                (!ssnExposed && !cardExposed || currentSettings.ssnCardPriorityAlerts)
        )

        if (currentSettings.autoQueueNewExposures && (phoneExposed || addressExposed || result.breachNames.isNotEmpty())) {
            queueHighRiskUnqueuedBrokers(limit = 3)
        }
    }

    suspend fun runFullExposureScan(isBackground: Boolean = false): String {
        if (_scanProgress.value.isScanning) return "Scan already in progress."
        _scanProgress.value = ScanProgress(isScanning = true, stageLabel = "Scanning email breach feeds...")

        var emailsChecked = 0
        var exposedEmails = 0
        var offlineErrors = 0
        var sitesProbed = 0
        var overdueBrokers = 0
        val now = System.currentTimeMillis()

        try {
            val allItems = identifierDao.getAll()
            val emailItems = allItems.filter { it.identifierType() == IdentifierType.EMAIL }
            for (item in emailItems) {
                if (!isBackground) {
                    _scanProgress.value = ScanProgress(isScanning = true, stageLabel = "Checking ${item.maskedValue}...")
                }
                emailsChecked++
                when (scanSingleIdentifier(item)) {
                    is BreachCheckResult.Exposed -> exposedEmails++
                    is BreachCheckResult.Error -> offlineErrors++
                    else -> Unit
                }
            }

            if (!isBackground) {
                _scanProgress.value = ScanProgress(isScanning = true, stageLabel = "Probing monitored sketchy sites...")
            }
            val allBrokers = brokerDao.getAll()
            val customSites = allBrokers.filter { it.isCustom }
            for (site in customSites) {
                val probe = scanner.probeWebsite(site.optOutUrl)
                sitesProbed++
                val updated = site.copy(
                    lastHttpStatus = probe.statusCode,
                    lastCheckedAt = probe.probedAt,
                    lastProbeSummary = probe.summary
                )
                brokerDao.update(updated)
                if (site.lastHttpStatus != 0 && site.lastHttpStatus != probe.statusCode) {
                    createAlert(
                        title = "Status Changed: ${site.name}",
                        message = "${site.domain} changed from HTTP ${site.lastHttpStatus} to ${probe.summary}.",
                        severity = if (probe.statusCode in 200..299 && !probe.usesHttps) AlertSeverity.HIGH else AlertSeverity.ACTION_REQUIRED,
                        source = "Live Website Monitor",
                        linkedBrokerId = site.id,
                        matchedDataTypes = "Monitored URL",
                        recommendedAction = "Review the site status and follow up on your removal request."
                    )
                }
            }

            // Check statutory follow-up deadlines
            for (broker in allBrokers) {
                if (broker.removalStatus() in listOf(RemovalStatus.REQUEST_SENT, RemovalStatus.VERIFYING) &&
                    broker.followUpDueAt in 1..now
                ) {
                    overdueBrokers++
                    createAlert(
                        title = "Statutory Deadline Reached: ${broker.name}",
                        message = "${broker.legalBasis} removal follow-up for ${broker.name} (${broker.referenceCode.ifBlank { broker.domain }}) is due.",
                        severity = AlertSeverity.ACTION_REQUIRED,
                        source = "Removal Queue Monitor",
                        linkedBrokerId = broker.id,
                        matchedDataTypes = "Data Broker Removal",
                        recommendedAction = "Verify whether your listing is removed or escalate with a follow-up request."
                    )
                }
            }

            val summary = buildString {
                if (emailItems.isEmpty()) {
                    append("No emails added yet")
                } else {
                    append("$emailsChecked email(s) scanned • $exposedEmails exposed")
                }
                if (sitesProbed > 0) append(" • $sitesProbed site(s) probed")
                if (overdueBrokers > 0) append(" • $overdueBrokers overdue")
                if (offlineErrors > 0) append(" • $offlineErrors offline")
            }

            settingsStore.update {
                it.copy(
                    lastFullScanAt = now,
                    lastScanSummary = summary,
                    totalScansRun = it.totalScansRun + 1
                )
            }
            _scanProgress.value = ScanProgress(isScanning = false, lastResultBanner = summary)
            return summary
        } finally {
            if (_scanProgress.value.isScanning) {
                _scanProgress.value = ScanProgress(isScanning = false)
            }
        }
    }

    suspend fun addCustomSite(name: String, rawUrl: String, privacyEmail: String, riskLevel: RiskLevel, notes: String): Result<BrokerEntry> {
        if (!PrivacySecurity.isValidUrl(rawUrl)) {
            return Result.failure(IllegalArgumentException("Enter a valid http:// or https:// website URL."))
        }
        val normalizedUrl = PrivacySecurity.normalizeUrl(rawUrl)
        val domain = PrivacySecurity.extractDomain(normalizedUrl)
        val displayName = name.trim().ifBlank { domain }
        val probe = scanner.probeWebsite(normalizedUrl)

        val entry = BrokerEntry(
            name = displayName,
            domain = domain,
            category = BrokerCategory.SKETCHY_SITE.name,
            optOutUrl = normalizedUrl,
            privacyEmail = privacyEmail.trim(),
            riskLevel = riskLevel.name,
            legalBasis = settings.value.legalFramework.shortCode,
            estimatedDays = 14,
            notes = notes.trim().ifBlank { "User-reported sketchy or compromised site." },
            instructions = "Verify your exposed data on $domain|Capture screenshots or URLs as evidence|Send the formal deletion request email or contact site abuse/host|If ignored, file a DMCA/privacy abuse report with the domain registrar|Recheck site status after 14 days",
            isCustom = true,
            status = RemovalStatus.EXPOSED.name,
            queueState = if (settings.value.autoQueueNewExposures) QueueState.QUEUED.name else QueueState.IDLE.name,
            queuedAt = if (settings.value.autoQueueNewExposures) System.currentTimeMillis() else 0L,
            lastHttpStatus = probe.statusCode,
            lastCheckedAt = probe.probedAt,
            lastProbeSummary = probe.summary,
            referenceCode = PrivacySecurity.generateReferenceCode(displayName),
            autoQueued = settings.value.autoQueueNewExposures
        )
        val id = brokerDao.insert(entry)
        val saved = entry.copy(id = id)

        createAlert(
            title = "Site Added to Watchlist: $displayName",
            message = "Initial probe: ${probe.summary}." + if (saved.queueStatus() == QueueState.QUEUED) " Added to Automated Removal Queue." else "",
            severity = if (riskLevel == RiskLevel.CRITICAL || !probe.usesHttps) AlertSeverity.HIGH else AlertSeverity.ACTION_REQUIRED,
            source = "Custom Site Monitor",
            linkedBrokerId = id,
            matchedDataTypes = "Custom Website",
            recommendedAction = "Open the Removal Queue to generate and send a formal takedown request."
        )
        return Result.success(saved)
    }

    suspend fun probeBrokerSite(broker: BrokerEntry): BrokerEntry {
        val result = scanner.probeWebsite(broker.optOutUrl)
        val updated = broker.copy(
            lastHttpStatus = result.statusCode,
            lastCheckedAt = result.probedAt,
            lastProbeSummary = result.summary
        )
        brokerDao.update(updated)
        return updated
    }

    suspend fun toggleQueueBroker(broker: BrokerEntry, enqueue: Boolean) {
        val updated = if (enqueue) {
            broker.copy(
                queueState = QueueState.QUEUED.name,
                queuedAt = System.currentTimeMillis(),
                referenceCode = broker.referenceCode.ifBlank { PrivacySecurity.generateReferenceCode(broker.name) },
                autoQueued = true
            )
        } else {
            broker.copy(queueState = QueueState.IDLE.name, autoQueued = false)
        }
        brokerDao.update(updated)
    }

    suspend fun queueHighRiskUnqueuedBrokers(limit: Int = 15): Int {
        val all = brokerDao.getAll()
        val targets = all.filter {
            it.removalStatus() in listOf(RemovalStatus.NEEDS_REVIEW, RemovalStatus.EXPOSED) &&
                it.queueStatus() == QueueState.IDLE
        }.sortedBy { it.risk().sortOrder }.take(limit)

        val now = System.currentTimeMillis()
        targets.forEach { broker ->
            brokerDao.update(
                broker.copy(
                    queueState = QueueState.QUEUED.name,
                    queuedAt = now,
                    referenceCode = broker.referenceCode.ifBlank { PrivacySecurity.generateReferenceCode(broker.name) },
                    autoQueued = true
                )
            )
        }
        return targets.size
    }

    /**
     * Automated Removal Queue Processor:
     * Steps through all queued brokers, probes domain availability via real HTTP,
     * generates unique tracking reference IDs & statutory legal requests, and moves each
     * entry to READY_TO_DISPATCH (or DISPATCHED/FAILED) with live status updates.
     */
    suspend fun runAutomatedRemovalQueue(): Int {
        if (_queueProgress.value.isRunning) return 0
        val all = brokerDao.getAll()
        val queued = all.filter {
            it.queueStatus() in listOf(QueueState.QUEUED, QueueState.FAILED) &&
                it.removalStatus() != RemovalStatus.REMOVED
        }
        if (queued.isEmpty()) {
            _queueProgress.value = QueueProgress(lastCompletedMessage = "Queue is empty. Add brokers or sites first.")
            return 0
        }

        _queueProgress.value = QueueProgress(isRunning = true, total = queued.size, processed = 0)
        var prepared = 0
        val framework = settings.value.legalFramework

        for ((index, broker) in queued.withIndex()) {
            val ref = broker.referenceCode.ifBlank { PrivacySecurity.generateReferenceCode(broker.name) }
            _queueProgress.value = QueueProgress(
                isRunning = true,
                total = queued.size,
                processed = index,
                currentBrokerName = broker.name
            )
            brokerDao.update(broker.copy(queueState = QueueState.PREPARING.name, referenceCode = ref))
            delay(180)

            brokerDao.update(broker.copy(queueState = QueueState.PROBING.name, referenceCode = ref))
            val probe = scanner.probeWebsite(broker.optOutUrl)

            val nextQueueState = if (probe.reachable || probe.statusCode == 403 || probe.statusCode == 405) {
                QueueState.READY_TO_DISPATCH
            } else {
                QueueState.FAILED
            }

            brokerDao.update(
                broker.copy(
                    queueState = nextQueueState.name,
                    referenceCode = ref,
                    legalBasis = framework.shortCode,
                    lastHttpStatus = probe.statusCode,
                    lastCheckedAt = probe.probedAt,
                    lastProbeSummary = probe.summary,
                    submissionAttempts = broker.submissionAttempts + 1,
                    status = if (broker.removalStatus() == RemovalStatus.NEEDS_REVIEW) {
                        RemovalStatus.EXPOSED.name
                    } else {
                        broker.status
                    }
                )
            )
            if (nextQueueState == QueueState.READY_TO_DISPATCH) prepared++
        }

        val doneMsg = "Queue prepared $prepared of ${queued.size} removal request(s) ready for one-tap confirmation."
        _queueProgress.value = QueueProgress(
            isRunning = false,
            total = queued.size,
            processed = queued.size,
            lastCompletedMessage = doneMsg
        )

        createAlert(
            title = "Removal Queue Ready ($prepared Request${if (prepared == 1) "" else "s"})",
            message = "$doneMsg Open Removals to launch each official portal or send pre-filled ${framework.shortCode} deletion emails.",
            severity = AlertSeverity.ACTION_REQUIRED,
            source = "Automated Removal Queue",
            matchedDataTypes = "Broker Opt-Outs",
            recommendedAction = "Confirm CAPTCHA/email steps on each broker portal, then mark Request Sent."
        )
        return prepared
    }

    suspend fun updateBrokerStatus(broker: BrokerEntry, newStatus: RemovalStatus) {
        val now = System.currentTimeMillis()
        val statutoryDays = settings.value.legalFramework.statutoryDays
        val updated = when (newStatus) {
            RemovalStatus.REQUEST_SENT -> broker.copy(
                status = newStatus.name,
                queueState = QueueState.DISPATCHED.name,
                submittedAt = if (broker.submittedAt == 0L) now else broker.submittedAt,
                followUpDueAt = now + TimeUnit.DAYS.toMillis(minOf(broker.estimatedDays, statutoryDays).toLong()),
                referenceCode = broker.referenceCode.ifBlank { PrivacySecurity.generateReferenceCode(broker.name) }
            )
            RemovalStatus.REMOVED -> broker.copy(
                status = newStatus.name,
                queueState = QueueState.IDLE.name,
                followUpDueAt = 0L
            )
            else -> broker.copy(status = newStatus.name)
        }
        brokerDao.update(updated)
    }

    suspend fun toggleBrokerStep(broker: BrokerEntry, stepIndex: Int) {
        val steps = broker.completedStepIndices().toMutableSet()
        if (steps.contains(stepIndex)) steps.remove(stepIndex) else steps.add(stepIndex)
        brokerDao.update(broker.copy(completedStepsCsv = steps.sorted().joinToString(",")))
    }

    suspend fun deleteCustomSite(id: Long) {
        brokerDao.deleteById(id)
    }

    suspend fun createAlert(
        title: String,
        message: String,
        severity: AlertSeverity,
        source: String,
        linkedBrokerId: Long? = null,
        linkedIdentifierId: Long? = null,
        matchedDataTypes: String = "",
        recommendedAction: String = "",
        sendPush: Boolean = settings.value.pushAlertsEnabled
    ): PrivacyAlert {
        val existing = alertDao.countActiveMatching(title, source)
        val alert = PrivacyAlert(
            title = title,
            message = message,
            severity = severity.name,
            source = source,
            linkedBrokerId = linkedBrokerId,
            linkedIdentifierId = linkedIdentifierId,
            matchedDataTypes = matchedDataTypes,
            recommendedAction = recommendedAction
        )
        if (existing > 0 && severity == AlertSeverity.INFO) return alert

        val id = alertDao.insert(alert)
        val saved = alert.copy(id = id)
        if (sendPush && settings.value.pushAlertsEnabled) {
            val sent = PrivacyAlertNotifier.sendPushAlert(context, saved)
            if (sent) alertDao.update(saved.copy(pushSent = true))
        }
        return saved
    }

    suspend fun sendTestRealTimeAlert(): PrivacyAlert {
        return createAlert(
            title = "Test Critical Alert: Push & Email Ready",
            message = "Real-time monitoring is active. If a breach or compromised site exposes data matching your Vault, TraceGuard notifies you immediately.",
            severity = AlertSeverity.CRITICAL,
            source = "TraceGuard Alert Test",
            matchedDataTypes = "SSN / Card / Email Watchlist",
            recommendedAction = "Use 'Email Alert' on any alert card to dispatch a structured security digest.",
            sendPush = true
        )
    }

    suspend fun markAlertEmailDispatched(alert: PrivacyAlert) {
        alertDao.update(alert.copy(emailDispatched = true, isRead = true))
    }

    suspend fun markAllAlertsRead() = alertDao.markAllRead()

    suspend fun resolveAlert(id: Long) = alertDao.resolveById(id)

    suspend fun deleteAlert(id: Long) = alertDao.deleteById(id)

    suspend fun buildOptOutLetter(broker: BrokerEntry, identifiers: List<MonitoredIdentifier>): String {
        val current = settings.value
        val ref = broker.referenceCode.ifBlank { PrivacySecurity.generateReferenceCode(broker.name) }
        return LegalTemplates.buildOptOutLetter(
            broker = broker,
            framework = current.legalFramework,
            requesterName = current.requesterName,
            contactEmail = current.alertEmail,
            linkedIdentifiers = identifiers,
            referenceCode = ref
        )
    }

    fun updateMonitorInterval(interval: MonitorInterval) {
        settingsStore.update { it.copy(monitorInterval = interval) }
        PrivacyMonitorWorker.schedule(context, interval)
    }

    fun updateLegalFramework(framework: LegalFramework) {
        settingsStore.update { it.copy(legalFramework = framework) }
    }

    suspend fun wipeAllVaultData() {
        identifierDao.deleteAll()
        alertDao.deleteAll()
        brokerDao.deleteAll()
        brokerDao.insertAll(AppDatabase.defaultBrokers())
        settingsStore.clearScanStats()
    }
}
