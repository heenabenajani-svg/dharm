package com.example.safety

import java.util.UUID

enum class RiskLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    CRITICAL("Critical")
}

enum class ModerationCategory(val label: String) {
    SPAM("Spam / Burst"),
    PHISHING("Phishing / Unsafe Link"),
    FRAUD_AD("Fraudulent / Misleading Ad"),
    MALWARE("Unsafe Executable Attachment"),
    HARASSMENT("Harassment / Threat"),
    IMPERSONATION("Impersonation"),
    CHILD_SAFETY("Child Safety Review")
}

enum class IncidentStatus(val label: String) {
    OPEN("Open Review"),
    RESTRICTED("Temp Restricted"),
    APPEALED("User Appealed"),
    RESOLVED("Resolved"),
    OWNER_DELETED("Deleted (Owner Approved)")
}

enum class AgeBracket(val label: String, val restrictUnknownDms: Boolean, val restrictPersonalizedAds: Boolean) {
    UNDER_13("Under 13 (Guardian Mode)", true, true),
    TEEN_13_17("Teen 13–17 (Safer Defaults)", true, true),
    ADULT_18_PLUS("Adult 18+", false, false)
}

data class ModerationIncident(
    val id: String = "inc_${UUID.randomUUID().toString().take(8)}",
    val subjectLabel: String,
    val category: ModerationCategory,
    val risk: RiskLevel,
    val evidenceSnippet: String,
    val status: IncidentStatus = IncidentStatus.OPEN,
    val appealReason: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class ImmutableAdminAuditEntry(
    val id: String = "aud_${UUID.randomUUID().toString().take(8)}",
    val actor: String,
    val action: String,
    val targetId: String,
    val note: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AdComplianceItem(
    val id: String,
    val advertiserName: String,
    val claimText: String,
    val isSponsoredLabeled: Boolean,
    val verifiedAdvertiser: Boolean,
    val flaggedReason: String? = null
)

/**
 * Privacy-preserving Trust, Safety & Moderation engine.
 * Evaluates ONLY user-submitted in-app text/metadata — never scans external device files or apps.
 * Never permanently deletes any account solely on an AI prediction; Owner approval is mandatory.
 */
object TrustAndSafetyEngine {
    private val phishingTokens = listOf("verify your bank", "free crypto", "claim prize", "bit.ly/", "tinyurl.com/", "password reset now", "urgent kyc")
    private val spamTokens = listOf("earn 10000 daily", "click here fast", "100% guaranteed profit", "double your money")
    private val malwareExtensions = listOf(".exe", ".bat", ".cmd", ".scr", ".apk")
    private val harassmentTokens = listOf("i will hurt you", "kill yourself", "dox", "blackmail")
    private val fraudAdTokens = listOf("guaranteed cure", "instant 10x return", "zero risk profit", "government approved free cash")

    fun scanInAppText(text: String, subjectLabel: String = "In-app message"): ModerationIncident? {
        val normalized = text.trim().lowercase()
        if (normalized.isEmpty()) return null

        val hitHarass = harassmentTokens.firstOrNull { normalized.contains(it) }
        if (hitHarass != null) {
            return ModerationIncident(
                subjectLabel = subjectLabel,
                category = ModerationCategory.HARASSMENT,
                risk = RiskLevel.CRITICAL,
                evidenceSnippet = "Matched safety pattern in submitted text (review required before enforcement).",
                status = IncidentStatus.RESTRICTED
            )
        }

        val hitMalware = malwareExtensions.firstOrNull { normalized.endsWith(it) || normalized.contains("$it ") }
        if (hitMalware != null) {
            return ModerationIncident(
                subjectLabel = subjectLabel,
                category = ModerationCategory.MALWARE,
                risk = RiskLevel.HIGH,
                evidenceSnippet = "Flagged executable extension reference ($hitMalware).",
                status = IncidentStatus.OPEN
            )
        }

        val hitPhish = phishingTokens.firstOrNull { normalized.contains(it) }
        if (hitPhish != null) {
            return ModerationIncident(
                subjectLabel = subjectLabel,
                category = ModerationCategory.PHISHING,
                risk = RiskLevel.HIGH,
                evidenceSnippet = "Flagged potential phishing phrase ($hitPhish).",
                status = IncidentStatus.OPEN
            )
        }

        val hitFraudAd = fraudAdTokens.firstOrNull { normalized.contains(it) }
        if (hitFraudAd != null) {
            return ModerationIncident(
                subjectLabel = subjectLabel,
                category = ModerationCategory.FRAUD_AD,
                risk = RiskLevel.MEDIUM,
                evidenceSnippet = "Flagged potentially misleading promotional claim ($hitFraudAd).",
                status = IncidentStatus.OPEN
            )
        }

        val hitSpam = spamTokens.firstOrNull { normalized.contains(it) }
        if (hitSpam != null) {
            return ModerationIncident(
                subjectLabel = subjectLabel,
                category = ModerationCategory.SPAM,
                risk = RiskLevel.MEDIUM,
                evidenceSnippet = "Flagged repetitive spam phrase ($hitSpam).",
                status = IncidentStatus.OPEN
            )
        }
        return null
    }

    fun evaluateAdvertisement(advertiser: String, claimText: String, isLabeled: Boolean, isVerified: Boolean): AdComplianceItem {
        val norm = claimText.lowercase()
        val badClaim = fraudAdTokens.firstOrNull { norm.contains(it) }
        val reason = when {
            !isLabeled -> "Missing mandatory 'Sponsored' disclosure label."
            badClaim != null -> "Potentially misleading claim detected ($badClaim)."
            !isVerified -> "Advertiser verification recommended before broad reach."
            else -> null
        }
        return AdComplianceItem(
            id = "ad_${UUID.randomUUID().toString().take(8)}",
            advertiserName = advertiser.trim().ifBlank { "Unnamed Advertiser" },
            claimText = claimText.trim(),
            isSponsoredLabeled = isLabeled,
            verifiedAdvertiser = isVerified,
            flaggedReason = reason
        )
    }
}
