package com.example.data.model

enum class IdentifierType(
    val displayName: String,
    val shortLabel: String,
    val privacyHint: String,
    val sensitiveAlwaysMasked: Boolean = false
) {
    EMAIL(
        displayName = "Email Address",
        shortLabel = "Email",
        privacyHint = "Checked live against public breach databases."
    ),
    PHONE(
        displayName = "Phone Number",
        shortLabel = "Phone",
        privacyHint = "Masked locally. Used for exact web exposure searches."
    ),
    ADDRESS(
        displayName = "Street Address",
        shortLabel = "Address",
        privacyHint = "Masked locally. Used for broker search queries."
    ),
    SSN(
        displayName = "Social Security Number",
        shortLabel = "SSN",
        privacyHint = "Only last 4 digits + SHA-256 fingerprint are saved.",
        sensitiveAlwaysMasked = true
    ),
    CARD(
        displayName = "Credit / Debit Card",
        shortLabel = "Card",
        privacyHint = "Luhn-checked, then only brand + last 4 digits are saved.",
        sensitiveAlwaysMasked = true
    )
}

enum class ScanStatus(val label: String) {
    NEVER_SCANNED("Not Scanned"),
    SCANNING("Scanning..."),
    CLEAN("No Breaches"),
    EXPOSED("Exposure Found"),
    MONITORED("Fingerprint Guarded"),
    OFFLINE_ERROR("Check Failed")
}

enum class BrokerCategory(val label: String) {
    PEOPLE_SEARCH("People Search"),
    BACKGROUND_CHECK("Background Check"),
    MARKETING_BROKER("Data Broker"),
    PUBLIC_RECORDS("Public Records"),
    SKETCHY_SITE("Sketchy / Compromised")
}

enum class RiskLevel(val label: String, val sortOrder: Int) {
    CRITICAL("Critical", 0),
    HIGH("High", 1),
    MEDIUM("Medium", 2),
    LOW("Low", 3)
}

enum class RemovalStatus(val label: String, val stepIndex: Int) {
    NEEDS_REVIEW("Needs Review", 0),
    EXPOSED("Exposed", 1),
    REQUEST_SENT("Request Sent", 2),
    VERIFYING("Verifying", 3),
    REMOVED("Removed", 4)
}

enum class QueueState(val label: String) {
    IDLE("Not Queued"),
    QUEUED("Queued"),
    PREPARING("Preparing Request"),
    PROBING("Verifying Domain"),
    READY_TO_DISPATCH("Ready to Confirm"),
    DISPATCHED("Dispatched"),
    FAILED("Retry Needed")
}

enum class AlertSeverity(val label: String, val sortOrder: Int) {
    CRITICAL("Critical", 0),
    HIGH("High", 1),
    ACTION_REQUIRED("Action Needed", 2),
    INFO("Monitor Update", 3)
}

enum class LegalFramework(val label: String, val shortCode: String, val statutoryDays: Int) {
    CCPA("California Privacy (CCPA/CPRA)", "CCPA", 45),
    VCDPA("Virginia Privacy (VCDPA)", "VCDPA", 45),
    GDPR("European Union (GDPR Art. 17)", "GDPR", 30)
}

enum class MonitorInterval(val label: String, val hours: Long) {
    OFF("Manual Only", 0L),
    HOURLY_12("Every 12 Hours", 12L),
    DAILY("Daily", 24L),
    WEEKLY("Weekly", 168L)
}

sealed class AppDestination {
    data object Dashboard : AppDestination()
    data object Vault : AppDestination()
    data object Removals : AppDestination()
    data object Alerts : AppDestination()
    data class BrokerDetail(val brokerId: Long) : AppDestination()
}
