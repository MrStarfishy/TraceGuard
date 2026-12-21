package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class BreachCheckResult {
    data class Clean(val checkedAt: Long = System.currentTimeMillis()) : BreachCheckResult()
    data class Exposed(
        val breachNames: List<String>,
        val exposedDataClasses: Set<String>,
        val detailsSummary: List<String>,
        val checkedAt: Long = System.currentTimeMillis()
    ) : BreachCheckResult()
    data class Error(val message: String) : BreachCheckResult()
}

data class WebsiteProbeResult(
    val reachable: Boolean,
    val statusCode: Int,
    val finalUrl: String,
    val usesHttps: Boolean,
    val hasSecurityHeaders: Boolean,
    val summary: String,
    val probedAt: Long = System.currentTimeMillis()
)

class ExposureScanner {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * Live check against the public XposedOrNot API (free, no API key required).
     * Never sends SSNs or credit card numbers. Only checks user-provided email addresses.
     */
    suspend fun checkEmailBreaches(email: String): BreachCheckResult = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(email.trim().lowercase(), "UTF-8")
        try {
            val request = Request.Builder()
                .url("https://api.xposedornot.com/v1/check-email/$encoded")
                .header("User-Agent", "TraceGuard-Android/1.0")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (response.code == 404) {
                    return@withContext BreachCheckResult.Clean()
                }
                if (response.code == 429) {
                    return@withContext BreachCheckResult.Error("Rate limit reached. Wait a moment and retry.")
                }
                if (!response.isSuccessful) {
                    return@withContext BreachCheckResult.Error("Breach service returned HTTP ${response.code}.")
                }

                val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    ?: return@withContext BreachCheckResult.Error("Unexpected response from breach database.")

                if (json.has("Error") && json.optString("Error").contains("Not found", ignoreCase = true)) {
                    return@withContext BreachCheckResult.Clean()
                }

                val breachNames = mutableListOf<String>()
                val breachesField = json.opt("breaches")
                if (breachesField is JSONArray) {
                    for (i in 0 until breachesField.length()) {
                        val item = breachesField.opt(i)
                        if (item is JSONArray) {
                            for (j in 0 until item.length()) {
                                val name = item.optString(j).trim()
                                if (name.isNotEmpty()) breachNames.add(name)
                            }
                        } else if (item is String && item.isNotBlank()) {
                            breachNames.add(item.trim())
                        }
                    }
                }

                val distinctBreaches = breachNames.distinct()
                if (distinctBreaches.isEmpty()) {
                    return@withContext BreachCheckResult.Clean()
                }

                val (dataClasses, details) = fetchBreachAnalytics(encoded, distinctBreaches)
                return@withContext BreachCheckResult.Exposed(
                    breachNames = distinctBreaches,
                    exposedDataClasses = dataClasses,
                    detailsSummary = details
                )
            }
        } catch (e: Exception) {
            return@withContext BreachCheckResult.Error(
                e.localizedMessage?.take(90) ?: "Unable to reach breach database. Check internet connection."
            )
        }
    }

    private fun fetchBreachAnalytics(
        encodedEmail: String,
        fallbackNames: List<String>
    ): Pair<Set<String>, List<String>> {
        val dataClasses = linkedSetOf<String>()
        val details = mutableListOf<String>()
        try {
            val req = Request.Builder()
                .url("https://api.xposedornot.com/v1/breach-analytics?email=$encodedEmail")
                .header("User-Agent", "TraceGuard-Android/1.0")
                .header("Accept", "application/json")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return dataClasses to fallbackNames
                }
                val json = runCatching { JSONObject(resp.body?.string().orEmpty()) }.getOrNull()
                    ?: return dataClasses to fallbackNames

                val exposedObj = json.optJSONObject("ExposedBreaches")
                val detailsArr = exposedObj?.optJSONArray("breaches_details")
                if (detailsArr != null) {
                    for (i in 0 until detailsArr.length()) {
                        val b = detailsArr.optJSONObject(i) ?: continue
                        val name = b.optString("breach").ifBlank { "Unknown breach" }
                        val year = b.optString("xposed_date").take(4)
                        val xposedData = b.optString("xposed_data")
                        if (xposedData.isNotBlank()) {
                            xposedData.split(";", ",").map { it.trim() }.filter { it.isNotEmpty() }
                                .forEach { dataClasses.add(it) }
                        }
                        val label = buildString {
                            append(name)
                            if (year.isNotBlank()) append(" ($year)")
                            if (xposedData.isNotBlank()) append(" — $xposedData")
                        }
                        details.add(label)
                    }
                }
            }
        } catch (_: Exception) {
            // Gracefully fall back to basic breach names
        }
        return dataClasses to details.ifEmpty { fallbackNames }
    }

    /**
     * Real HTTP probe verifying reachability, HTTPS transport, redirects, and basic security headers
     * for brokers and user-reported sketchy/compromised websites.
     */
    suspend fun probeWebsite(url: String): WebsiteProbeResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", "TraceGuard-Android/1.0")
                .build()

            client.newCall(request).execute().use { resp ->
                val code = resp.code
                val finalUrl = resp.request.url.toString()
                val isHttps = finalUrl.startsWith("https://", ignoreCase = true)
                val hasHeaders = resp.header("Strict-Transport-Security") != null ||
                    resp.header("X-Frame-Options") != null ||
                    resp.header("Content-Security-Policy") != null

                val summary = when {
                    code in 200..299 && isHttps -> "Live (HTTP $code • HTTPS)"
                    code in 200..299 && !isHttps -> "Insecure HTTP (HTTP $code • No TLS)"
                    code == 403 || code == 405 -> "Protected / Bot Filter (HTTP $code)"
                    code == 404 || code == 410 -> "Page Not Found / Removed (HTTP $code)"
                    code in 500..599 -> "Server Error / Unstable (HTTP $code)"
                    else -> "Responded HTTP $code"
                }
                return@withContext WebsiteProbeResult(
                    reachable = true,
                    statusCode = code,
                    finalUrl = finalUrl,
                    usesHttps = isHttps,
                    hasSecurityHeaders = hasHeaders,
                    summary = summary
                )
            }
        } catch (e: Exception) {
            return@withContext WebsiteProbeResult(
                reachable = false,
                statusCode = 0,
                finalUrl = url,
                usesHttps = url.startsWith("https://", ignoreCase = true),
                hasSecurityHeaders = false,
                summary = "Unreachable (${e.javaClass.simpleName})"
            )
        }
    }
}
