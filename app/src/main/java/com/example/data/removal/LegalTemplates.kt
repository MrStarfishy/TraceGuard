package com.example.data.removal

import com.example.data.local.BrokerEntry
import com.example.data.local.MonitoredIdentifier
import com.example.data.local.PrivacyAlert
import com.example.data.model.IdentifierType
import com.example.data.model.LegalFramework
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LegalTemplates {

    fun buildOptOutLetter(
        broker: BrokerEntry,
        framework: LegalFramework,
        requesterName: String,
        contactEmail: String,
        linkedIdentifiers: List<MonitoredIdentifier>,
        referenceCode: String
    ): String {
        val dateStr = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date())
        val safeItems = linkedIdentifiers.filter {
            it.identifierType() != IdentifierType.SSN && it.identifierType() != IdentifierType.CARD
        }
        val identifiersBlock = if (safeItems.isNotEmpty()) {
            safeItems.joinToString("\n") { "- ${it.identifierType().displayName}: ${it.localValue}" }
        } else {
            "- Contact Email: ${contactEmail.ifBlank { "[Insert your email address]" }}"
        }

        val legalCitation = when (framework) {
            LegalFramework.CCPA ->
                "the California Consumer Privacy Act as amended by the California Privacy Rights Act (Cal. Civ. Code § 1798.105 and § 1798.120)"
            LegalFramework.VCDPA ->
                "the Virginia Consumer Data Protection Act (Va. Code § 59.1-577)"
            LegalFramework.GDPR ->
                "Article 17 (Right to Erasure / 'Right to be Forgotten') and Article 21 (Right to Object) of the General Data Protection Regulation (GDPR)"
        }

        val displayName = requesterName.ifBlank { "[Your Full Legal Name]" }
        val replyEmail = contactEmail.ifBlank { "[Your Reply Email]" }
        val ref = referenceCode.ifBlank { "TG-PENDING" }

        return """
            Date: $dateStr
            Reference ID: $ref
            To: Privacy & Compliance Team — ${broker.name} (${broker.domain})

            Subject: Formal Data Deletion & Opt-Out Request ($ref)

            Dear ${broker.name} Privacy Officer,

            I am submitting this formal request under $legalCitation to permanently delete all personal information associated with me from your database, public directory listings, search indexes, and third-party data-sharing feeds, and to opt me out of any future sale or sharing of my personal information.

            Identifying details for locating my records (sensitive identifiers such as SSN or full payment card numbers are intentionally excluded):
            $identifiersBlock

            Please suppress my profile at ${broker.optOutUrl} and confirm in writing within ${framework.statutoryDays} calendar days that:
            1. My personal information has been permanently erased or suppressed from public display.
            2. You have instructed applicable service providers and downstream recipients to delete this data.
            3. You have recorded this opt-out preference to prevent re-listing.

            If additional verification is strictly required by law, please reply solely to $replyEmail referencing ID $ref.

            Sincerely,
            $displayName
            $replyEmail
        """.trimIndent()
    }

    fun buildAlertEmailDigest(
        alert: PrivacyAlert,
        recipientEmail: String
    ): Pair<String, String> {
        val dateStr = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.US).format(Date(alert.createdAt))
        val subject = "[TraceGuard ${alert.alertSeverity().label.uppercase(Locale.US)}] ${alert.title}"
        val body = """
            TraceGuard Real-Time Privacy Alert
            Generated: $dateStr
            Severity: ${alert.alertSeverity().label}
            Source: ${alert.source}
            ${if (alert.matchedDataTypes.isNotBlank()) "Affected Data Types: ${alert.matchedDataTypes}\n" else ""}
            Summary:
            ${alert.message}

            Recommended Immediate Action:
            ${alert.recommendedAction.ifBlank { "Open TraceGuard to review this exposure, verify your credit freeze status, and submit removal requests." }}

            Note: For your safety, TraceGuard never includes raw SSNs or full credit/debit card numbers in alert emails.
            Sent to: ${recipientEmail.ifBlank { "[Your alert email]" }}
        """.trimIndent()
        return subject to body
    }
}
