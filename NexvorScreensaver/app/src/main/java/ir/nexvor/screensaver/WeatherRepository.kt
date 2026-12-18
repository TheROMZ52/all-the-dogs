package ir.nexvor.screensaver

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.Executors

data class WeatherSnapshot(
    val temperature: String,
    val description: String,
    val humidity: String,
    val feelsLike: String = "",
    val windSpeed: String = "",
    val provider: String = "رونماهوا",
    val isStale: Boolean = false
)

object WeatherRepository {
    private const val PREFS = "nexvor"
    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val API_BASE = "https://weather.runama.com/api/weather.php"
    private const val GEOCODING_BASE = "https://geocoding-api.open-meteo.com/v1/search"
    private const val FORECAST_BASE = "https://api.open-meteo.com/v1/forecast"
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
        val normalizedCity = city.trim()
        if (normalizedCity.isBlank()) {
            prefs.edit().putString("weather_error", "نام شهر خالی است. ابتدا یک شهر انتخاب کن.").apply()
            mainHandler.post { callback(null) }
            return
        }

        val cachedAt = prefs.getLong("weather_cached_at", 0L)
        val cachedCity = prefs.getString("weather_cached_city", "").orEmpty()
        val cached = readCache(prefs)
        val cachedForCity = cached?.takeIf { cachedCity.equals(normalizedCity, ignoreCase = true) }
        val cacheAge = System.currentTimeMillis() - cachedAt

        if (!forceRefresh && cachedForCity != null && cacheAge in 0 until CACHE_TTL_MS) {
            mainHandler.post { callback(cachedForCity.copy(isStale = false)) }
            return
        }

        executor.execute {
            var result: WeatherSnapshot? = null
            try {
                val fresh = requestWithFallback(normalizedCity)
                result = fresh
                prefs.edit()
                    .putString("weather_temperature", fresh.temperature)
                    .putString("weather_description", fresh.description)
                    .putString("weather_humidity", fresh.humidity)
                    .putString("weather_feels_like", fresh.feelsLike)
                    .putString("weather_wind_speed", fresh.windSpeed)
                    .putString("weather_provider", fresh.provider)
                    .putString("weather_cached_city", normalizedCity)
                    .putLong("weather_cached_at", System.currentTimeMillis())
                    .remove("weather_error")
                    .apply()
            } catch (error: Exception) {
                prefs.edit().putString("weather_error", explainError(error)).apply()
            }

            val output = result ?: cachedForCity?.copy(isStale = true)
            mainHandler.post { callback(output) }
        }
    }

    private fun readCache(prefs: android.content.SharedPreferences): WeatherSnapshot? {
        val temperature = prefs.getString("weather_temperature", null) ?: return null
        val description = prefs.getString("weather_description", "نامشخص") ?: "نامشخص"
        val humidity = prefs.getString("weather_humidity", "") ?: ""
        val feelsLike = prefs.getString("weather_feels_like", "") ?: ""
        val windSpeed = prefs.getString("weather_wind_speed", "") ?: ""
        val provider = prefs.getString("weather_provider", "رونماهوا") ?: "رونماهوا"
        return WeatherSnapshot(temperature, description, humidity, feelsLike, windSpeed, provider)
    }

    private fun requestWithFallback(city: String): WeatherSnapshot {
        var primaryError: Exception? = null
        for (attempt in 0..1) {
            try {
                return requestRunama(city)
            } catch (error: Exception) {
                primaryError = error
                if (attempt == 0 && shouldRetry(error)) {
                    try {
                        Thread.sleep(850L)
                    } catch (interrupted: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw IOException("درخواست آب‌وهوا متوقف شد.", interrupted)
                    }
                } else {
                    break
                }
            }
        }

        try {
            return requestOpenMeteo(city)
        } catch (fallbackError: Exception) {
            throw IOException(
                "رونماهوا: " + explainError(primaryError ?: fallbackError) +
                    "\nسرویس پشتیبان: " + explainError(fallbackError),
                fallbackError
            )
        }
    }

    private fun shouldRetry(error: Exception): Boolean {
        val message = error.message.orEmpty().lowercase()
        if (message.contains("http 4") && !message.contains("http 408") && !message.contains("http 429")) {
            return false
        }
        return error is SocketTimeoutException ||
            message.contains("http 52") ||
            message.contains("http 5") ||
            message.contains("timeout") ||
            message.contains("unexpected end") ||
            message.contains("connection reset") ||
            message.contains("empty reply")
    }

    private fun requestRunama(city: String): WeatherSnapshot {
        val encodedCity = URLEncoder.encode(city, "UTF-8")
        val url = API_BASE + "?q=" + encodedCity + "&include=current&units=metric"
        val root = getJson(url, "Nexvor-Screensaver/1.3")
        val current = root.optJSONObject("current")
            ?: throw IOException("اطلاعات وضعیت فعلی در پاسخ رونماهوا وجود ندارد.")
        val temperature = current.optDouble("temperature", Double.NaN)
        if (temperature.isNaN()) throw IOException("دمای هوا در پاسخ رونماهوا وجود ندارد.")

        val description = current.optString("description_fa", "وضعیت نامشخص")
        val humidity = current.opt("humidity").asText()
        val feelsLike = current.opt("apparent_temperature").asNumberText()
        val windSpeed = current.opt("wind_speed_10m").asNumberText()
        return WeatherSnapshot(
            temperature.toInt().toString() + "°",
            description.ifBlank { "وضعیت نامشخص" },
            humidity,
            feelsLike,
            windSpeed,
            "رونماهوا"
        )
    }

    private fun requestOpenMeteo(city: String): WeatherSnapshot {
        val encodedCity = URLEncoder.encode(city, "UTF-8")
        val geocoding = getJson(
            GEOCODING_BASE + "?name=" + encodedCity + "&count=1&language=fa&format=json",
            "Nexvor-Screensaver/1.3"
        )
        val locations = geocoding.optJSONArray("results")
            ?: throw IOException("شهر در سرویس پشتیبان پیدا نشد.")
        if (locations.length() == 0) throw IOException("شهر در سرویس پشتیبان پیدا نشد.")
        val location = locations.optJSONObject(0) ?: throw IOException("مختصات شهر خوانده نشد.")
        val latitude = location.optDouble("latitude", Double.NaN)
        val longitude = location.optDouble("longitude", Double.NaN)
        if (latitude.isNaN() || longitude.isNaN()) {
            throw IOException("مختصات شهر در سرویس پشتیبان معتبر نیست.")
        }

        val forecastUrl = FORECAST_BASE +
            "?latitude=" + latitude +
            "&longitude=" + longitude +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
            "&temperature_unit=celsius&wind_speed_unit=kmh&timezone=auto"
        val forecast = getJson(forecastUrl, "Nexvor-Screensaver/1.3")
        val current = forecast.optJSONObject("current")
            ?: throw IOException("اطلاعات فعلی از سرویس پشتیبان دریافت نشد.")
        val temperature = current.optDouble("temperature_2m", Double.NaN)
        if (temperature.isNaN()) throw IOException("دمای هوا از سرویس پشتیبان دریافت نشد.")
        val code = current.optInt("weather_code", -1)
        val humidity = current.opt("relative_humidity_2m").asText()
        val feelsLike = current.opt("apparent_temperature").asNumberText()
        val windSpeed = current.opt("wind_speed_10m").asNumberText()
        return WeatherSnapshot(
            temperature.toInt().toString() + "°",
            describeWmo(code),
            humidity,
            feelsLike,
            windSpeed,
            "Open-Meteo (پشتیبان)"
        )
    }

    private fun getJson(address: String, userAgent: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 12000
            instanceFollowRedirects = true
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Charset", "utf-8")
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("User-Agent", userAgent)
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (body.length > 1024 * 1024) throw IOException("پاسخ سرویس بیش از حد بزرگ است.")
            if (code == 52) throw IOException("HTTP 52: سرور پاسخ خالی یا ناقص برگرداند.")
            if (code !in 200..299) {
                val apiError = runCatching { JSONObject(body).optJSONObject("error") }.getOrNull()
                val codeName = apiError?.optString("code").orEmpty()
                val message = apiError?.optString("message_fa").orEmpty()
                throw IOException(
                    "HTTP " + code + " " +
                        (if (codeName.isNotBlank()) codeName + " " else "") +
                        message
                )
            }
            if (body.isBlank()) throw IOException("پاسخ سرویس خالی بود.")
            return runCatching { JSONObject(body) }.getOrElse {
                throw IOException("پاسخ سرویس JSON معتبر نیست.")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun describeWmo(code: Int): String = when (code) {
        0 -> "آسمان صاف"
        1 -> "عمدتاً صاف"
        2 -> "کمی ابری"
        3 -> "ابری"
        45, 48 -> "مه‌آلود"
        51, 53, 55, 56, 57 -> "نم‌نم باران"
        61 -> "باران خفیف"
        63 -> "باران"
        65 -> "باران شدید"
        66, 67 -> "باران یخ‌زن"
        71, 73, 75, 77 -> "برفی"
        80 -> "رگبار خفیف"
        81 -> "رگبار"
        82 -> "رگبار شدید"
        85, 86 -> "رگبار برف"
        95, 96, 99 -> "رعدوبرق"
        else -> "وضعیت هوا نامشخص"
    }

    private fun explainError(error: Exception): String {
        val message = error.message.orEmpty()
        val lower = message.lowercase()
        return when {
            lower.contains("city_not_found") || lower.contains("شهر در سرویس") ->
                "نام شهر پیدا نشد؛ املای فارسی یا انگلیسی آن را بررسی کن."
            lower.contains("http 429") ->
                "تعداد درخواست‌ها زیاد شده؛ کمی بعد دوباره امتحان کن."
            lower.contains("http 502") || lower.contains("upstream_unavailable") ->
                "منبع داده هواشناسی موقتاً پاسخ نمی‌دهد."
            lower.contains("http 52") || lower.contains("پاسخ خالی") ||
                lower.contains("empty reply") || lower.contains("unexpected end") ->
                "سرور هواشناسی پاسخ کامل نداد؛ سرویس پشتیبان هم بررسی شد."
            error is UnknownHostException || lower.contains("unable to resolve") ||
                lower.contains("no address associated") ->
                "اینترنت یا DNS در دسترس نیست؛ اتصال تلویزیون را بررسی کن."
            error is SocketTimeoutException || lower.contains("timeout") ->
                "پاسخ سرویس دیر رسید؛ اتصال اینترنت را بررسی کن."
            lower.contains("ssl") || lower.contains("certificate") ->
                "ارتباط امن با سرویس برقرار نشد؛ تاریخ و ساعت تلویزیون را بررسی کن."
            else -> message.ifBlank { "خطای نامشخص هنگام دریافت آب‌وهوا." }
        }
    }

    private fun Any?.asText(): String =
        if (this == null || this == JSONObject.NULL) "" else toString()

    private fun Any?.asNumberText(): String {
        if (this == null || this == JSONObject.NULL) return ""
        val value = toString().toDoubleOrNull() ?: return ""
        return value.toInt().toString()
    }
}
