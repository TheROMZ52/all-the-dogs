package ir.nexvor.screensaver

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NexvorAmbientView(context: Context) : View(context) {
    private val prefs = context.getSharedPreferences("nexvor", Context.MODE_PRIVATE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clock = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val date = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("fa"))
    private val city = prefs.getString("city", "تهران") ?: "تهران"
    private var weather: WeatherSnapshot? = null
    private var weatherLoading = true
    private val background = runCatching {
        prefs.getString("background_uri", null)?.let { value ->
            context.contentResolver.openInputStream(Uri.parse(value))?.use { BitmapFactory.decodeStream(it) }
        }
    }.getOrNull()

    init {
        WeatherRepository.load(context, city) {
            weather = it
            weatherLoading = false
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(Color.rgb(8, 10, 23))
        background?.let { bitmap ->
            val scale = maxOf(w / bitmap.width, h / bitmap.height)
            val bw = bitmap.width * scale
            val bh = bitmap.height * scale
            val dst = RectF((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2)
            paint.alpha = 105
            canvas.drawBitmap(bitmap, null, dst, paint)
            paint.alpha = 255
        }
        paint.color = Color.argb(155, 5, 7, 18)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.textAlign = Paint.Align.LEFT
        paint.color = Color.rgb(183, 156, 255)
        paint.textSize = h * 0.035f
        canvas.drawText("N E X V O R", w * 0.075f, h * 0.16f, paint)
        paint.color = Color.WHITE
        paint.textSize = h * 0.19f
        canvas.drawText(clock.format(Date()), w * 0.075f, h * 0.49f, paint)
        paint.color = Color.rgb(190, 195, 215)
        paint.textSize = h * 0.035f
        canvas.drawText(date.format(Date()), w * 0.08f, h * 0.58f, paint)
        paint.color = Color.rgb(183, 156, 255)
        paint.textSize = h * 0.027f
        canvas.drawText(city, w * 0.08f, h * 0.72f, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = Color.rgb(183, 156, 255)
        paint.textSize = h * 0.035f
        canvas.drawText("آب‌وهوا", w * 0.91f, h * 0.30f, paint)
        paint.color = Color.WHITE
        paint.textSize = h * 0.085f
        canvas.drawText(weather?.temperature ?: if (weatherLoading) "…" else "--", w * 0.91f, h * 0.43f, paint)
        paint.color = Color.rgb(210, 214, 230)
        paint.textSize = h * 0.026f
        canvas.drawText(weather?.description ?: if (weatherLoading) "در حال دریافت اطلاعات" else "اطلاعات در دسترس نیست", w * 0.91f, h * 0.50f, paint)
        weather?.humidity?.takeIf { it.isNotBlank() }?.let {
            paint.color = Color.rgb(160, 170, 195)
            paint.textSize = h * 0.023f
            canvas.drawText("رطوبت " + it + "٪", w * 0.91f, h * 0.56f, paint)
        }
        paint.color = Color.rgb(130, 135, 160)
        paint.textSize = h * 0.018f
        canvas.drawText("هواشناسی از رونماهوا", w * 0.91f, h * 0.91f, paint)
        postInvalidateDelayed(1000)
    }
}