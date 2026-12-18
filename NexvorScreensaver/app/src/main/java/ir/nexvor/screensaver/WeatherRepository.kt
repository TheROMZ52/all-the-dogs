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
    val humidity: String,
    val feelsLike: String = "",
    val windSpeed: String = ""
)

object WeatherRepository {
    private const val PREFS = "nexvor"
    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val API_BASE = "https://weather.runama.com/api/weather.php"
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun load(
        context: Context,
        city: String,
        forceRefresh: Boolean = false,
        callback: (WeatherSnapshot?) -> Unit
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedAt = prefs.getLong("weather_cached_at", 0L)
        val cachedCity = prefs.getString("weather_cached_city", "")
        val cached = readCache(prefs)
        val age = System.currentTimeMillis() - cachedAt

        if (!forceRefresh && cached != null && cachedCity == city && age in 0 until CACHE_TTL_MS) {
            callback(cached)
            return
        }

        executor.execute {
            val result = try {
                request(city).also {
                    prefs.edit()
                        .putString("weather_temperature", it.temperature)
                        .putString("weather_description", it.description)
                        .putString("weather_humidity", it.humidity)
                        .putString("weather_feels_like", it.feelsLike)
                        .putString("weather_wind_speed", it.windSpeed)
                        .putString("weather_cached_city", city)
                        .putLong("weather_cached_at", System.currentTimeMillis())
                        .remove("weather_error")
                        .apply()
                }
            } catch (error: Exception) {
                val message = when {
                    error.message?.contains("city_not_found") == true -> "نام شهر پیدا نشد؛ املای شهر را بررسی کن."
                    error.message?.contains("HTTP 429") == true -> "تعداد درخواست‌ها زیاد شده؛ چند دقیقه بعد دوباره امتحان کن."
                    error.message?.contains("HTTP 502") == true -> "سرویس هواشناسی موقتاً پاسخ نمی‌دهد."
                    error.message?.contains("Unable to resolve") == true -> "اتصال اینترنت یا DNS در دسترس نیست."
                    error.message?.contains("timeout", true) == true -> "پاسخ هواشناسی دیر رسید؛ دوباره تلاش کن."
                    else -> "دریافت آب‌وهوا ناموفق بود: ${error.message ?: "خطای نامشخص"}"
                }
                prefs.edit().putString("weather_error", message).apply()
                null
            }
            mainHandler.post {
                callback(result ?: if (forceRefresh) null else cached?.takeIf { cachedCity == city })
            }
        }
    }

    private fun readCache(prefs: android.content.SharedPreferences): WeatherSnapshot? {
        val temperature = prefs.getString("weather_temperature", null) ?: return null
        val description = prefs.getString("weather_description", "نامشخص") ?: "نامشخص"
        val humidity = prefs.getString("weather_humidity", "") ?: ""
        val feelsLike = prefs.getString("weather_feels_like", "") ?: ""
        val windSpeed = prefs.getString("weather_wind_speed", "") ?: ""
        return WeatherSnapshot(temperature, description, humidity, feelsLike, windSpeed)
    }

    private fun request(city: String): WeatherSnapshot {
        require(city.isNotBlank()) { "نام شهر خالی است" }
        val encodedCity = URLEncoder.encode(city.trim(), "UTF-8")
        val url = URL(API_BASE + "?q=" + encodedCity + "&include=current&units=metric")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Charset", "utf-8")
            setRequestProperty("User-Agent", "Nexvor-Screensaver/1.2")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (body.length > 1024 * 1024) error("پاسخ سرویس بیش از حد بزرگ است")
            val root = runCatching { JSONObject(body) }.getOrElse {
                error("پاسخ سرویس JSON معتبر نیست (HTTP $code)")
            }
            if (code !in 200..299) {
                val apiError = root.optJSONObject("error")
                val codeName = apiError?.optString("code").orEmpty()
                val message = apiError?.optString("message_fa").orEmpty()
                error("HTTP $code ${if (codeName.isNotBlank()) codeName else ""} ${message}".trim())
            }
            val current = root.optJSONObject("current") ?: error("اطلاعات وضعیت فعلی در پاسخ وجود ندارد")
            val temperature = current.optDouble("temperature", Double.NaN)
            if (temperature.isNaN()) error("دمای هوا در پاسخ وجود ندارد")
            val description = current.optString("description_fa", "وضعیت نامشخص")
            val humidity = current.opt("humidity").let {
                if (it == null || it == JSONObject.NULL) "" else it.toString()
            }
            val feelsLike = current.opt("apparent_temperature").let {
                if (it == null || it == JSONObject.NULL) "" else it.toString().toDoubleOrNull()?.toInt()?.toString() ?: ""
            }
            val windSpeed = current.opt("wind_speed_10m").let {
                if (it == null || it == JSONObject.NULL) "" else it.toString()
            }
            return WeatherSnapshot(
                temperature.toInt().toString() + "°",
                description.ifBlank { "وضعیت نامشخص" },
                humidity,
                feelsLike,
                windSpeed
            )
        } finally {
            connection.disconnect()
        }
    }
}
