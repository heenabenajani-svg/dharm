package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.network.CityWeather
import com.example.network.CountryInfo
import com.example.network.CurrencySnapshot
import com.example.network.GooglePlaceResult
import com.example.network.PincodeInfo
import com.example.network.SangamLiveApiClient
import com.example.ui.theme.LocalPulsePalette
import kotlinx.coroutines.launch

@Composable
fun LiveApiHubCard(
    onShowToast: (String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val scope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableStateOf(0) } // 0=Connected APIs, 1=PIN Code, 2=INR FX, 3=Weather, 4=Country

    var pinDraft by rememberSaveable { mutableStateOf("380001") }
    var pinLoading by remember { mutableStateOf(false) }
    var pinResult by remember { mutableStateOf<PincodeInfo?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    var fxLoading by remember { mutableStateOf(false) }
    var fxResult by remember { mutableStateOf<CurrencySnapshot?>(null) }
    var fxError by remember { mutableStateOf<String?>(null) }

    var selectedCityIdx by rememberSaveable { mutableStateOf(0) }
    var weatherLoading by remember { mutableStateOf(false) }
    var weatherResult by remember { mutableStateOf<CityWeather?>(null) }
    var weatherError by remember { mutableStateOf<String?>(null) }

    var countryDraft by rememberSaveable { mutableStateOf("India") }
    var countryLoading by remember { mutableStateOf(false) }
    var countryResult by remember { mutableStateOf<CountryInfo?>(null) }
    var countryError by remember { mutableStateOf<String?>(null) }

    var mapsQueryDraft by rememberSaveable { mutableStateOf("Surat Railway Station") }
    var mapsLoading by remember { mutableStateOf(false) }
    var mapsResults by remember { mutableStateOf<List<GooglePlaceResult>>(emptyList()) }
    var mapsError by remember { mutableStateOf<String?>(null) }

    val tabs = listOf("All APIs", "Google Maps", "India PIN", "INR Rates", "Weather", "Country")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.hairlineBorder),
        modifier = Modifier.fillMaxWidth().testTag("live_api_hub_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Hub,
                    contentDescription = "Live API Hub",
                    tint = palette.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live API & Connection Center",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "All Firebase, AI, ML Kit, WebRTC & zero-key REST APIs bundled in this APK",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("live_api_tab_$idx")
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    val mapsKeyReady = SangamLiveApiClient.isGoogleMapsKeyConfigured()
                    val statuses = listOf(
                        Triple(
                            "Google Maps API (Places + Embed)",
                            if (mapsKeyReady) "Active • Google Maps API Key Configured" else "Embed Ready • Add MAPS_API_KEY in AI Studio Secrets for Places API",
                            true
                        ),
                        Triple("Firebase AI Logic (Gemini)", "Active • App Check (no API key needed)", true),
                        Triple("Cloud Firestore & Sync", "Active • gen-lang-client-0267724034", true),
                        Triple("Firebase Auth + Google Sign-In", "Active • Credential Manager", true),
                        Triple("Stream WebRTC Calling", "Active • Audio/Video P2P engine", true),
                        Triple("Google ML Kit (Offline)", "Active • QR, OCR, Devanagari, Labels, Face", true),
                        Triple("India Post Pincode API", "Live • Zero-key public REST API", true),
                        Triple("Frankfurter INR FX API", "Live • Zero-key real-time currency rates", true),
                        Triple("Open-Meteo Weather API", "Live • Zero-key city weather", true),
                        Triple("REST Countries Lookup API", "Live • Zero-key dial codes & capitals", true),
                        Triple("SMS OTP / Payment Webhook / TURN", "Requires your backend proxy (never in APK)", false)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        statuses.forEach { (name, detail, ready) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.CloudQueue,
                                        contentDescription = null,
                                        tint = if (ready) palette.primary else palette.warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                                        Text(detail, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Text(
                        text = if (SangamLiveApiClient.isGoogleMapsKeyConfigured())
                            "Using Google Places Text Search API (MAPS_API_KEY active)"
                        else
                            "Using public Map fallback (Add MAPS_API_KEY in AI Studio Secrets to unlock Google Places API)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                    OutlinedTextField(
                        value = mapsQueryDraft,
                        onValueChange = { mapsQueryDraft = it },
                        label = { Text("Search Place, Business or Landmark") },
                        placeholder = { Text("e.g., Surat Textile Market") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("live_api_maps_input")
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                mapsLoading = true; mapsError = null
                                SangamLiveApiClient.searchPlaces(mapsQueryDraft)
                                    .onSuccess { mapsResults = it; onShowToast("Google Maps", "${it.size} place(s) found") }
                                    .onFailure { mapsError = it.message ?: "Maps search failed" }
                                mapsLoading = false
                            }
                        },
                        enabled = !mapsLoading && mapsQueryDraft.trim().length >= 2,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("live_api_maps_btn")
                    ) {
                        Text(if (mapsLoading) "Searching Maps…" else "Search Google Maps API")
                    }
                    mapsError?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.bodySmall) }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        mapsResults.forEach { place ->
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
                                        Text(place.address, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 2)
                                        Text("${place.lat}, ${place.lng}${place.rating?.let { " • ★ $it" } ?: ""}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                    }
                                    val ctx = androidx.compose.ui.platform.LocalContext.current
                                    IconButton(onClick = { openGoogleMapsSearch(ctx, place.name, place.lat, place.lng) }) {
                                        Icon(Icons.Rounded.Directions, "Open in Google Maps", tint = palette.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { pinDraft = it.filter(Char::isDigit).take(6) },
                        label = { Text("6-Digit Indian PIN Code") },
                        placeholder = { Text("e.g., 380001") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("live_api_pin_input")
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                pinLoading = true; pinError = null
                                SangamLiveApiClient.lookupIndianPincode(pinDraft)
                                    .onSuccess { pinResult = it; onShowToast("India Post", "${it.district}, ${it.state}") }
                                    .onFailure { pinError = it.message ?: "Lookup failed" }
                                pinLoading = false
                            }
                        },
                        enabled = !pinLoading && pinDraft.length == 6,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("live_api_pin_btn")
                    ) {
                        Text(if (pinLoading) "Fetching…" else "Lookup PIN Code")
                    }
                    pinError?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.bodySmall) }
                    pinResult?.let { info ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${info.postOffice} (${info.pincode})", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text("District: ${info.district} • State: ${info.state}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                Text("Delivery: ${info.deliveryStatus} • Offices: ${info.totalOffices}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                            }
                        }
                    }
                }

                3 -> {
                    Button(
                        onClick = {
                            scope.launch {
                                fxLoading = true; fxError = null
                                SangamLiveApiClient.fetchInrRates()
                                    .onSuccess { fxResult = it; onShowToast("INR FX", "Updated ${it.date}") }
                                    .onFailure { fxError = it.message ?: "Rate fetch failed" }
                                fxLoading = false
                            }
                        },
                        enabled = !fxLoading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("live_api_fx_btn")
                    ) {
                        Text(if (fxLoading) "Loading Live Rates…" else "Fetch Live INR Exchange Rates")
                    }
                    fxError?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.bodySmall) }
                    fxResult?.let { snap ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("1 INR live rates (${snap.date}):", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            snap.rates.forEach { (code, rate) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.surfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(code, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                        Text(String.format("%.4f (₹%.2f each)", rate, if (rate > 0) 1.0 / rate else 0.0), color = palette.primary, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SangamLiveApiClient.indianCities.forEachIndexed { idx, triple ->
                            FilterChip(
                                selected = selectedCityIdx == idx,
                                onClick = { selectedCityIdx = idx },
                                label = { Text(triple.first, maxLines = 1) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val city = SangamLiveApiClient.indianCities[selectedCityIdx]
                            scope.launch {
                                weatherLoading = true; weatherError = null
                                SangamLiveApiClient.fetchCityWeather(city.first, city.second, city.third)
                                    .onSuccess { weatherResult = it; onShowToast("Weather", "${it.city}: ${it.temperatureC}°C") }
                                    .onFailure { weatherError = it.message ?: "Weather fetch failed" }
                                weatherLoading = false
                            }
                        },
                        enabled = !weatherLoading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("live_api_weather_btn")
                    ) {
                        Text(if (weatherLoading) "Loading Weather…" else "Get Live Weather")
                    }
                    weatherError?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.bodySmall) }
                    weatherResult?.let { w ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${w.city} — ${w.temperatureC}°C", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                Text("${w.conditionLabel()} • Wind ${w.windKmh} km/h • ${if (w.isDay) "Daytime" else "Night"}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }

                5 -> {
                    OutlinedTextField(
                        value = countryDraft,
                        onValueChange = { countryDraft = it },
                        label = { Text("Country Name") },
                        placeholder = { Text("e.g., India, UAE, Singapore") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("live_api_country_input")
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                countryLoading = true; countryError = null
                                SangamLiveApiClient.lookupCountry(countryDraft)
                                    .onSuccess { countryResult = it; onShowToast("Country", "${it.name} (${it.dialCode})") }
                                    .onFailure { countryError = it.message ?: "Country lookup failed" }
                                countryLoading = false
                            }
                        },
                        enabled = !countryLoading && countryDraft.trim().length >= 2,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("live_api_country_btn")
                    ) {
                        Text(if (countryLoading) "Searching…" else "Lookup Country")
                    }
                    countryError?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.bodySmall) }
                    countryResult?.let { c ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${c.name} (${c.dialCode})", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text("Capital: ${c.capital} • Region: ${c.region}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                Text("Currency: ${c.currency}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
