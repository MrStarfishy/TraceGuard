package com.example

import android.app.Application
import com.example.data.alerts.PrivacyAlertNotifier
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.PrivacyRepository
import com.example.data.worker.PrivacyMonitorWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TraceGuardApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var repository: PrivacyRepository
        private set

    override fun onCreate() {
        super.onCreate()
        PrivacyAlertNotifier.createChannels(this)
        database = AppDatabase.getInstance(this)
        settingsStore = SettingsStore(this)
        repository = PrivacyRepository(this, database, settingsStore)

        applicationScope.launch {
            repository.ensureSeeded()
        }
        PrivacyMonitorWorker.schedule(this, settingsStore.settings.value.monitorInterval)
    }
}
