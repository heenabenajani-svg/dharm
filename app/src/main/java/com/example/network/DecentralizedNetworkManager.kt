package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import java.security.MessageDigest
import java.util.UUID

enum class CommunicationRoute(val label: String, val description: String) {
    DIRECT_P2P(
        "Direct P2P (WebRTC)",
        "Device-to-device DTLS-SRTP media & data channel when NAT traversal succeeds."
    ),
    TEMPORARY_ENCRYPTED_RELAY(
        "Encrypted Relay (TURN)",
        "Temporary relayed packets only when symmetric NAT/firewalls block direct P2P."
    ),
    PERSISTENT_SYNC(
        "Optional Cloud Sync",
        "User-consented Firebase Firestore sync for cross-device account features."
    ),
    LOCAL_DEVICE_ONLY(
        "Local Device Storage",
        "Offline-first scoped storage & outbound queue kept strictly on this device."
    )
}

data class DecentralizedNetworkSnapshot(
    val peerFingerprint: String,
    val transportLabel: String,
    val isOnline: Boolean,
    val activeRoute: CommunicationRoute,
    val stunServer: String,
    val customTurnRelay: String,
    val qualityLabel: String,
    val tradeOffNote: String
)

object DecentralizedNetworkManager {
    private const val PREF_NAME = "dharm_p2p_identity"
    private const val KEY_PEER_SEED = "peer_seed"
    private const val KEY_TURN_RELAY = "custom_turn_relay"
    const val DEFAULT_STUN = "stun:stun.l.google.com:19302"

    fun getOrCreatePeerFingerprint(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val seed = prefs.getString(KEY_PEER_SEED, null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(KEY_PEER_SEED, it).apply()
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString(":") { "%02X".format(it) }
    }

    fun getCustomTurnRelay(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TURN_RELAY, "").orEmpty()
    }

    fun saveCustomTurnRelay(context: Context, relayUrl: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TURN_RELAY, relayUrl.trim())
            .apply()
    }

    fun inspectNetwork(context: Context, preferCloudSync: Boolean = false): DecentralizedNetworkSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            else -> "Network"
        }
        val turn = getCustomTurnRelay(context)
        val route = when {
            !isOnline -> CommunicationRoute.LOCAL_DEVICE_ONLY
            preferCloudSync -> CommunicationRoute.PERSISTENT_SYNC
            turn.isNotBlank() -> CommunicationRoute.TEMPORARY_ENCRYPTED_RELAY
            else -> CommunicationRoute.DIRECT_P2P
        }
        val quality = when {
            !isOnline -> "Offline Queue Active"
            caps != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                val downKbps = caps.linkDownstreamBandwidthKbps
                when {
                    downKbps >= 10_000 -> "Strong (${downKbps / 1000} Mbps est.)"
                    downKbps >= 2_000 -> "Good (${downKbps / 1000} Mbps est.)"
                    else -> "Constrained ($downKbps kbps est.)"
                }
            }
            else -> "Connected ($transport)"
        }
        return DecentralizedNetworkSnapshot(
            peerFingerprint = getOrCreatePeerFingerprint(context),
            transportLabel = transport,
            isOnline = isOnline,
            activeRoute = route,
            stunServer = DEFAULT_STUN,
            customTurnRelay = turn,
            qualityLabel = quality,
            tradeOffNote = "Direct P2P works best on open NAT/Wi-Fi. Global discovery and strict firewalls still require minimal signaling/STUN or an optional TURN relay; offline messages remain queued locally."
        )
    }
}
