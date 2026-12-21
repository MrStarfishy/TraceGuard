package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.LegalFramework
import com.example.data.model.MonitorInterval
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MonitorSettings(
    val pushAlertsEnabled: Boolean = true,
    val emailAlertsEnabled: Boolean = true,
    val alertEmail: String = "",
    val requesterName: String = "",
    val ssnCardPriorityAlerts: Boolean = true,
    val autoQueueNewExposures: Boolean = true,
    val realTimeMonitorActive: Boolean = true,
    val monitorInterval: MonitorInterval = MonitorInterval.DAILY,
    val legalFramework: LegalFramework = LegalFramework.CCPA,
    val lastFullScanAt: Long = 0L,
    val lastScanSummary: String = "No scan run yet",
    val totalScansRun: Int = 0
)

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("traceguard_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<MonitorSettings> = _settings.asStateFlow()

    private fun readSettings(): MonitorSettings {
        val intervalName = prefs.getString("monitor_interval", MonitorInterval.DAILY.name)
        val frameworkName = prefs.getString("legal_framework", LegalFramework.CCPA.name)
        return MonitorSettings(
            pushAlertsEnabled = prefs.getBoolean("push_alerts_enabled", true),
            emailAlertsEnabled = prefs.getBoolean("email_alerts_enabled", true),
            alertEmail = prefs.getString("alert_email", "") ?: "",
            requesterName = prefs.getString("requester_name", "") ?: "",
            ssnCardPriorityAlerts = prefs.getBoolean("ssn_card_priority_alerts", true),
            autoQueueNewExposures = prefs.getBoolean("auto_queue_new_exposures", true),
            realTimeMonitorActive = prefs.getBoolean("real_time_monitor_active", true),
            monitorInterval = runCatching { MonitorInterval.valueOf(intervalName ?: "") }
                .getOrDefault(MonitorInterval.DAILY),
            legalFramework = runCatching { LegalFramework.valueOf(frameworkName ?: "") }
                .getOrDefault(LegalFramework.CCPA),
            lastFullScanAt = prefs.getLong("last_full_scan_at", 0L),
            lastScanSummary = prefs.getString("last_scan_summary", "No scan run yet") ?: "No scan run yet",
            totalScansRun = prefs.getInt("total_scans_run", 0)
        )
    }

    fun update(transform: (MonitorSettings) -> MonitorSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putBoolean("push_alerts_enabled", next.pushAlertsEnabled)
            .putBoolean("email_alerts_enabled", next.emailAlertsEnabled)
            .putString("alert_email", next.alertEmail)
            .putString("requester_name", next.requesterName)
            .putBoolean("ssn_card_priority_alerts", next.ssnCardPriorityAlerts)
            .putBoolean("auto_queue_new_exposures", next.autoQueueNewExposures)
            .putBoolean("real_time_monitor_active", next.realTimeMonitorActive)
            .putString("monitor_interval", next.monitorInterval.name)
            .putString("legal_framework", next.legalFramework.name)
            .putLong("last_full_scan_at", next.lastFullScanAt)
            .putString("last_scan_summary", next.lastScanSummary)
            .putInt("total_scans_run", next.totalScansRun)
            .apply()
        _settings.value = next
    }

    fun clearScanStats() {
        update {
            it.copy(
                lastFullScanAt = 0L,
                lastScanSummary = "No scan run yet",
                totalScansRun = 0
            )
        }
    }
}
