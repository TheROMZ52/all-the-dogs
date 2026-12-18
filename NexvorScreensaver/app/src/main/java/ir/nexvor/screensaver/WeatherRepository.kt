package ir.nexvor.screensaver

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

data class WeatherSnapshot(
    val temperature: String,
    val description: String,
    val humidity: String
)

object WeatherRepository {
    private const val PREFS = "nexvor"
    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val API_BASE = "https://weather.runama.com/api/weather.php"
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun load(context: Context, city: String, callback: (WeatherSnapshot?) -> Unit) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedAt = prefs.getLong("weather_cached_at", 0L)
        val cachedCity = prefs.getString("weather_cached_city", "")
        val cached = readCache(prefs)
        val age = System.currentTimeMillis() - cachedAt

        if (cached != null && cachedCity == city && age in 0 until CACHE_TTL_MS) {
            callback(cached)
            return
        }

        executor.execute {
            val result = runCatching { request(city) }.getOrNull()
            if (result != null) {
                prefs.edit()
                    .putString("weather_temperature", result.temperature)
                    .putString("weather_description", result.description)
                    .putString("weather_humidity", result.humidity)
                    .putString("weather_cached_city", city)
                    .putLong("weather_cached_at", System.currentTimeMillis())
                    .apply()
            }
            mainHandler.post { callback(result ?: cached?.takeIf { cachedCity == city }) }
        }
    }

    private fun readCache(prefs: android.content.SharedPreferences): WeatherSnapshot? {
        val temperature = prefs.getString("weather_temperature", null) ?: return null
        val description = prefs.getString("weather_description", "نامشخص") ?: "نامشخص"
        val humidity = prefs.getString("weather_humidity", "") ?: ""
        return WeatherSnapshot(temperature, description, humidity)
    }

    private fun request(city: String): WeatherSnapshot {
        require(city.isNotBlank()) { "City is empty" }
        val encodedCity = URLEncoder.encode(city, "UTF-8")
        val url = URL(API_BASE + "?q=" + encodedCity + "&include=current&units=metric")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 9000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Nexvor-Screensaver/1.1")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Weather API HTTP " + code)
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (body.length > 1024 * 1024) error("Weather response is too large")
            val root = JSONObject(body)
            val current = root.optJSONObject("current") ?: error("Missing current weather")
            val temperature = current.optDouble("temperature", Double.NaN)
            if (temperature.isNaN()) error("Missing temperature")
            val description = current.optString("description_fa", "وضعیت نامشخص")
            val humidityValue = current.opt("humidity")
            val humidity = if (humidityValue == null || humidityValue == JSONObject.NULL) "" else humidityValue.toString()
            return WeatherSnapshot(
                temperature.toInt().toString() + "°",
                description.ifBlank { "وضعیت نامشخص" },
                humidity
            )
        } finally {
            connection.disconnect()
        }
    }
}