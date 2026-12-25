package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.model.UniversalCatalog
import com.example.model.UserAreaProfile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.UUID

data class SavedRoleMapPin(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val roleLabel: String,
    val queryOrAddress: String,
    val phone: String = ""
)

fun openGoogleMapsSearch(context: Context, query: String, lat: Double? = null, lng: Double? = null) {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val geoUri = if (lat != null && lng != null) {
        Uri.parse("geo:$lat,$lng?q=$encoded")
    } else {
        Uri.parse("geo:0,0?q=$encoded")
    }
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(mapIntent)
    }.onFailure {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

private fun roleMapSearchPhrase(roleId: String, customRole: String): String = when (roleId) {
    "teacher" -> "schools coaching classes tutors"
    "owner" -> "business offices headquarters"
    "distributor" -> "wholesale distributors dealers depot"
    "retailer" -> "shops stores supermarkets"
    "student" -> "colleges universities libraries"
    "doctor" -> "clinics hospitals pharmacies"
    "farmer" -> "mandi agriculture seeds dairy market"
    "creator" -> "photography video studio coworking"
    "engineer" -> "IT offices software companies engineers"
    "realestate" -> "real estate builders property offices"
    "logistics" -> "transport courier logistics hub"
    "hospitality" -> "restaurants cafes hotels catering"
    "finance" -> "banks chartered accountants tax offices"
    "artisan" -> "electrician plumber repair service tailors"
    "community" -> "community center NGO hall"
    "family" -> "parks family restaurants temples"
    else -> customRole.ifBlank { "local services" }
}

@SuppressLint("MissingPermission", "SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleGoogleMapsModal(
    areaProfile: UserAreaProfile,
    initialQuery: String = "",
    onDismiss: () -> Unit,
    onSharePinToChat: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    onToast: (String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current

    var selectedRoleId by rememberSaveable { mutableStateOf(if (initialQuery.isNotBlank()) "custom" else areaProfile.primaryRoleId) }
    var customRoleQuery by rememberSaveable { mutableStateOf(initialQuery.ifBlank { areaProfile.customRoleTitle }) }
    var areaInput by rememberSaveable { mutableStateOf(areaProfile.displayArea.takeUnless { it == "Global / Anywhere" } ?: "Surat, Gujarat") }
    var gpsLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var gpsLng by rememberSaveable { mutableStateOf<Double?>(null) }
    var pinName by rememberSaveable { mutableStateOf("") }
    var pinPhone by rememberSaveable { mutableStateOf("") }
    var showAddPinForm by rememberSaveable { mutableStateOf(false) }
    val savedPins = remember { mutableStateListOf<SavedRoleMapPin>() }
    var placesLoading by remember { mutableStateOf(false) }
    var placesError by remember { mutableStateOf<String?>(null) }
    var placesResults by remember { mutableStateOf<List<com.example.network.GooglePlaceResult>>(emptyList()) }
    val scope = rememberCoroutineScope()

    fun readLastKnownGps() {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            val loc = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }
            if (loc != null) {
                gpsLat = loc.latitude
                gpsLng = loc.longitude
                areaInput = String.format("%.4f, %.4f", loc.latitude, loc.longitude)
                onToast("GPS Locked", "Showing live Google Map around your device location")
            } else {
                onToast("GPS Searching", "Turn on device Location or type your city/area")
            }
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) readLastKnownGps()
        else onToast("Location Optional", "You can still search any city, PIN, or role on Google Maps")
    }

    val activeRole = remember(selectedRoleId, customRoleQuery) {
        if (selectedRoleId == "custom" && customRoleQuery.isNotBlank()) {
            UniversalCatalog.buildCustomRoleTemplate(customRoleQuery, areaInput)
        } else {
            UniversalCatalog.roleById(selectedRoleId)
        }
    }
    val rolePhrase = remember(selectedRoleId, customRoleQuery) {
        roleMapSearchPhrase(selectedRoleId, customRoleQuery)
    }
    val fullMapQuery = remember(rolePhrase, areaInput) {
        "$rolePhrase near ${areaInput.ifBlank { "Surat" }}"
    }
    val embedUrl = remember(fullMapQuery) {
        com.example.network.SangamLiveApiClient.buildGoogleMapsEmbedUrl(fullMapQuery)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 780.dp)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Map, "Google Maps Finder", tint = palette.primary)
                        }
                        Column {
                            Text("Google Maps • All Roles", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Text("Find teachers, owners, distributors & any role nearby", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close maps", tint = palette.textMuted)
                    }
                }
            }

            // Role selector chips (ALL 16 roles!)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(UniversalCatalog.roles, key = { it.id }) { role ->
                        FilterChip(
                            selected = selectedRoleId == role.id,
                            onClick = { selectedRoleId = role.id },
                            label = { Text("${role.emoji} ${role.shortTitle}") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Area Search + GPS Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = areaInput,
                        onValueChange = { areaInput = it },
                        label = { Text("City / Area / PIN / Address") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, null, tint = palette.primary) },
                        modifier = Modifier.weight(1f).testTag("role_map_area_input")
                    )
                    IconButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                readLastKnownGps()
                            } else {
                                locationPermLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                )
                            }
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.primary.copy(alpha = 0.18f))
                            .testTag("role_map_gps_btn")
                    ) {
                        Icon(Icons.Rounded.MyLocation, "Use my GPS location", tint = palette.primary)
                    }
                }
            }

            // Live Embedded Google Maps WebView
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                                loadUrl(embedUrl)
                            }
                        },
                        update = { webView ->
                            if (webView.tag != embedUrl) {
                                webView.tag = embedUrl
                                webView.loadUrl(embedUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Direct Google Maps Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { openGoogleMapsSearch(context, fullMapQuery, gpsLat, gpsLng) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_google_maps_app_btn")
                    ) {
                        Icon(Icons.Rounded.Directions, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Google Maps", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val enc = URLEncoder.encode(fullMapQuery, "UTF-8")
                            onSharePinToChat("📍 ${activeRole.emoji} ${activeRole.title} near $areaInput\nhttps://www.google.com/maps/search/?api=1&query=$enc")
                            onToast("Map Link Sent", "Shared Google Maps search to active chat")
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("share_map_link_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }

            // Google Places API / Geocoding Live Results
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                placesLoading = true
                                placesError = null
                                com.example.network.SangamLiveApiClient.searchPlaces(fullMapQuery)
                                    .onSuccess { placesResults = it }
                                    .onFailure { placesError = it.message ?: "Places lookup failed" }
                                placesLoading = false
                            }
                        },
                        enabled = !placesLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fetch_places_api_btn")
                    ) {
                        Icon(Icons.Rounded.TravelExplore, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (placesLoading) "Searching Places…" else "Fetch Google Places API List")
                    }
                    placesError?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.labelSmall) }
                    placesResults.forEach { place ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(place.name, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text(place.address, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${place.source}${place.rating?.let { " • ★ $it" } ?: ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary
                                    )
                                }
                                IconButton(onClick = { openGoogleMapsSearch(context, place.name, place.lat, place.lng) }) {
                                    Icon(Icons.Rounded.Directions, "Navigate to place", tint = palette.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Save Custom Role Pin Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Saved Role Pins (${savedPins.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    TextButton(onClick = { showAddPinForm = !showAddPinForm }) {
                        Icon(if (showAddPinForm) Icons.Rounded.ExpandLess else Icons.Rounded.AddLocationAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showAddPinForm) "Hide" else "Pin Place")
                    }
                }
                if (showAddPinForm) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pinName,
                                onValueChange = { pinName = it },
                                label = { Text("Name (e.g. Patel Distributor / Modern School)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pinPhone,
                                onValueChange = { pinPhone = it },
                                label = { Text("Phone Number (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (pinName.isNotBlank()) {
                                        savedPins.add(
                                            0,
                                            SavedRoleMapPin(
                                                name = pinName.trim(),
                                                roleLabel = "${activeRole.emoji} ${activeRole.shortTitle}",
                                                queryOrAddress = "${pinName.trim()}, $areaInput",
                                                phone = pinPhone.trim()
                                            )
                                        )
                                        pinName = ""
                                        pinPhone = ""
                                        showAddPinForm = false
                                        onToast("Pin Saved", "Added to your role map directory")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Pin on Map")
                            }
                        }
                    }
                }
            }

            if (savedPins.isNotEmpty()) {
                items(savedPins, key = { it.id }) { pin ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Place, null, tint = palette.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pin.name, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text("${pin.roleLabel} • ${pin.queryOrAddress}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (pin.phone.isNotBlank()) {
                                    Text(pin.phone, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.secondary)
                                }
                            }
                            if (pin.phone.isNotBlank()) {
                                IconButton(onClick = { onDialPhone(pin.phone) }) {
                                    Icon(Icons.Rounded.Call, "Call pin", tint = Color(0xFF25D366))
                                }
                            }
                            IconButton(onClick = { openGoogleMapsSearch(context, pin.queryOrAddress) }) {
                                Icon(Icons.Rounded.Directions, "Navigate", tint = palette.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
