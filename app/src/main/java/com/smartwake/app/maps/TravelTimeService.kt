package com.smartwake.app.maps

import com.smartwake.app.BuildConfig
import com.smartwake.app.data.PlaceResult
import com.smartwake.app.data.TravelEstimate
import com.smartwake.app.data.TravelMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Calculates live travel time using:
 * 1) Google Maps Routes API v2 (with live TRAFFIC_AWARE routing) when an API key is configured.
 * 2) OpenStreetMap OSRM routing (free, no key needed) as automatic fallback.
 * 3) Haversine distance + Egypt urban traffic heuristic if offline.
 */
class TravelTimeService(
    private val userApiKeyProvider: () -> String = { "" }
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private fun resolveApiKey(): String {
        val fromUser = userApiKeyProvider().trim()
        return if (fromUser.isNotEmpty()) fromUser else BuildConfig.GOOGLE_MAPS_API_KEY.trim()
    }

    suspend fun searchPlaces(query: String): List<PlaceResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext POPULAR_EGYPT_PLACES

        // Try OpenStreetMap Nominatim (supports Arabic queries well without requiring a key)
        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=json&limit=6&accept-language=ar&countrycodes=eg&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SmartWakeAndroid/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching emptyList()
                val arr = JSONArray(response.body?.string().orEmpty())
                val list = mutableListOf<PlaceResult>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val display = obj.optString("display_name")
                    val name = obj.optString("name").ifBlank { display.substringBefore(",") }
                    val subtitle = display.substringAfter(",", "").trim()
                        .split(",").take(2).joinToString("، ")
                    list += PlaceResult(
                        name = name,
                        subtitle = subtitle.ifBlank { "مصر" },
                        lat = obj.optDouble("lat"),
                        lng = obj.optDouble("lon")
                    )
                }
                list
            }
        }.getOrNull().takeIf { !it.isNullOrEmpty() }
            ?: POPULAR_EGYPT_PLACES.filter {
                it.name.contains(trimmed, ignoreCase = true) ||
                    it.subtitle.contains(trimmed, ignoreCase = true)
            }.ifEmpty { POPULAR_EGYPT_PLACES }
    }

    suspend fun estimateTravelTime(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: TravelMode
    ): TravelEstimate = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey()
        if (apiKey.isNotEmpty()) {
            fetchGoogleRoutes(originLat, originLng, destLat, destLng, mode, apiKey)?.let {
                return@withContext it
            }
        }

        // Free fallback: OSRM routing server
        fetchOsrmRoute(originLat, originLng, destLat, destLng, mode)?.let {
            return@withContext it
        }

        // Offline heuristic fallback
        offlineEstimate(originLat, originLng, destLat, destLng, mode)
    }

    private fun fetchGoogleRoutes(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: TravelMode,
        apiKey: String
    ): TravelEstimate? = runCatching {
        val bodyJson = JSONObject().apply {
            put("origin", JSONObject().put("location", JSONObject().put("latLng",
                JSONObject().put("latitude", originLat).put("longitude", originLng))))
            put("destination", JSONObject().put("location", JSONObject().put("latLng",
                JSONObject().put("latitude", destLat).put("longitude", destLng))))
            put("travelMode", mode.googleMode)
            if (mode == TravelMode.DRIVE) {
                put("routingPreference", "TRAFFIC_AWARE")
            }
            put("languageCode", "ar")
        }

        val request = Request.Builder()
            .url("https://routes.googleapis.com/directions/v2:computeRoutes")
            .header("X-Goog-Api-Key", apiKey)
            .header("X-Goog-FieldMask", "routes.duration,routes.staticDuration,routes.distanceMeters")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            val root = JSONObject(response.body?.string().orEmpty())
            val route = root.optJSONArray("routes")?.optJSONObject(0) ?: return@runCatching null
            val durationSec = parseGoogleDurationSeconds(route.optString("duration"))
            val staticSec = parseGoogleDurationSeconds(route.optString("staticDuration")).let {
                if (it > 0) it else durationSec
            }
            val distanceKm = route.optDouble("distanceMeters", 0.0) / 1000.0
            TravelEstimate(
                durationMinutes = max(1, (durationSec / 60.0).roundToInt()),
                staticDurationMinutes = max(1, (staticSec / 60.0).roundToInt()),
                distanceKm = distanceKm,
                source = "خرائط جوجل (لايف)"
            )
        }
    }.getOrNull()

    private fun fetchOsrmRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: TravelMode
    ): TravelEstimate? = runCatching {
        val url = "https://router.project-osrm.org/route/v1/${mode.osrmProfile}/" +
            "$originLng,$originLat;$destLng,$destLat?overview=false"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SmartWakeAndroid/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            val root = JSONObject(response.body?.string().orEmpty())
            val route = root.optJSONArray("routes")?.optJSONObject(0) ?: return@runCatching null
            val durationSec = route.optDouble("duration", 0.0)
            val distanceKm = route.optDouble("distance", 0.0) / 1000.0
            val baseMinutes = max(1, (durationSec / 60.0).roundToInt())
            // Light traffic buffer when using non-traffic OSRM feed
            val estimatedMinutes = when (mode) {
                TravelMode.DRIVE -> (baseMinutes * 1.18).roundToInt()
                TravelMode.TRANSIT -> (baseMinutes * 1.45).roundToInt()
                TravelMode.WALK -> baseMinutes
            }
            TravelEstimate(
                durationMinutes = estimatedMinutes,
                staticDurationMinutes = baseMinutes,
                distanceKm = distanceKm,
                source = "خرائط OpenStreetMap"
            )
        }
    }.getOrNull()

    private fun offlineEstimate(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: TravelMode
    ): TravelEstimate {
        val straightKm = haversineKm(originLat, originLng, destLat, destLng)
        val roadKm = max(0.5, straightKm * 1.28)
        val baseMinutes = max(3, ((roadKm / mode.avgSpeedKmh) * 60.0).roundToInt())
        val delay = if (mode == TravelMode.DRIVE) (baseMinutes * 0.2).roundToInt() else 0
        return TravelEstimate(
            durationMinutes = baseMinutes + delay,
            staticDurationMinutes = baseMinutes,
            distanceKm = roadKm,
            source = "تقدير محلي (بدون نت)"
        )
    }

    private fun parseGoogleDurationSeconds(value: String): Double {
        return value.removeSuffix("s").toDoubleOrNull() ?: 0.0
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    companion object {
        val POPULAR_EGYPT_PLACES = listOf(
            PlaceResult("التجمع الخامس", "القاهرة الجديدة", 30.0074, 31.4913),
            PlaceResult("ميدان التحرير", "وسط البلد، القاهرة", 30.0444, 31.2357),
            PlaceResult("مدينة نصر", "القاهرة", 30.0511, 31.3656),
            PlaceResult("القرية الذكية", "طريق إسكندرية الصحراوي", 30.0725, 31.0185),
            PlaceResult("الشيخ زايد", "الجيزة", 30.0454, 30.9854),
            PlaceResult("المعادي", "القاهرة", 29.9602, 31.2569),
            PlaceResult("مطار القاهرة الدولي", "مصر الجديدة", 30.1127, 31.4000),
            PlaceResult("مكتبة الإسكندرية", "الإسكندرية", 31.2089, 29.9092)
        )
    }
}
