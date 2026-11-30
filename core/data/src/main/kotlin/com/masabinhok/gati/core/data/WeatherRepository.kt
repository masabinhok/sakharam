package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Weather right now, plus the chance of rain in the next 3 hours. */
data class Weather(
    val temperatureC: Double,
    val code: Int,
    val windKmh: Double,
    val rainChancePct: Int,
    val fetchedAt: Instant,
) {
    /** Rain, drizzle, showers or thunderstorm (WMO codes). */
    val isWet: Boolean get() = code in 51..67 || code in 80..82 || code >= 95
    val isStorm: Boolean get() = code >= 95
}

/**
 * Weather before a ride, from Open-Meteo (free, no account, no API key).
 * Only used when online; cached for an hour. Offline, the app simply hides it.
 * Only the rounded location (about 1 km) is sent.
 */
@Singleton
class WeatherRepository @Inject constructor() {
    private var cache: Pair<LatLng, Weather>? = null

    suspend fun current(at: LatLng): Weather? = withContext(Dispatchers.IO) {
        cache?.let { (where, w) ->
            if (Instant.now().epochSecond - w.fetchedAt.epochSecond < 3600 && kotlin.math.abs(where.lat - at.lat) < 0.05) return@withContext w
        }
        runCatching {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code,wind_speed_10m&hourly=precipitation_probability&forecast_hours=3&timezone=auto",
                at.lat, at.lng,
            )
            val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 6_000; readTimeout = 6_000 }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val current = json.getJSONObject("current")
            val rain = json.optJSONObject("hourly")?.optJSONArray("precipitation_probability")
            val maxRain = (0 until (rain?.length() ?: 0)).maxOfOrNull { rain!!.optInt(it) } ?: 0
            Weather(current.getDouble("temperature_2m"), current.getInt("weather_code"), current.getDouble("wind_speed_10m"), maxRain, Instant.now())
        }.getOrNull()?.also { cache = at to it }
    }
}
