package com.example.network

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class PincodeInfo(
    val pincode: String,
    val postOffice: String,
    val district: String,
    val state: String,
    val deliveryStatus: String,
    val totalOffices: Int
)

data class CurrencySnapshot(
    val base: String,
    val date: String,
    val rates: List<Pair<String, Double>>
)

data class CityWeather(
    val city: String,
    val temperatureC: Double,
    val windKmh: Double,
    val isDay: Boolean,
    val weatherCode: Int
) {
    fun conditionLabel(): String = when (weatherCode) {
        0 -> "Clear Sky"
        1, 2, 3 -> "Partly Cloudy"
        45, 48 -> "Fog / Mist"
        51, 53, 55, 61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable Conditions"
    }
}

data class CountryInfo(
    val name: String,
    val capital: String,
    val region: String,
    val dialCode: String,
    val currency: String
)

data class GooglePlaceResult(
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val rating: Double? = null,
    val placeId: String = "",
    val source: String = "Google Places API"
)

/**
 * Real REST & Google Maps API client bundled inside Sangam APK.
 * Uses standard HTTPS HttpURLConnection + Android org.json (zero extra APK size overhead).
 * Google Maps Places/Geocoding/Embed APIs read BuildConfig.MAPS_API_KEY injected via AI Studio
 * Secrets, and fall back to public embed/Nominatim search when no key is set yet.
 */
object SangamLiveApiClient {

    val indianCities: List<Triple<String, Double, Double>> = listOf(
        Triple("Ahmedabad", 23.0225, 72.5714),
        Triple("Surat", 21.1702, 72.8311),
        Triple("Mumbai", 19.0760, 72.8777),
        Triple("Delhi", 28.6139, 77.2090),
        Triple("Bengaluru", 12.9716, 77.5946),
        Triple("Jaipur", 26.9124, 75.7873),
        Triple("Pune", 18.5204, 73.8567),
        Triple("Hyderabad", 17.3850, 78.4867),
        Triple("Chennai", 13.0827, 80.2707),
        Triple("Kolkata", 22.5726, 88.3639)
    )

    fun googleMapsApiKeyOrNull(): String? {
        val raw = runCatching { BuildConfig.MAPS_API_KEY }.getOrDefault("").trim()
        return raw.takeIf { it.isNotEmpty() && !it.startsWith("YOUR_") }
    }

    fun isGoogleMapsKeyConfigured(): Boolean = googleMapsApiKeyOrNull() != null

    fun buildGoogleMapsEmbedUrl(query: String): String {
        val enc = URLEncoder.encode(query.ifBlank { "Surat, Gujarat" }, "UTF-8")
        val apiKey = googleMapsApiKeyOrNull()
        return if (apiKey != null) {
            "https://www.google.com/maps/embed/v1/search?key=${URLEncoder.encode(apiKey, "UTF-8")}&q=$enc"
        } else {
            "https://maps.google.com/maps?q=$enc&t=&z=13&ie=UTF8&iwloc=&output=embed"
        }
    }

    private suspend fun httpGet(urlString: String): String = withContext(Dispatchers.IO) {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SangamAndroid/1.0")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { br -> br.readText() } } ?: ""
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from service")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Searches places via Google Places Text Search API when MAPS_API_KEY is configured,
     * and falls back to Nominatim OpenStreetMap search otherwise so Maps search always works.
     */
    suspend fun searchPlaces(query: String): Result<List<GooglePlaceResult>> = runCatching {
        val clean = query.trim()
        require(clean.length >= 2) { "Enter at least 2 characters to search places." }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val apiKey = googleMapsApiKeyOrNull()
        if (apiKey != null) {
            val url = "https://maps.googleapis.com/maps/api/place/textsearch/json?query=$encoded&key=${URLEncoder.encode(apiKey, "UTF-8")}"
            val root = JSONObject(httpGet(url))
            val status = root.optString("status")
            if (status != "OK" && status != "ZERO_RESULTS") {
                throw IllegalStateException(root.optString("error_message", "Google Places API error: $status"))
            }
            val arr = root.optJSONArray("results") ?: JSONArray()
            (0 until minOf(arr.length(), 10)).map { i ->
                val item = arr.getJSONObject(i)
                val loc = item.optJSONObject("geometry")?.optJSONObject("location")
                GooglePlaceResult(
                    name = item.optString("name", "Place"),
                    address = item.optString("formatted_address", clean),
                    lat = loc?.optDouble("lat", 0.0) ?: 0.0,
                    lng = loc?.optDouble("lng", 0.0) ?: 0.0,
                    rating = if (item.has("rating")) item.optDouble("rating") else null,
                    placeId = item.optString("place_id", ""),
                    source = "Google Places API"
                )
            }
        } else {
            val url = "https://nominatim.openstreetmap.org/search?format=json&limit=8&q=$encoded"
            val arr = JSONArray(httpGet(url))
            (0 until arr.length()).map { i ->
                val item = arr.getJSONObject(i)
                val display = item.optString("display_name", clean)
                GooglePlaceResult(
                    name = display.substringBefore(",").ifBlank { clean },
                    address = display,
                    lat = item.optString("lat", "0").toDoubleOrNull() ?: 0.0,
                    lng = item.optString("lon", "0").toDoubleOrNull() ?: 0.0,
                    rating = null,
                    placeId = item.optString("place_id", ""),
                    source = "Public Map Search (Add MAPS_API_KEY in Secrets for Google Places)"
                )
            }
        }
    }

    suspend fun lookupIndianPincode(rawPin: String): Result<PincodeInfo> = runCatching {
        val pin = rawPin.filter(Char::isDigit)
        require(pin.length == 6) { "Enter a valid 6-digit Indian PIN code." }
        val json = httpGet("https://api.postalpincode.in/pincode/$pin")
        val arr = JSONArray(json)
        val root = arr.getJSONObject(0)
        if (root.optString("Status") != "Success") {
            throw IllegalStateException(root.optString("Message", "PIN code not found."))
        }
        val offices = root.getJSONArray("PostOffice")
        val first = offices.getJSONObject(0)
        PincodeInfo(
            pincode = pin,
            postOffice = first.optString("Name", "—"),
            district = first.optString("District", "—"),
            state = first.optString("State", "—"),
            deliveryStatus = first.optString("DeliveryStatus", "—"),
            totalOffices = offices.length()
        )
    }

    suspend fun fetchInrRates(): Result<CurrencySnapshot> = runCatching {
        val json = httpGet("https://api.frankfurter.app/latest?from=INR&to=USD,EUR,GBP,SGD,JPY,AUD")
        val root = JSONObject(json)
        val ratesObj = root.getJSONObject("rates")
        val keys = listOf("USD", "EUR", "GBP", "SGD", "JPY", "AUD")
        val pairs = keys.mapNotNull { code ->
            if (ratesObj.has(code)) code to ratesObj.getDouble(code) else null
        }
        CurrencySnapshot(
            base = root.optString("base", "INR"),
            date = root.optString("date", ""),
            rates = pairs
        )
    }

    suspend fun fetchCityWeather(city: String, lat: Double, lon: Double): Result<CityWeather> = runCatching {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current_weather=true"
        val json = httpGet(url)
        val current = JSONObject(json).getJSONObject("current_weather")
        CityWeather(
            city = city,
            temperatureC = current.optDouble("temperature", 0.0),
            windKmh = current.optDouble("windspeed", 0.0),
            isDay = current.optInt("is_day", 1) == 1,
            weatherCode = current.optInt("weathercode", 0)
        )
    }

    suspend fun lookupCountry(rawQuery: String): Result<CountryInfo> = runCatching {
        val q = rawQuery.trim()
        require(q.length >= 2) { "Enter at least 2 letters of a country name." }
        val encoded = URLEncoder.encode(q, "UTF-8")
        val json = httpGet("https://restcountries.com/v3.1/name/$encoded?fields=name,capital,currencies,idd,region")
        val item = JSONArray(json).getJSONObject(0)
        val name = item.optJSONObject("name")?.optString("common", q) ?: q
        val capital = item.optJSONArray("capital")?.optString(0) ?: "—"
        val region = item.optString("region", "—")
        val idd = item.optJSONObject("idd")
        val root = idd?.optString("root", "") ?: ""
        val suffix = idd?.optJSONArray("suffixes")?.optString(0) ?: ""
        val dialCode = (root + suffix).ifBlank { "—" }
        val currObj = item.optJSONObject("currencies")
        val currKey = currObj?.keys()?.let { if (it.hasNext()) it.next() else null }
        val currName = currKey?.let { currObj.optJSONObject(it)?.optString("name", it) } ?: "—"
        CountryInfo(
            name = name,
            capital = capital,
            region = region,
            dialCode = dialCode,
            currency = if (currKey != null) "$currKey ($currName)" else "—"
        )
    }
}
