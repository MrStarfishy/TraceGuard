package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AlertSeverity
import com.example.data.model.BrokerCategory
import com.example.data.model.IdentifierType
import com.example.data.model.QueueState
import com.example.data.model.RemovalStatus
import com.example.data.model.RiskLevel

@Entity(tableName = "monitored_identifiers")
data class MonitoredIdentifier(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // IdentifierType.name
    val label: String,
    /**
     * For EMAIL, PHONE, ADDRESS this holds the normalized local-only value for live searches
     * and opt-out templates. For SSN and CARD this holds ONLY the masked last-4 format (never raw).
     */
    val localValue: String,
    val maskedValue: String,
    val sha256Fingerprint: String,
    val scanStatus: String, // ScanStatus.name
    val breachCount: Int = 0,
    val breachDetails: String = "", // pipe-separated breach summaries
    val exposedDataClasses: String = "", // comma-separated data classes reported by live API
    val lastScannedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val autoMonitor: Boolean = true
) {
    fun identifierType(): IdentifierType =
        runCatching { IdentifierType.valueOf(type) }.getOrDefault(IdentifierType.EMAIL)
}

@Entity(tableName = "broker_entries")
data class BrokerEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val domain: String,
    val category: String, // BrokerCategory.name
    val optOutUrl: String,
    val privacyEmail: String = "",
    val riskLevel: String, // RiskLevel.name
    val legalBasis: String = "CCPA / CPRA",
    val estimatedDays: Int = 14,
    val notes: String = "",
    val instructions: String = "", // pipe-separated checklist steps
    val completedStepsCsv: String = "", // e.g. "0,1"
    val isCustom: Boolean = false,
    val status: String = RemovalStatus.NEEDS_REVIEW.name,
    val queueState: String = QueueState.IDLE.name,
    val queuedAt: Long = 0L,
    val submittedAt: Long = 0L,
    val followUpDueAt: Long = 0L,
    val lastHttpStatus: Int = 0,
    val lastCheckedAt: Long = 0L,
    val lastProbeSummary: String = "",
    val linkedIdentifierLabel: String = "",
    val submissionAttempts: Int = 0,
    val referenceCode: String = "",
    val autoQueued: Boolean = false
) {
    fun brokerCategory(): BrokerCategory =
        runCatching { BrokerCategory.valueOf(category) }.getOrDefault(BrokerCategory.PEOPLE_SEARCH)

    fun risk(): RiskLevel =
        runCatching { RiskLevel.valueOf(riskLevel) }.getOrDefault(RiskLevel.HIGH)

    fun removalStatus(): RemovalStatus =
        runCatching { RemovalStatus.valueOf(status) }.getOrDefault(RemovalStatus.NEEDS_REVIEW)

    fun queueStatus(): QueueState =
        runCatching { QueueState.valueOf(queueState) }.getOrDefault(QueueState.IDLE)

    fun instructionList(): List<String> =
        instructions.split("|").map { it.trim() }.filter { it.isNotEmpty() }

    fun completedStepIndices(): Set<Int> =
        completedStepsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
}

@Entity(tableName = "privacy_alerts")
data class PrivacyAlert(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val severity: String, // AlertSeverity.name
    val source: String,
    val linkedBrokerId: Long? = null,
    val linkedIdentifierId: Long? = null,
    val matchedDataTypes: String = "",
    val recommendedAction: String = "",
    val isRead: Boolean = false,
    val isResolved: Boolean = false,
    val emailDispatched: Boolean = false,
    val pushSent: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun alertSeverity(): AlertSeverity =
        runCatching { AlertSeverity.valueOf(severity) }.getOrDefault(AlertSeverity.INFO)
}
