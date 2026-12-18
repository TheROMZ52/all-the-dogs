package ir.nexvor.screensaver

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.view.View
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.Random
import java.util.concurrent.Executors
import kotlin.math.sin

class NexvorAmbientView(context: Context) : View(context) {
    private val prefs = context.getSharedPreferences("nexvor", Context.MODE_PRIVATE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val imageExecutor = Executors.newSingleThreadExecutor()
    private val images = mutableListOf<Bitmap>()
    private var weather: WeatherSnapshot? = null
    private var weatherLoading = true
    private var lastWeatherRequest = 0L
    private val city = prefs.getString("city", "Tehran") ?: "Tehran"
    private val slideStart = System.currentTimeMillis()
    private val intervalMs = prefs.getInt("slide_interval_sec", 60).coerceAtLeast(15) * 1000L
    private val theme = prefs.getString("theme", "aurora") ?: "aurora"
    private val clockFormat = SimpleDateFormat(
        if (prefs.getBoolean("clock_24h", true)) "HH:mm" else "hh:mm a",
        if (prefs.getBoolean("clock_24h", true)) Locale("en") else Locale.getDefault()
    )
    private val persianLocale = runCatching {
        Locale.Builder().setLocale(Locale("fa", "IR")).setUnicodeLocaleKeyword("ca", "persian").build()
    }.getOrDefault(Locale("fa", "IR"))
    private val dateFormat = SimpleDateFormat("EEEE، d MMMM yyyy", persianLocale)
    private val tick = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            val now = System.currentTimeMillis()
            if (prefs.getBoolean("show_weather", true) && now - lastWeatherRequest > 10 * 60 * 1000L) {
                requestWeather()
            }
            invalidate()
            postDelayed(this, 1000L)
        }
    }

    init {
        requestWeather()
        loadBackgroundImages()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        removeCallbacks(tick)
        post(tick)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    private fun requestWeather() {
        if (!prefs.getBoolean("show_weather", true)) {
            weatherLoading = false
            return
        }
        lastWeatherRequest = System.currentTimeMillis()
        weatherLoading = weather == null
        WeatherRepository.load(context, city) {
            weather = it
            weatherLoading = false
            if (isAttachedToWindow) invalidate()
        }
    }

    private fun readImageUris(): List<String> {
        val raw = prefs.getString("image_uris", null)
        if (raw != null) {
            return runCatching {
                val json = JSONArray(raw)
                (0 until json.length()).mapNotNull { json.optString(it).takeIf { value -> value.isNotBlank() } }
            }.getOrDefault(emptyList())
        }
        return prefs.getString("background_uri", null)?.let { listOf(it) } ?: emptyList()
    }

    private fun loadBackgroundImages() {
        val uris = readImageUris().take(8)
        val remote = prefs.getString("remote_image_url", null)?.trim()?.takeIf {
            it.startsWith("https://", true) || it.startsWith("http://", true)
        }
        if (uris.isEmpty() && remote.isNullOrBlank()) return
        imageExecutor.execute {
            val loaded = mutableListOf<Bitmap>()
            uris.forEach { value ->
                runCatching { decodeLocal(Uri.parse(value)) }.getOrNull()?.let { loaded.add(it) }
            }
            if (!remote.isNullOrBlank()) {
                runCatching { decodeRemote(remote) }.getOrNull()?.let { loaded.add(it) }
            }
            synchronized(images) {
                images.clear()
                images.addAll(loaded)
            }
            post { if (isAttachedToWindow) invalidate() }
        }
    }

    private fun decodeLocal(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }

    private fun decodeRemote(address: String): Bitmap? {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 12000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Nexvor-Screensaver/1.1")
            setRequestProperty("Accept", "image/avif,image/webp,image/png,image/jpeg,*/*")
        }
        try {
            if (connection.responseCode !in 200..299) return null
            val mime = connection.contentType?.lowercase(Locale.ROOT) ?: ""
            if (mime.isNotBlank() && !mime.startsWith("image/")) return null
            val bytes = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 18 * 1024 * 1024) return null
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        } finally {
            connection.disconnect()
        }
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > 1280 || height / sample > 720) sample *= 2
        return sample
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val now = System.currentTimeMillis()
        drawGradient(canvas, w, h)
        drawAuroraRibbons(canvas, w, h, now)
        drawStars(canvas, w, h, now)
        drawSlideshow(canvas, w, h, now)
        drawAmbientOverlay(canvas, w, h)

        val shift = ((now / 300000L) % 4L).toInt()
        val shiftsX = floatArrayOf(0f, 7f, -6f, 4f)
        val shiftsY = floatArrayOf(0f, -5f, 6f, -3f)
        val dx = shiftsX[shift] * resources.displayMetrics.density
        val dy = shiftsY[shift] * resources.displayMetrics.density
        val accent = accentColor()

        if (prefs.getBoolean("show_brand", true)) {
            paint.color = accent
            paint.textSize = h * 0.032f
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            paint.textAlign = Paint.Align.LEFT
            paint.setShadowLayer(18f, 0f, 0f, accent)
            canvas.drawText("N E X V O R", w * 0.075f + dx, h * 0.15f + dy, paint)
            paint.clearShadowLayer()
            paint.color = Color.argb(165, 220, 224, 245)
            paint.textSize = h * 0.016f
            canvas.drawText("SMART AMBIENT EXPERIENCE", w * 0.077f + dx, h * 0.19f + dy, paint)
        }

        if (prefs.getBoolean("show_clock", true)) {
            val clock = clockFormat.format(Date(now))
            paint.color = Color.WHITE
            paint.textSize = h * 0.185f * (prefs.getInt("clock_scale", 100).coerceIn(75, 125) / 100f)
            paint.typeface = when (prefs.getInt("clock_style", 0)) {
                1 -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                2 -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
                3 -> Typeface.create("sans-serif-rounded", Typeface.NORMAL)
                else -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            }
            paint.textAlign = Paint.Align.LEFT
            paint.setShadowLayer(26f, 0f, 6f, Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)))
            canvas.drawText(clock, w * 0.07f + dx, h * 0.49f + dy, paint)
            paint.clearShadowLayer()
        }

        if (prefs.getBoolean("show_date", true)) {
            drawRtl(canvas, dateFormat.format(Date(now)), w * 0.49f + dx, h * 0.535f + dy,
                w * 0.43f, h * 0.031f, Color.rgb(205, 211, 231))
        }
        drawAccentLine(canvas, w * 0.075f + dx, h * 0.625f + dy, w * 0.41f, accent)
        drawRtl(canvas, city, w * 0.49f + dx, h * 0.665f + dy,
            w * 0.34f, h * 0.027f, Color.argb(210, 218, 222, 243))

        if (prefs.getBoolean("show_weather", true)) drawWeatherCard(canvas, w, h, accent)
        drawFooter(canvas, w, h)
    }

    private fun drawGradient(canvas: Canvas, w: Float, h: Float) {
        val colors = when (theme) {
            "sunset" -> intArrayOf(Color.rgb(38, 17, 39), Color.rgb(18, 14, 34), Color.rgb(7, 10, 23))
            "mono" -> intArrayOf(Color.rgb(39, 43, 55), Color.rgb(18, 20, 28), Color.rgb(6, 8, 14))
            "midnight" -> intArrayOf(Color.rgb(8, 28, 55), Color.rgb(8, 15, 34), Color.rgb(4, 7, 18))
            else -> intArrayOf(Color.rgb(30, 18, 65), Color.rgb(12, 17, 43), Color.rgb(5, 8, 20))
        }
        paint.shader = LinearGradient(0f, 0f, w, h, colors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun drawAuroraRibbons(canvas: Canvas, w: Float, h: Float, now: Long) {
        val accent = accentColor()
        val animated = prefs.getBoolean("ambient_motion", true)
        val sway = if (animated) sin(now / 9000.0).toFloat() else 0f
        repeat(3) { index ->
            val baseY = h * (0.23f + index * 0.105f)
            val path = android.graphics.Path().apply {
                moveTo(-w * 0.08f, baseY)
                cubicTo(
                    w * 0.20f, baseY - h * (0.075f + sway * 0.018f),
                    w * 0.58f, baseY + h * (0.12f - sway * 0.015f),
                    w * 1.08f, baseY - h * 0.065f
                )
            }
            val glowAlpha = if (animated) 24 + index * 5 else 16 + index * 3
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeWidth = h * (0.014f + index * 0.004f)
            paint.shader = LinearGradient(
                0f, baseY, w, baseY + h * 0.08f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(glowAlpha, Color.red(accent), Color.green(accent), Color.blue(accent)),
                    Color.argb(glowAlpha / 2, 95, 155, 255),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, paint)
        }
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.strokeCap = Paint.Cap.BUTT
        paint.alpha = 255
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float, now: Long) {
        val random = Random(7142L)
        paint.style = Paint.Style.FILL
        repeat(34) { index ->
            val x = random.nextFloat() * w
            val y = random.nextFloat() * h
            val radius = (0.8f + random.nextFloat() * 1.8f) * resources.displayMetrics.density
            val phase = index * 0.43
            val alpha = if (prefs.getBoolean("ambient_motion", true)) {
                (24 + 44 * (0.5 + 0.5 * sin(now / 1700.0 + phase))).toInt().coerceIn(12, 75)
            } else 42
            paint.color = Color.argb(alpha, 210, 212, 255)
            canvas.drawCircle(x, y, radius, paint)
        }
    }

    private fun drawSlideshow(canvas: Canvas, w: Float, h: Float, now: Long) {
        val list = synchronized(images) { images.toList() }
        if (list.isEmpty()) return
        val elapsed = (now - slideStart).coerceAtLeast(0L)
        val cycle = elapsed / intervalMs
        val position = elapsed % intervalMs
        val shuffle = prefs.getBoolean("shuffle_images", false)
        val currentIndex = orderForCycle(list.size, cycle, shuffle).first()
        val configuredFade = prefs.getInt("crossfade_duration_sec", 3).coerceIn(1, 7) * 1000L
        val fadeDuration = configuredFade.coerceAtMost(intervalMs / 3)
        val fadeStart = intervalMs - fadeDuration
        val fade = if (list.size > 1 && position >= fadeStart) {
            ((position - fadeStart).toFloat() / fadeDuration.toFloat() * 255f).toInt().coerceIn(0, 255)
        } else 0
        drawCover(canvas, list[currentIndex], w, h, 255 - fade)
        if (fade > 0) {
            val nextIndex = orderForCycle(list.size, cycle + 1L, shuffle).first()
            drawCover(canvas, list[nextIndex], w, h, fade)
        }
    }

    private fun orderForCycle(size: Int, cycle: Long, shuffle: Boolean): List<Int> {
        val values = (0 until size).toMutableList()
        if (shuffle) {
            Collections.shuffle(values, Random(7103L + cycle * 31L))
        } else if (size > 0) {
            Collections.rotate(values, -(cycle % size).toInt())
        }
        return values
    }

    private fun drawCover(canvas: Canvas, bitmap: Bitmap, w: Float, h: Float, alpha: Int) {
        if (bitmap.isRecycled) return
        val scale = maxOf(w / bitmap.width.toFloat(), h / bitmap.height.toFloat())
        val bw = bitmap.width * scale
        val bh = bitmap.height * scale
        val dst = RectF((w - bw) / 2f, (h - bh) / 2f, (w + bw) / 2f, (h + bh) / 2f)
        paint.alpha = alpha
        paint.color = Color.WHITE
        canvas.drawBitmap(bitmap, null, dst, paint)
        paint.alpha = 255
    }

    private fun drawAmbientOverlay(canvas: Canvas, w: Float, h: Float) {
        val dim = prefs.getInt("dim_level", 35).coerceIn(0, 80)
        val alpha = (74 + dim * 1.35f).toInt().coerceIn(65, 190)
        paint.color = Color.argb(alpha, 4, 6, 17)
        canvas.drawRect(0f, 0f, w, h, paint)
        val accent = accentColor()
        paint.shader = android.graphics.RadialGradient(
            w * 0.12f, h * 0.45f, w * 0.74f,
            intArrayOf(Color.argb(42, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun drawWeatherCard(canvas: Canvas, w: Float, h: Float, accent: Int) {
        val left = w * 0.665f
        val top = h * 0.225f
        val right = w * 0.925f
        val bottom = h * 0.635f
        val width = right - left
        val height = bottom - top
        val rect = RectF(left, top, right, bottom)

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            left, top, right, bottom,
            intArrayOf(0xB52B3552.toInt(), 0x8F18243A.toInt(), 0xA51A1E36.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, 34f, 34f, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.argb(105, 224, 216, 255)
        canvas.drawRoundRect(rect, 34f, 34f, paint)
        paint.style = Paint.Style.FILL

        val cityTitle = if (city.isBlank()) "آب‌وهوا" else "آب‌وهوا  •  " + city
        drawRtl(canvas, cityTitle, right - 28f, top + h * 0.045f, width - 56f, h * 0.024f, accent)

        val temperature = weather?.temperature ?: if (weatherLoading) "…" else "--"
        paint.textAlign = Paint.Align.RIGHT
        paint.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        paint.color = Color.WHITE
        paint.textSize = h * 0.105f
        paint.setShadowLayer(18f, 0f, 0f, Color.argb(115, Color.red(accent), Color.green(accent), Color.blue(accent)))
        canvas.drawText(temperature, right - 30f, top + h * 0.225f, paint)
        paint.clearShadowLayer()

        drawWeatherGlyph(
            canvas,
            left + width * 0.23f,
            top + h * 0.175f,
            h * 0.063f,
            accent,
            weather?.description.orEmpty()
        )

        val condition = weather?.description ?: if (weatherLoading) "در حال دریافت اطلاعات" else
            (prefs.getString("weather_error", null) ?: "اطلاعات در دسترس نیست")
        drawRtl(
            canvas,
            condition.take(48),
            right - 28f,
            top + h * 0.275f,
            width - 56f,
            h * 0.022f,
            Color.rgb(232, 235, 248)
        )

        val metrics = buildString {
            weather?.humidity?.takeIf { it.isNotBlank() }?.let { append("رطوبت ").append(it).append("٪") }
            weather?.windSpeed?.takeIf { it.isNotBlank() }?.let {
                if (isNotEmpty()) append("   •   ")
                append("باد ").append(it)
            }
        }
        if (metrics.isNotBlank()) {
            drawRtl(canvas, metrics, right - 28f, bottom - h * 0.095f, width - 56f,
                h * 0.020f, Color.rgb(188, 199, 222))
        }

        val providerText = when {
            weather?.isStale == true -> "آخرین داده ذخیره‌شده  •  " + weather?.provider
            weather != null -> "به‌روزرسانی زنده  •  " + weather?.provider
            weatherLoading -> "در حال اتصال به سرویس هواشناسی"
            else -> "اتصال برقرار نشد؛ برای تلاش دوباره تنظیمات را باز کن"
        }
        drawRtl(canvas, providerText, right - 28f, bottom - h * 0.035f,
            width - 56f, h * 0.015f, Color.argb(190, 202, 208, 229))
    }

    private fun drawWeatherGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        accent: Int,
        description: String
    ) {
        val condition = description.lowercase()
        val isRain = condition.contains("باران") || condition.contains("رگبار") ||
            condition.contains("بارش")
        val isSnow = condition.contains("برف")
        val isThunder = condition.contains("رعد") || condition.contains("طوفان")

        paint.style = Paint.Style.FILL
        paint.color = Color.argb(32, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawCircle(cx, cy, radius * 1.55f, paint)

        val cloud = android.graphics.Path().apply {
            moveTo(cx - radius * 0.95f, cy + radius * 0.22f)
            cubicTo(cx - radius * 1.10f, cy - radius * 0.24f, cx - radius * 0.62f, cy - radius * 0.56f, cx - radius * 0.25f, cy - radius * 0.36f)
            cubicTo(cx - radius * 0.05f, cy - radius * 1.08f, cx + radius * 0.78f, cy - radius * 0.95f, cx + radius * 0.78f, cy - radius * 0.12f)
            cubicTo(cx + radius * 1.34f, cy - radius * 0.05f, cx + radius * 1.28f, cy + radius * 0.58f, cx + radius * 0.76f, cy + radius * 0.58f)
            lineTo(cx - radius * 0.52f, cy + radius * 0.58f)
            cubicTo(cx - radius * 0.92f, cy + radius * 0.58f, cx - radius * 1.08f, cy + radius * 0.38f, cx - radius * 0.95f, cy + radius * 0.22f)
            close()
        }
        paint.color = Color.argb(235, 226, 228, 249)
        canvas.drawPath(cloud, paint)

        if (isRain || isThunder) {
            paint.color = accent
            paint.strokeWidth = radius * 0.10f
            paint.strokeCap = Paint.Cap.ROUND
            repeat(if (isThunder) 2 else 3) { index ->
                val x = cx - radius * 0.46f + index * radius * 0.43f
                canvas.drawLine(x, cy + radius * 0.78f, x - radius * 0.14f, cy + radius * 1.18f, paint)
            }
        } else if (isSnow) {
            paint.color = accent
            repeat(3) { index ->
                val x = cx - radius * 0.42f + index * radius * 0.43f
                canvas.drawCircle(x, cy + radius * 0.98f, radius * 0.09f, paint)
            }
        } else if (!condition.contains("ابری") && !condition.contains("مه")) {
            paint.color = Color.argb(230, 255, 215, 143)
            canvas.drawCircle(cx - radius * 0.40f, cy - radius * 0.72f, radius * 0.34f, paint)
        }
        paint.strokeCap = Paint.Cap.BUTT
        paint.style = Paint.Style.FILL
    }

    private fun drawFooter(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(60, 210, 216, 240)
        paint.strokeWidth = 1f
        canvas.drawLine(w * 0.075f, h * 0.88f, w * 0.925f, h * 0.88f, paint)
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = h * 0.017f
        paint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        paint.color = Color.argb(155, 194, 201, 225)
        canvas.drawText("NEXVOR  /  AMBIENT DISPLAY", w * 0.075f, h * 0.925f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("برای خروج، دکمه بازگشت را بزنید", w * 0.925f, h * 0.925f, paint)
    }

    private fun drawAccentLine(canvas: Canvas, x: Float, y: Float, width: Float, color: Int) {
        paint.color = color
        paint.strokeWidth = 3f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(x, y, x + width, y, paint)
        paint.strokeCap = Paint.Cap.BUTT
    }

    private fun drawRtl(canvas: Canvas, text: String, right: Float, top: Float, maxWidth: Float, size: Float, color: Int) {
        if (text.isBlank() || maxWidth <= 0f) return
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, maxWidth.toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(right - maxWidth, top)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun accentColor(): Int = when (theme) {
        "sunset" -> Color.rgb(255, 164, 125)
        "mono" -> Color.rgb(220, 225, 238)
        "midnight" -> Color.rgb(112, 190, 255)
        else -> Color.rgb(189, 165, 255)
    }
}