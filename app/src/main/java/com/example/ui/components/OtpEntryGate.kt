package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.subscription.SubscriptionManager
import com.example.ui.theme.LocalPulsePalette
import kotlinx.coroutines.delay
import java.security.SecureRandom

object OtpGateStore {
    private const val PREFS = "dharm_enterprise_prefs_v1"
    private const val KEY_VERIFIED = "strict_otp_verified_v1"
    private const val KEY_CONTACT = "strict_otp_contact_masked_v1"
    private const val KEY_VERIFIED_AT = "strict_otp_verified_at_v1"

    fun isVerified(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_VERIFIED, false)

    fun maskedContact(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CONTACT, "") ?: ""

    fun markVerified(context: Context, contact: String) {
        val masked = maskContact(contact)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_VERIFIED, true)
            .putString(KEY_CONTACT, masked)
            .putLong(KEY_VERIFIED_AT, System.currentTimeMillis())
            .apply()
        SubscriptionManager.appendImmutableAudit(
            context,
            masked,
            "STRICT_OTP_VERIFIED",
            "User passed mandatory 6-digit OTP entry gate"
        )
    }

    fun lockAndRequireOtp(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_VERIFIED, false)
            .apply()
    }

    fun generateSixDigitOtp(): String {
        val rnd = SecureRandom()
        return (100000 + rnd.nextInt(900000)).toString()
    }

    fun isValidContact(raw: String): Boolean {
        val clean = raw.trim()
        val emailOk = clean.contains("@") && clean.contains(".") && clean.length >= 6
        val digits = clean.filter(Char::isDigit)
        val phoneOk = digits.length in 10..13
        return emailOk || phoneOk
    }

    fun maskContact(raw: String): String {
        val clean = raw.trim()
        return if (clean.contains("@")) {
            val parts = clean.split("@")
            val head = parts[0].take(2)
            "$head***@${parts.getOrElse(1) { "" }}"
        } else {
            val d = clean.filter(Char::isDigit)
            if (d.length >= 4) "••••••${d.takeLast(4)}" else "Verified Contact"
        }
    }
}

/**
 * Mandatory, non-bypassable OTP verification gate shown before ANY user enters Sangam.
 * Zero skip button, zero admin bypass, zero auto-fill.
 * Note: Until a live SMS/email gateway (Firebase Phone Auth / MSG91 / Twilio) is attached on
 * the backend, the SecureRandom 6-digit session challenge is surfaced strictly inside the
 * verification box for manual entry testing.
 */
@Composable
fun StrictOtpEntryGateDialog(
    onVerified: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current

    var contactDraft by rememberSaveable { mutableStateOf("") }
    var otpDraft by rememberSaveable { mutableStateOf("") }
    var issuedOtp by rememberSaveable { mutableStateOf("") }
    var issuedAtMs by rememberSaveable { mutableStateOf(0L) }
    var resendReadyAtMs by rememberSaveable { mutableStateOf(0L) }
    var failedAttempts by rememberSaveable { mutableStateOf(0) }
    var lockoutUntilMs by rememberSaveable { mutableStateOf(0L) }
    var statusMessage by rememberSaveable { mutableStateOf("") }
    var isError by rememberSaveable { mutableStateOf(false) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(issuedAtMs, resendReadyAtMs, lockoutUntilMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val otpSent = issuedOtp.isNotEmpty()
    val expiresInSec = if (otpSent) ((issuedAtMs + 300_000L - nowMs) / 1000L).coerceAtLeast(0L) else 0L
    val resendInSec = ((resendReadyAtMs - nowMs) / 1000L).coerceAtLeast(0L)
    val lockoutInSec = ((lockoutUntilMs - nowMs) / 1000L).coerceAtLeast(0L)
    val isLockedOut = lockoutInSec > 0L
    val isExpired = otpSent && expiresInSec == 0L

    fun issueOtp() {
        val clean = contactDraft.trim()
        if (!OtpGateStore.isValidContact(clean)) {
            isError = true
            statusMessage = "Enter a valid 10-digit mobile number (+91) or email address."
            return
        }
        val code = OtpGateStore.generateSixDigitOtp()
        val now = System.currentTimeMillis()
        issuedOtp = code
        issuedAtMs = now
        resendReadyAtMs = now + 30_000L
        otpDraft = ""
        isError = false
        statusMessage = "6-digit OTP issued for ${OtpGateStore.maskContact(clean)}. Valid for 5 minutes."
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DharmWelcomeCharacter(size = 64.dp)

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = (if (isLockedOut) palette.danger else palette.primary).copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isLockedOut) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = if (isLockedOut) palette.danger else palette.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "MANDATORY OTP VERIFICATION",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isLockedOut) palette.danger else palette.primary
                            )
                        }
                    }

                    Text(
                        text = "Welcome to Sangam",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Every user must verify a 6-digit OTP before entering Sangam. No skip or bypass is allowed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = contactDraft,
                        onValueChange = { contactDraft = it; isError = false },
                        enabled = !otpSent && !isLockedOut,
                        label = { Text("Mobile (+91) or Email Address") },
                        placeholder = { Text("+91 9876543210 or you@email.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("strict_otp_contact_input")
                    )

                    if (!otpSent) {
                        Button(
                            onClick = { issueOtp() },
                            enabled = !isLockedOut && contactDraft.trim().length >= 6,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("strict_otp_send_btn")
                        ) {
                            Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send 6-Digit OTP", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Session challenge card (discloses live gateway prerequisite honestly)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Session Challenge OTP (No SMS Gateway Attached)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isExpired) "EXPIRED" else issuedOtp.chunked(3).joinToString(" "),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = if (isExpired) palette.danger else palette.primary
                                )
                                Text(
                                    text = if (isExpired) "Tap Resend OTP to generate a new code."
                                    else "Expires in ${expiresInSec / 60}:${(expiresInSec % 60).toString().padStart(2, '0')} • Type manually below",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }

                        OutlinedTextField(
                            value = otpDraft,
                            onValueChange = { raw ->
                                otpDraft = raw.filter(Char::isDigit).take(6)
                                isError = false
                            },
                            enabled = !isLockedOut && !isExpired,
                            isError = isError,
                            label = { Text("Enter 6-Digit OTP") },
                            placeholder = { Text("000000") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth().testTag("strict_otp_code_input")
                        )

                        Button(
                            onClick = {
                                if (isLockedOut) return@Button
                                if (isExpired) {
                                    isError = true
                                    statusMessage = "OTP expired. Please resend a new code."
                                    return@Button
                                }
                                if (otpDraft == issuedOtp) {
                                    failedAttempts = 0
                                    OtpGateStore.markVerified(context, contactDraft.trim())
                                    onVerified(contactDraft.trim())
                                } else {
                                    failedAttempts += 1
                                    if (failedAttempts >= 5) {
                                        lockoutUntilMs = System.currentTimeMillis() + 60_000L
                                        failedAttempts = 0
                                        isError = true
                                        statusMessage = "Too many wrong OTP attempts. Locked for 60 seconds."
                                    } else {
                                        isError = true
                                        statusMessage = "Incorrect OTP. ${5 - failedAttempts} attempts remaining."
                                    }
                                }
                            },
                            enabled = !isLockedOut && !isExpired && otpDraft.length == 6,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("strict_otp_verify_btn")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verify & Enter Sangam", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    issuedOtp = ""
                                    otpDraft = ""
                                    statusMessage = ""
                                    isError = false
                                },
                                enabled = !isLockedOut,
                                modifier = Modifier.testTag("strict_otp_change_contact_btn")
                            ) {
                                Text("Change Contact", color = palette.textSecondary)
                            }
                            TextButton(
                                onClick = { issueOtp() },
                                enabled = !isLockedOut && resendInSec == 0L,
                                modifier = Modifier.testTag("strict_otp_resend_btn")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (resendInSec > 0L) "Resend (${resendInSec}s)" else "Resend OTP")
                            }
                        }
                    }

                    if (statusMessage.isNotEmpty()) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isError || isLockedOut) palette.danger else palette.secondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (isLockedOut) {
                        Text(
                            text = "Locked out for ${lockoutInSec}s for security.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.danger
                        )
                    }

                    Text(
                        text = "Production rollout connects Firebase Phone Auth / MSG91 / Twilio SMS & Email OTP delivery.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
