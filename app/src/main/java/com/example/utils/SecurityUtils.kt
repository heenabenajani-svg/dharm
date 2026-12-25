package com.example.utils

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

enum class LinkRiskLevel { SAFE, CAUTION, BLOCKED }

data class LinkSafetyAssessment(
    val level: LinkRiskLevel,
    val reasons: List<String> = emptyList()
)

data class SensitiveLeakFinding(
    val category: String,
    val recommendation: String
)

object SecurityUtils {
    private const val HASH_PREFIX = "sha256$"
    private const val PBKDF2_PREFIX = "pbkdf2$"
    private const val PBKDF2_ITERATIONS = 65_000
    private const val MAX_PIN_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 30_000L

    private val secureRandom = SecureRandom()

    private val shortenerHosts = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly", "rebrand.ly", "rb.gy"
    )
    private val suspiciousTlds = setOf(
        ".xyz", ".top", ".zip", ".mov", ".click", ".gq", ".tk", ".ml", ".cf", ".ga", ".rest"
    )

    private val leakPatterns: List<Pair<Regex, SensitiveLeakFinding>> = listOf(
        Regex("""AIza[0-9A-Za-z\-_]{30,}""") to SensitiveLeakFinding(
            "API Key Pattern",
            "Keep API keys in secure server/secrets configuration instead of sharing in chat."
        ),
        Regex("""sk-[0-9A-Za-z]{20,}""") to SensitiveLeakFinding(
            "Service Secret Key",
            "Remove this key before sending and rotate it if already exposed."
        ),
        Regex("""ghp_[0-9A-Za-z]{24,}""") to SensitiveLeakFinding(
            "Git Access Token",
            "Avoid pasting personal access tokens into chats or posts."
        ),
        Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----""") to SensitiveLeakFinding(
            "Private Certificate Key",
            "Never transmit private keys over messages."
        ),
        Regex("""(?i)bearer\s+[A-Za-z0-9\-._~+/]{24,}={0,2}""") to SensitiveLeakFinding(
            "Bearer Auth Token",
            "Redact active session tokens before sharing logs or snippets."
        ),
        Regex("""(?i)(password|passcode|otp|pin)\s*[:=]\s*["']?[^\s"']{4,}""") to SensitiveLeakFinding(
            "Credential / PIN Value",
            "Remove passwords, OTPs, or PINs from plain text before sending."
        )
    )

    fun isHashedSecret(stored: String): Boolean =
        stored.startsWith(HASH_PREFIX) || stored.startsWith(PBKDF2_PREFIX)

    fun hashSecret(plain: String, saltHex: String? = null): String {
        val clean = plain.trim()
        val salt = saltHex?.takeIf { it.isNotBlank() } ?: randomSaltHex()
        val digest = sha256Hex("$salt:$clean")
        return "$HASH_PREFIX$salt$$digest"
    }

    fun hashSecretStrong(plain: String, saltHex: String? = null): String {
        val clean = plain.trim()
        val salt = saltHex?.takeIf { it.isNotBlank() } ?: randomSaltHex()
        val derived = pbkdf2Hex(clean, salt)
        return "$PBKDF2_PREFIX$PBKDF2_ITERATIONS$$salt$$derived"
    }

    fun verifySecret(candidate: String, stored: String): Boolean {
        val cleanCandidate = candidate.trim()
        if (cleanCandidate.isEmpty() || stored.isBlank()) return false
        return when {
            stored.startsWith(PBKDF2_PREFIX) -> {
                val parts = stored.removePrefix(PBKDF2_PREFIX).split('$', limit = 3)
                if (parts.size != 3) return false
                val iterations = parts[0].toIntOrNull()?.coerceIn(1_000, 200_000) ?: return false
                val salt = parts[1]
                val expected = parts[2].toByteArray(StandardCharsets.UTF_8)
                val actual = pbkdf2Hex(cleanCandidate, salt, iterations).toByteArray(StandardCharsets.UTF_8)
                MessageDigest.isEqual(expected, actual)
            }
            stored.startsWith(HASH_PREFIX) -> {
                val parts = stored.removePrefix(HASH_PREFIX).split('$', limit = 2)
                if (parts.size != 2) return false
                val salt = parts[0]
                val expected = parts[1].toByteArray(StandardCharsets.UTF_8)
                val actual = sha256Hex("$salt:$cleanCandidate").toByteArray(StandardCharsets.UTF_8)
                MessageDigest.isEqual(expected, actual)
            }
            else -> {
                val expected = stored.toByteArray(StandardCharsets.UTF_8)
                val actual = cleanCandidate.toByteArray(StandardCharsets.UTF_8)
                MessageDigest.isEqual(expected, actual)
            }
        }
    }

    fun detectSensitiveLeaks(text: String): List<SensitiveLeakFinding> {
        if (text.isBlank()) return emptyList()
        return leakPatterns
            .filter { (regex, _) -> regex.containsMatchIn(text) }
            .map { it.second }
            .distinctBy { it.category }
    }

    fun sanitizeInputText(raw: String, maxLength: Int = 4000): String {
        return raw
            .replace(Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]"""), "")
            .trim()
            .take(maxLength)
    }

    fun isSafeExternalUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return false
        return assessLinkRisk(trimmed).level != LinkRiskLevel.BLOCKED
    }

    fun computeSessionIntegrityTag(userId: String, deviceLabel: String, timestampMs: Long): String {
        val payload = "SANGAM-SESSION-V2|${userId.trim()}|${deviceLabel.trim()}|$timestampMs"
        return sha256Hex(payload).take(16).uppercase(Locale.US)
    }

    fun computeLockoutUntil(failedAttempts: Int, nowMs: Long = System.currentTimeMillis()): Long {
        return if (failedAttempts >= MAX_PIN_ATTEMPTS) nowMs + LOCKOUT_DURATION_MS else 0L
    }

    fun isLockedOut(lockoutUntilMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        return lockoutUntilMs > nowMs
    }

    fun remainingLockoutSeconds(lockoutUntilMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        val diff = lockoutUntilMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 999L) / 1000L).toInt()
    }

    fun computeSafetyNumber(localId: String, remoteId: String): String {
        val sorted = listOf(localId.trim(), remoteId.trim()).sorted().joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("DHARM-E2E-V1:$sorted".toByteArray(StandardCharsets.UTF_8))
        val groups = ArrayList<String>(12)
        for (g in 0 until 12) {
            val b0 = digest[(g * 2) % digest.size].toInt() and 0xFF
            val b1 = digest[(g * 2 + 1) % digest.size].toInt() and 0xFF
            val b2 = digest[(g * 3 + 5) % digest.size].toInt() and 0xFF
            val num = ((b0 shl 16) or (b1 shl 8) or b2) % 100_000
            groups += String.format(Locale.US, "%05d", num)
        }
        return groups.joinToString(" ")
    }

    fun computeFingerprintCells(localId: String, remoteId: String): List<Boolean> {
        val sorted = listOf(localId.trim(), remoteId.trim()).sorted().joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("DHARM-QR-GRID:$sorted".toByteArray(StandardCharsets.UTF_8))
        val cells = ArrayList<Boolean>(64)
        for (i in 0 until 64) {
            val byteVal = digest[i / 8].toInt() and 0xFF
            val bit = (byteVal shr (i % 8)) and 1
            cells += (bit == 1)
        }
        return cells
    }

    fun assessLinkRisk(rawUrl: String): LinkSafetyAssessment {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return LinkSafetyAssessment(LinkRiskLevel.SAFE)
        val lower = trimmed.lowercase(Locale.ROOT)
        val reasons = mutableListOf<String>()

        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("vbscript:") || lower.startsWith("file:")) {
            return LinkSafetyAssessment(LinkRiskLevel.BLOCKED, listOf("Unsafe link scheme blocked"))
        }

        val withScheme = if ("://" in lower) trimmed else "https://$trimmed"
        val afterScheme = withScheme.substringAfter("://")
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringAfterLast('@').substringBefore(':').lowercase(Locale.ROOT)

        if (withScheme.lowercase(Locale.ROOT).startsWith("http://")) {
            reasons += "Unencrypted HTTP connection"
        }
        if ('@' in authority) {
            reasons += "Embedded login/redirect '@' symbol"
        }
        if (host.startsWith("xn--") || ".xn--" in host) {
            reasons += "Look-alike internationalized domain"
        }
        if (Regex("""^\d{1,3}(\.\d{1,3}){3}$""").matches(host)) {
            reasons += "Direct numeric IP address link"
        }
        if (host in shortenerHosts) {
            reasons += "Shortened link hides destination"
        }
        if (suspiciousTlds.any { host.endsWith(it) }) {
            reasons += "High-risk domain extension"
        }

        return when {
            reasons.any { it.contains("blocked", ignoreCase = true) || it.contains("'@' symbol") } ->
                LinkSafetyAssessment(LinkRiskLevel.BLOCKED, reasons)
            reasons.isNotEmpty() -> LinkSafetyAssessment(LinkRiskLevel.CAUTION, reasons)
            else -> LinkSafetyAssessment(LinkRiskLevel.SAFE)
        }
    }

    fun computeSecurityScore(
        appLockEnabled: Boolean,
        twoStepEnabled: Boolean,
        screenshotBlockingGlobal: Boolean,
        securityNotifications: Boolean,
        silenceUnknownCallers: Boolean,
        protectCallIp: Boolean,
        linkSafetyEnabled: Boolean
    ): Int {
        var score = 0
        if (appLockEnabled) score += 25
        if (twoStepEnabled) score += 25
        if (screenshotBlockingGlobal) score += 10
        if (securityNotifications) score += 10
        if (silenceUnknownCallers) score += 10
        if (protectCallIp) score += 10
        if (linkSafetyEnabled) score += 10
        return score
    }

    private fun pbkdf2Hex(plain: String, saltHex: String, iterations: Int = PBKDF2_ITERATIONS): String {
        val spec = javax.crypto.spec.PBEKeySpec(
            plain.toCharArray(),
            saltHex.toByteArray(StandardCharsets.UTF_8),
            iterations,
            256
        )
        val skf = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = skf.generateSecret(spec).encoded
        return bytes.joinToString("") { String.format(Locale.US, "%02x", it) }
    }

    private fun randomSaltHex(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { String.format(Locale.US, "%02x", it) }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { String.format(Locale.US, "%02x", it) }
    }
}
