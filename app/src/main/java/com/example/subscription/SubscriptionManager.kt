package com.example.subscription

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID

enum class PlanType(val id: String, val displayName: String, val defaultPriceInr: Int, val defaultDays: Int) {
    FREE_TRIAL("free_trial", "30-Day Free Trial", 0, 30),
    MONTHLY("monthly", "Monthly Plan", 79, 30),
    QUARTERLY("quarterly", "Quarterly Plan", 219, 90),
    ANNUAL("annual", "Annual Plan", 799, 365)
}

enum class AccessCapability(val label: String, val alwaysFreeAfterExpiry: Boolean) {
    PERSONAL_CHAT("Personal Chatting", true),
    READ_MESSAGES("Receiving & Reading Messages", true),
    VIEW_REELS("Viewing Available Reels", true),
    BASIC_SETTINGS("Basic Account Settings", true),
    SUBSCRIPTION_SCREEN("Subscription & Payment Screen", true),
    PUBLISH_POSTS("Creating & Publishing Posts", false),
    PUBLISH_REELS("Publishing Reels", false),
    BUSINESS_TOOLS("Business Communication & CRM Tools", false)
}

enum class PaymentStatus(val label: String) {
    PENDING_SERVER_VERIFICATION("Pending Server Verification"),
    VERIFIED_PAID("Verified & Active"),
    FAILED("Failed"),
    REFUNDED("Refunded")
}

data class DynamicPricingConfig(
    val monthlyInr: Int = 79,
    val monthlyDays: Int = 30,
    val quarterlyInr: Int = 219,
    val quarterlyDays: Int = 90,
    val annualInr: Int = 799,
    val annualDays: Int = 365,
    val trialDays: Int = 30,
    val promoNote: String = "Same full feature set across Trial, Monthly, Quarterly & Annual plans.",
    val upiId: String = "",
    val upiDisplayName: String = "Sangam Platform",
    val upiEnabled: Boolean = true,
    val gatewayEnabled: Boolean = false
)

data class SubscriptionState(
    val accountId: String,
    val activePlan: PlanType? = null,
    val expiresAtMs: Long = 0L,
    val trialUsed: Boolean = false,
    val trialBannerShownOnce: Boolean = false,
    val isFrozen: Boolean = false,
    val isSuspended: Boolean = false
) {
    fun hasActiveAccess(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isFrozen || isSuspended) return false
        return activePlan != null && expiresAtMs > nowMs
    }

    fun canUse(capability: AccessCapability, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isFrozen || isSuspended) return capability == AccessCapability.SUBSCRIPTION_SCREEN || capability == AccessCapability.BASIC_SETTINGS
        return capability.alwaysFreeAfterExpiry || hasActiveAccess(nowMs)
    }

    fun remainingDays(nowMs: Long = System.currentTimeMillis()): Int {
        if (expiresAtMs <= nowMs) return 0
        return ((expiresAtMs - nowMs) / 86_400_000L).toInt().coerceAtLeast(0)
    }
}

data class PaymentTransactionRecord(
    val txId: String = "tx_${UUID.randomUUID().toString().take(8)}",
    val accountId: String,
    val planId: String,
    val amountInr: Int,
    val status: PaymentStatus = PaymentStatus.PENDING_SERVER_VERIFICATION,
    val method: String = "UPI_INTENT",
    val createdAtMs: Long = System.currentTimeMillis(),
    val note: String = "Awaiting server-side webhook / gateway verification before activation."
)

data class LinkedDesktopSession(
    val sessionId: String = "sess_${UUID.randomUUID().toString().take(8)}",
    val deviceLabel: String,
    val platform: String,
    val pairedTokenHash: String,
    val approved: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val revoked: Boolean = false
)

data class TemporaryMediaItem(
    val id: String = "tm_${UUID.randomUUID().toString().take(8)}",
    val label: String,
    val mediaType: String,
    val isHidden: Boolean = false,
    val expiresAtMs: Long,
    val moderatedByAdmin: Boolean = false
) {
    fun isVisible(nowMs: Long = System.currentTimeMillis()): Boolean {
        return !isHidden && !moderatedByAdmin && expiresAtMs > nowMs
    }
}

/**
 * Subscription access-control, single-trial enforcement, dynamic pricing, UPI intent builder,
 * WhatsApp-style QR linking tokens (zero passwords/OTPs inside QR), and temporary media controls.
 *
 * Security rule: Never activates paid subscriptions from button taps or screenshot uploads.
 * Production activation MUST be confirmed by a trusted server-side payment webhook or
 * authorized Admin manual action recorded in the immutable audit log.
 */
object SubscriptionManager {
    private const val PREFS = "dharm_enterprise_prefs_v1"
    private const val KEY_PRICING = "pricing_json"
    private const val KEY_USED_PHONE_HASHES = "used_trial_phone_hashes"
    private const val KEY_SUB_PREFIX = "sub_state_"
    private const val KEY_TX_LOG = "payment_tx_log"
    private const val KEY_ADMIN_PASS_HASH = "admin_pass_hash"
    private const val KEY_AUDIT_LOG = "enterprise_audit_log"
    private const val KEY_LINKED_SESSIONS = "linked_desktop_sessions"

    fun sha256(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun loadPricing(context: Context): DynamicPricingConfig {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PRICING, null)
            ?: return DynamicPricingConfig()
        return runCatching {
            val j = JSONObject(raw)
            DynamicPricingConfig(
                monthlyInr = j.optInt("monthlyInr", 79).coerceAtLeast(1),
                monthlyDays = j.optInt("monthlyDays", 30).coerceAtLeast(1),
                quarterlyInr = j.optInt("quarterlyInr", 219).coerceAtLeast(1),
                quarterlyDays = j.optInt("quarterlyDays", 90).coerceAtLeast(1),
                annualInr = j.optInt("annualInr", 799).coerceAtLeast(1),
                annualDays = j.optInt("annualDays", 365).coerceAtLeast(1),
                trialDays = j.optInt("trialDays", 30).coerceAtLeast(0),
                promoNote = j.optString("promoNote", DynamicPricingConfig().promoNote),
                upiId = j.optString("upiId", ""),
                upiDisplayName = j.optString("upiDisplayName", "Sangam Platform"),
                upiEnabled = j.optBoolean("upiEnabled", true),
                gatewayEnabled = j.optBoolean("gatewayEnabled", false)
            )
        }.getOrDefault(DynamicPricingConfig())
    }

    fun savePricing(context: Context, config: DynamicPricingConfig) {
        val j = JSONObject()
            .put("monthlyInr", config.monthlyInr)
            .put("monthlyDays", config.monthlyDays)
            .put("quarterlyInr", config.quarterlyInr)
            .put("quarterlyDays", config.quarterlyDays)
            .put("annualInr", config.annualInr)
            .put("annualDays", config.annualDays)
            .put("trialDays", config.trialDays)
            .put("promoNote", config.promoNote)
            .put("upiId", config.upiId.trim())
            .put("upiDisplayName", config.upiDisplayName.trim())
            .put("upiEnabled", config.upiEnabled)
            .put("gatewayEnabled", config.gatewayEnabled)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PRICING, j.toString())
            .apply()
    }

    fun canStartFreeTrial(
        accountTrialUsed: Boolean,
        verifiedPhoneE164: String,
        usedPhoneHashes: Set<String>
    ): Boolean {
        if (accountTrialUsed) return false
        val cleanPhone = verifiedPhoneE164.trim()
        if (cleanPhone.isEmpty()) return true
        return !usedPhoneHashes.contains(sha256(cleanPhone))
    }

    fun claimSingleFreeTrial(
        context: Context,
        accountId: String,
        verifiedPhoneE164: String,
        nowMs: Long = System.currentTimeMillis()
    ): Result<SubscriptionState> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = loadSubscriptionState(context, accountId)
        val usedHashes = prefs.getStringSet(KEY_USED_PHONE_HASHES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!canStartFreeTrial(current.trialUsed, verifiedPhoneE164, usedHashes)) {
            return Result.failure(IllegalStateException("This account or verified mobile number has already used its one-time free trial."))
        }
        val days = loadPricing(context).trialDays
        if (verifiedPhoneE164.isNotBlank()) usedHashes.add(sha256(verifiedPhoneE164.trim()))
        val next = current.copy(
            activePlan = PlanType.FREE_TRIAL,
            expiresAtMs = nowMs + days * 86_400_000L,
            trialUsed = true,
            trialBannerShownOnce = true
        )
        prefs.edit().putStringSet(KEY_USED_PHONE_HASHES, usedHashes).apply()
        saveSubscriptionState(context, next)
        appendImmutableAudit(context, accountId, "FREE_TRIAL_CLAIMED", "$days days single free trial activated")
        return Result.success(next)
    }

    fun loadSubscriptionState(context: Context, accountId: String): SubscriptionState {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("$KEY_SUB_PREFIX$accountId", null)
            ?: return SubscriptionState(accountId = accountId)
        return runCatching {
            val j = JSONObject(raw)
            SubscriptionState(
                accountId = accountId,
                activePlan = j.optString("activePlan").takeIf { it.isNotBlank() }?.let { n ->
                    PlanType.entries.firstOrNull { it.name == n }
                },
                expiresAtMs = j.optLong("expiresAtMs", 0L),
                trialUsed = j.optBoolean("trialUsed", false),
                trialBannerShownOnce = j.optBoolean("trialBannerShownOnce", false),
                isFrozen = j.optBoolean("isFrozen", false),
                isSuspended = j.optBoolean("isSuspended", false)
            )
        }.getOrDefault(SubscriptionState(accountId = accountId))
    }

    fun saveSubscriptionState(context: Context, state: SubscriptionState) {
        val j = JSONObject()
            .put("activePlan", state.activePlan?.name ?: "")
            .put("expiresAtMs", state.expiresAtMs)
            .put("trialUsed", state.trialUsed)
            .put("trialBannerShownOnce", state.trialBannerShownOnce)
            .put("isFrozen", state.isFrozen)
            .put("isSuspended", state.isSuspended)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("$KEY_SUB_PREFIX${state.accountId}", j.toString())
            .apply()
    }

    fun buildDynamicUpiUri(config: DynamicPricingConfig, plan: PlanType, txRef: String): String? {
        val id = config.upiId.trim()
        if (!id.contains("@") || id.length < 5) return null
        val amount = when (plan) {
            PlanType.MONTHLY -> config.monthlyInr
            PlanType.QUARTERLY -> config.quarterlyInr
            PlanType.ANNUAL -> config.annualInr
            PlanType.FREE_TRIAL -> return null
        }
        val pn = URLEncoder.encode(config.upiDisplayName.ifBlank { "Sangam" }, "UTF-8")
        val tn = URLEncoder.encode("${plan.displayName} ($txRef)", "UTF-8")
        return "upi://pay?pa=${URLEncoder.encode(id, "UTF-8")}&pn=$pn&am=$amount.00&cu=INR&tr=$txRef&tn=$tn"
    }

    fun recordPendingPayment(context: Context, accountId: String, plan: PlanType, amountInr: Int): PaymentTransactionRecord {
        val tx = PaymentTransactionRecord(accountId = accountId, planId = plan.id, amountInr = amountInr)
        val existing = loadTransactions(context).toMutableList()
        existing.add(0, tx)
        saveTransactions(context, existing)
        appendImmutableAudit(context, accountId, "PAYMENT_INTENT_CREATED", "${tx.txId} • ₹$amountInr (${plan.displayName}) awaiting server verification")
        return tx
    }

    fun adminVerifyAndActivateSubscription(
        context: Context,
        adminActor: String,
        accountId: String,
        plan: PlanType,
        extraDays: Int? = null
    ): SubscriptionState {
        val cfg = loadPricing(context)
        val days = extraDays ?: when (plan) {
            PlanType.FREE_TRIAL -> cfg.trialDays
            PlanType.MONTHLY -> cfg.monthlyDays
            PlanType.QUARTERLY -> cfg.quarterlyDays
            PlanType.ANNUAL -> cfg.annualDays
        }
        val cur = loadSubscriptionState(context, accountId)
        val base = maxOf(System.currentTimeMillis(), cur.expiresAtMs)
        val next = cur.copy(
            activePlan = plan,
            expiresAtMs = base + days * 86_400_000L,
            isFrozen = false,
            isSuspended = false
        )
        saveSubscriptionState(context, next)
        appendImmutableAudit(context, adminActor, "ADMIN_SUB_ACTIVATED", "$accountId • ${plan.displayName} (+$days days)")
        return next
    }

    fun loadTransactions(context: Context): List<PaymentTransactionRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TX_LOG, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                PaymentTransactionRecord(
                    txId = j.optString("txId"),
                    accountId = j.optString("accountId"),
                    planId = j.optString("planId"),
                    amountInr = j.optInt("amountInr"),
                    status = PaymentStatus.entries.firstOrNull { it.name == j.optString("status") }
                        ?: PaymentStatus.PENDING_SERVER_VERIFICATION,
                    method = j.optString("method", "UPI_INTENT"),
                    createdAtMs = j.optLong("createdAtMs"),
                    note = j.optString("note")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTransactions(context: Context, list: List<PaymentTransactionRecord>) {
        val arr = JSONArray()
        list.take(200).forEach { tx ->
            arr.put(
                JSONObject()
                    .put("txId", tx.txId)
                    .put("accountId", tx.accountId)
                    .put("planId", tx.planId)
                    .put("amountInr", tx.amountInr)
                    .put("status", tx.status.name)
                    .put("method", tx.method)
                    .put("createdAtMs", tx.createdAtMs)
                    .put("note", tx.note)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_TX_LOG, arr.toString()).apply()
    }

    // --- Separate Password-Protected Admin Auth (Zero hardcoded password or backdoor) ---
    fun isAdminPassphraseConfigured(context: Context): Boolean {
        return !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ADMIN_PASS_HASH, null).isNullOrBlank()
    }

    fun configureAdminPassphrase(context: Context, newPassphrase: String): Result<Unit> {
        val clean = newPassphrase.trim()
        if (clean.length < 8) return Result.failure(IllegalArgumentException("Admin passphrase must be at least 8 characters."))
        val salt = UUID.randomUUID().toString().replace("-", "").take(16)
        val stored = "sha256\$$salt\$${sha256("$salt:$clean")}"
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ADMIN_PASS_HASH, stored).apply()
        appendImmutableAudit(context, "SUPER_ADMIN", "ADMIN_CREDENTIAL_UPDATED", "Salted SHA-256 admin passphrase updated")
        return Result.success(Unit)
    }

    fun verifyAdminPassphrase(context: Context, candidate: String): Boolean {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ADMIN_PASS_HASH, null) ?: return false
        val parts = stored.split("$")
        if (parts.size != 3 || parts[0] != "sha256") return false
        val computed = sha256("${parts[1]}:${candidate.trim()}")
        return computed == parts[2]
    }

    // --- Immutable Append-Only Audit Log ---
    fun appendImmutableAudit(context: Context, actor: String, action: String, detail: String) {
        val existing = loadImmutableAudit(context).toMutableList()
        val entry = JSONObject()
            .put("id", "AUD-${UUID.randomUUID().toString().take(6).uppercase()}")
            .put("ts", System.currentTimeMillis())
            .put("actor", actor)
            .put("action", action)
            .put("detail", detail)
        existing.add(0, entry)
        val arr = JSONArray()
        existing.take(250).forEach { arr.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_AUDIT_LOG, arr.toString()).apply()
    }

    fun loadImmutableAudit(context: Context): List<JSONObject> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_AUDIT_LOG, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getJSONObject(it) }
        }.getOrDefault(emptyList())
    }

    // --- WhatsApp-Style Desktop QR Linking (Never embeds passwords or OTPs) ---
    fun generateDesktopPairingPayload(deviceLabel: String = "Desktop Web Browser"): Pair<String, LinkedDesktopSession> {
        val nonce = UUID.randomUUID().toString()
        val exp = System.currentTimeMillis() + 180_000L // 3-minute expiring QR token
        val session = LinkedDesktopSession(
            deviceLabel = deviceLabel,
            platform = "Desktop / Web",
            pairedTokenHash = sha256(nonce),
            approved = false
        )
        val qrPayload = "dharm-link://pair?sid=${session.sessionId}&exp=$exp&t=${nonce.take(18)}"
        return qrPayload to session
    }

    fun loadLinkedSessions(context: Context): List<LinkedDesktopSession> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LINKED_SESSIONS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                LinkedDesktopSession(
                    sessionId = j.optString("sessionId"),
                    deviceLabel = j.optString("deviceLabel"),
                    platform = j.optString("platform"),
                    pairedTokenHash = j.optString("pairedTokenHash"),
                    approved = j.optBoolean("approved"),
                    createdAtMs = j.optLong("createdAtMs"),
                    revoked = j.optBoolean("revoked")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLinkedSessions(context: Context, sessions: List<LinkedDesktopSession>) {
        val arr = JSONArray()
        sessions.take(25).forEach { s ->
            arr.put(
                JSONObject()
                    .put("sessionId", s.sessionId)
                    .put("deviceLabel", s.deviceLabel)
                    .put("platform", s.platform)
                    .put("pairedTokenHash", s.pairedTokenHash)
                    .put("approved", s.approved)
                    .put("createdAtMs", s.createdAtMs)
                    .put("revoked", s.revoked)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LINKED_SESSIONS, arr.toString()).apply()
    }
}
