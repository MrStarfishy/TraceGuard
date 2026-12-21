package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    fun relativeTime(timestamp: Long): String {
        if (timestamp <= 0L) return "Never"
        return DateUtils.getRelativeTimeSpanString(
            timestamp,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }

    fun shortDate(timestamp: Long): String {
        if (timestamp <= 0L) return "—"
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestamp))
    }

    fun daysUntil(timestamp: Long): Int {
        if (timestamp <= 0L) return 0
        val diff = timestamp - System.currentTimeMillis()
        return (diff / (1000L * 60 * 60 * 24)).toInt()
    }

    fun openBrowser(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No browser found to open link.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchIntentSafely(context: Context, intent: Intent, fallbackMsg: String = "No compatible app found.") {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
        }
    }
}
