package com.example.data.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.PrivacyAlert
import com.example.data.model.AlertSeverity
import com.example.data.removal.LegalTemplates

object PrivacyAlertNotifier {
    const val CHANNEL_CRITICAL = "traceguard_critical_alerts"
    const val CHANNEL_MONITOR = "traceguard_monitor_updates"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val TAB_ALERTS = "alerts"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val criticalChannel = NotificationChannel(
                CHANNEL_CRITICAL,
                context.getString(R.string.channel_critical_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_critical_desc)
                enableVibration(true)
                enableLights(true)
            }

            val monitorChannel = NotificationChannel(
                CHANNEL_MONITOR,
                context.getString(R.string.channel_monitor_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_monitor_desc)
            }

            manager.createNotificationChannel(criticalChannel)
            manager.createNotificationChannel(monitorChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendPushAlert(context: Context, alert: PrivacyAlert): Boolean {
        if (!hasNotificationPermission(context)) return false
        createChannels(context)

        val isHighPriority = alert.alertSeverity() == AlertSeverity.CRITICAL ||
            alert.alertSeverity() == AlertSeverity.HIGH

        val channelId = if (isHighPriority) CHANNEL_CRITICAL else CHANNEL_MONITOR
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_ALERTS)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.toInt().coerceAtLeast(100),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(alert.title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setPriority(if (isHighPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % 100_000L).toInt() + 1000, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun buildEmailAlertIntent(alert: PrivacyAlert, recipientEmail: String): Intent {
        val (subject, body) = LegalTemplates.buildAlertEmailDigest(alert, recipientEmail)
        val uri = Uri.parse("mailto:${Uri.encode(recipientEmail.trim())}")
        return Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }

    fun buildRemovalEmailIntent(
        toEmail: String,
        subject: String,
        body: String
    ): Intent {
        val uri = Uri.parse("mailto:${Uri.encode(toEmail.trim())}")
        return Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }
}
