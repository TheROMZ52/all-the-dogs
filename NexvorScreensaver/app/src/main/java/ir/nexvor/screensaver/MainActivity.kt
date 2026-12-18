package ir.nexvor.screensaver

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("nexvor", MODE_PRIVATE) }
    private lateinit var status: TextView
    private val imageLimit = 8

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF090D19.toInt()
        window.navigationBarColor = 0xFF090D19.toInt()
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xFF090D19.toInt())
            isFocusable = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(24), dp(28), dp(40))
        }
        val contentWidth = (resources.displayMetrics.widthPixels * 0.78f).toInt()
            .coerceAtMost(dp(1120)).coerceAtLeast(dp(560))
        root.layoutParams = android.widget.FrameLayout.LayoutParams(
            contentWidth, android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        )
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(26), dp(24), dp(26), dp(22))
            background = panelBackground(0xFF151B2D.toInt(), 26)
        }
        hero.addView(label("NEXVOR", 32f, 0xFFC7B5FF.toInt(), true))
        hero.addView(label("AMBIENT DISPLAY  •  ANDROID TV", 12f, 0xFF8994B4.toInt()))
        hero.addView(label("مرکز کنترل اسکرین‌سیور", 25f, 0xFFF5F3FF.toInt(), true))
        hero.addView(label("تصاویر، ساعت، آب‌وهوا و ظاهر تلویزیون را یک‌جا مدیریت کن.", 14f, 0xFFADB7D0.toInt()))
        root.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
        status = label("", 15f, 0xFFE0E6FA.toInt())
        status.gravity = Gravity.CENTER_VERTICAL
        status.setPadding(dp(22), dp(18), dp(22), dp(18))
        status.background = panelBackground(0xFF202941.toInt(), 20)
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        section(root, "تصاویر و پس‌زمینه", "عکس‌های حافظه، فلش یا لینک مستقیم")
        addButton(root, "افزودن تصویر یا آلبوم", "انتخاب چند عکس از حافظه یا USB") { chooseImages() }
        addButton(root, "تصویر از لینک اینترنتی", "قرار دادن لینک مستقیم فایل تصویر") { editRemoteImage() }
        addButton(root, "حذف تصاویر انتخاب‌شده", "پاک‌کردن عکس‌های محلی و لینک پس‌زمینه") { clearImages() }

        section(root, "ظاهر و تایپوگرافی", "اسکرین‌سیور را مطابق سلیقه‌ات تنظیم کن")
        addButton(root, "انتخاب تم و رنگ‌بندی", "شفق بنفش، نیمه‌شب، غروب و تک‌رنگ") { chooseTheme() }
        addButton(root, "فونت و اندازه ساعت", "انتخاب سبک نمایش ساعت") { editClockStyle() }
        addButton(root, "میزان تیرگی پس‌زمینه", "تنظیم خوانایی نوشته‌ها روی تصویر") { editDim() }
        addButton(root, "اجزای قابل نمایش", "ساعت، تاریخ، آب‌وهوا، نشان و حالت تصادفی") { editDisplayOptions() }

        section(root, "اسلایدشو", "زمان‌بندی و نحوه تعویض تصاویر")
        addButton(root, "سرعت تعویض تصاویر", "از ۱۵ ثانیه تا ۳۰ دقیقه") { chooseInterval() }

        section(root, "آب‌وهوا", "اطلاعات زنده با سرویس رونماهوا")
        addButton(root, "انتخاب شهر", "نام شهر را فارسی یا انگلیسی وارد کن") { editCity() }
        addButton(root, "تست و تازه‌سازی آب‌وهوا", "بررسی اتصال و نمایش خطای دقیق در صورت مشکل") { testWeather() }

        section(root, "پیش‌نمایش و تنظیمات تلویزیون", "قبل از فعال‌سازی، نتیجه را ببین")
        addButton(root, "پیش‌نمایش تمام‌صفحه", "مشاهده ظاهر نهایی اسکرین‌سیور") {
            startActivity(Intent(this, PreviewActivity::class.java))
        }
        addButton(root, "فعال‌سازی اسکرین‌سیور", "باز کردن تنظیمات Screen saver اندروید") {
            runCatching { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                .onFailure { toast("از تنظیمات نمایشگر، بخش Screen saver را باز کن.") }
        }
        addButton(root, "بازنشانی تنظیمات", "برگرداندن ظاهر و زمان‌بندی به حالت اولیه") { confirmReset() }
        root.addView(label("NEXVOR  •  BUILT FOR THE BIG SCREEN", 11f, 0xFF68718C.toInt()).apply {
            setPadding(dp(8), dp(24), dp(8), dp(8))
        })
        scroll.addView(root)
        setContentView(scroll)
        refreshStatus()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun panelBackground(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0x334F5C7D)
    }

    private fun label(value: String, size: Float, color: Int, medium: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        typeface = android.graphics.Typeface.create(
            if (medium) "sans-serif-medium" else "sans-serif",
            android.graphics.Typeface.NORMAL
        )
        setPadding(dp(8), dp(5), dp(8), dp(5))
    }

    private fun section(root: LinearLayout, title: String, subtitle: String) {
        val group = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(18), dp(4), dp(8))
        }
        group.addView(TextView(this).apply {
            text = title
            textSize = 19f
            setTextColor(0xFFC7B5FF.toInt())
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        })
        group.addView(TextView(this).apply {
            text = subtitle
            textSize = 13f
            setTextColor(0xFF8F9AB8.toInt())
            setPadding(0, dp(3), 0, 0)
        })
        root.addView(group, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addButton(root: LinearLayout, title: String, subtitle: String, action: () -> Unit) {
        val button = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(dp(20), dp(13), dp(20), dp(13))
            background = panelBackground(0xFF171F33.toInt(), 17)
            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 16f
                setTextColor(0xFFF5F3FF.toInt())
                typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(0xFF9BA7C3.toInt())
                setPadding(0, dp(4), 0, 0)
            })
            setOnFocusChangeListener { view, hasFocus ->
                view.scaleX = if (hasFocus) 1.015f else 1f
                view.scaleY = if (hasFocus) 1.015f else 1f
                view.background = panelBackground(
                    if (hasFocus) 0xFF30284D.toInt() else 0xFF171F33.toInt(), 17
                )
            }
            setOnClickListener { action() }
        }
        root.addView(button, LinearLayout.LayoutParams(-1, dp(76)).apply {
            topMargin = dp(4)
            bottomMargin = dp(4)
        })
    }

    private fun chooseImages() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 4102)
    }

    @Deprecated("Handled for compatibility with Android TV document providers")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 4102 || resultCode != RESULT_OK || data == null) return
        val selected = mutableListOf<Uri>()
        data.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) selected.add(clip.getItemAt(i).uri)
        }
        if (selected.isEmpty()) data.data?.let { selected.add(it) }
        val existing = readImageUris().toMutableList()
        selected.forEach { uri ->
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            if (!existing.contains(uri.toString())) existing.add(uri.toString())
        }
        saveImageUris(existing.take(imageLimit))
        if (existing.size > imageLimit) toast("حداکثر " + imageLimit + " تصویر نگه‌داری می‌شود.")
        refreshStatus()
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

    private fun saveImageUris(values: List<String>) {
        val json = JSONArray()
        values.forEach { json.put(it) }
        prefs.edit().putString("image_uris", json.toString()).remove("background_uri").apply()
    }

    private fun clearImages() {
        AlertDialog.Builder(this)
            .setTitle("پاک‌کردن تصاویر")
            .setMessage("تصاویر انتخاب‌شده و لینک پس‌زمینه حذف شوند؟")
            .setPositiveButton("پاک کن") { _, _ ->
                prefs.edit().remove("image_uris").remove("background_uri").remove("remote_image_url").apply()
                refreshStatus()
                toast("پس‌زمینه‌ها پاک شدند.")
            }
            .setNegativeButton("لغو", null)
            .show()
    }

    private fun editRemoteImage() {
        val input = EditText(this).apply {
            setText(prefs.getString("remote_image_url", ""))
            hint = "https://example.com/image.jpg"
            isSingleLine = true
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF9AA3BE.toInt())
        }
        AlertDialog.Builder(this)
            .setTitle("لینک مستقیم تصویر")
            .setMessage("لینک باید مستقیماً به فایل تصویر برسد و با https:// یا http:// شروع شود.")
            .setView(input)
            .setPositiveButton("ذخیره") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isBlank()) {
                    prefs.edit().remove("remote_image_url").apply()
                    refreshStatus()
                } else if (value.startsWith("https://", true) || value.startsWith("http://", true)) {
                    prefs.edit().putString("remote_image_url", value).apply()
                    refreshStatus()
                    toast("لینک تصویر ذخیره شد.")
                } else {
                    toast("لینک معتبر نیست.")
                }
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun chooseInterval() {
        val seconds = intArrayOf(15, 30, 60, 120, 300, 600, 900, 1800)
        val labels = arrayOf("۱۵ ثانیه", "۳۰ ثانیه", "۱ دقیقه", "۲ دقیقه", "۵ دقیقه", "۱۰ دقیقه", "۱۵ دقیقه", "۳۰ دقیقه")
        val current = prefs.getInt("slide_interval_sec", 60)
        val checked = seconds.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("زمان هر تصویر")
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs.edit().putInt("slide_interval_sec", seconds[which]).apply()
                dialog.dismiss()
                refreshStatus()
            }
            .setNegativeButton("بستن", null)
            .show()
    }

    private fun chooseTheme() {
        val labels = arrayOf("شفق بنفش", "نیمه‌شب آبی", "غروب", "تک‌رنگ")
        val keys = arrayOf("aurora", "midnight", "sunset", "mono")
        val current = prefs.getString("theme", "aurora")
        AlertDialog.Builder(this)
            .setTitle("تم اسکرین‌سیور")
            .setSingleChoiceItems(labels, keys.indexOf(current).coerceAtLeast(0)) { dialog, which ->
                prefs.edit().putString("theme", keys[which]).apply()
                dialog.dismiss()
            }
            .setNegativeButton("بستن", null)
            .show()
    }

    private fun editDim() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 18, 30, 4)
        }
        val value = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFEEEEFF.toInt())
        }
        val seek = SeekBar(this).apply {
            max = 80
            progress = prefs.getInt("dim_level", 35)
        }
        fun update() { value.text = "تیرگی: " + seek.progress + "٪" }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) { update() }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        update()
        layout.addView(value)
        layout.addView(seek)
        AlertDialog.Builder(this)
            .setTitle("تنظیم نور پس‌زمینه")
            .setView(layout)
            .setPositiveButton("ذخیره") { _, _ -> prefs.edit().putInt("dim_level", seek.progress).apply() }
            .setNegativeButton("لغو", null)
            .show()
    }

    private fun editDisplayOptions() {
        val options = listOf(
            "نمایش ساعت" to "show_clock",
            "نمایش تاریخ فارسی" to "show_date",
            "نمایش آب‌وهوا" to "show_weather",
            "نمایش نشان Nexvor" to "show_brand",
            "ساعت ۲۴ ساعته" to "clock_24h",
            "تعویض تصادفی تصاویر" to "shuffle_images"
        )
        val checks = options.map { (title, key) ->
            CheckBox(this).apply {
                text = title
                textSize = 16f
                setTextColor(0xFFF4F2FF.toInt())
                isFocusable = true
                isChecked = prefs.getBoolean(key, defaultFor(key))
                setPadding(12, 10, 12, 10)
            }
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 12, 24, 4)
            checks.forEach { addView(it) }
        }
        AlertDialog.Builder(this)
            .setTitle("اجزای نمایش")
            .setView(box)
            .setPositiveButton("ذخیره") { _, _ ->
                options.forEachIndexed { index, item -> prefs.edit().putBoolean(item.second, checks[index].isChecked).apply() }
            }
            .setNegativeButton("لغو", null)
            .show()
    }

    private fun defaultFor(key: String): Boolean = when (key) {
        "show_clock", "show_date", "show_weather", "show_brand", "clock_24h" -> true
        else -> false
    }

    private fun editClockStyle() {
        val styles = arrayOf("مدرن و نازک", "خوانا و متعادل", "فشرده و دیجیتال")
        val current = prefs.getInt("clock_style", 0).coerceIn(0, 2)
        AlertDialog.Builder(this)
            .setTitle("سبک فونت ساعت")
            .setSingleChoiceItems(styles, current) { dialog, which ->
                prefs.edit().putInt("clock_style", which).apply()
                dialog.dismiss()
                toast("سبک ساعت ذخیره شد.")
            }
            .setNegativeButton("بستن", null)
            .show()
    }

    private fun testWeather() {
        val city = prefs.getString("city", "Tehran") ?: "Tehran"
        toast("در حال بررسی آب‌وهوا برای $city ...")
        WeatherRepository.load(this, city, true) { result ->
            if (result != null) {
                val details = buildString {
                    append(city).append("\\n")
                    append(result.temperature).append("  •  ").append(result.description)
                    if (result.humidity.isNotBlank()) append("\\nرطوبت: ").append(result.humidity).append("٪")
                    if (result.feelsLike.isNotBlank()) append("\\nدمای احساسی: ").append(result.feelsLike).append("°")
                    if (result.windSpeed.isNotBlank()) append("\\nسرعت باد: ").append(result.windSpeed)
                    append("\\n\\nمنبع: رونماهوا")
                }
                AlertDialog.Builder(this)
                    .setTitle("آب‌وهوا با موفقیت دریافت شد")
                    .setMessage(details)
                    .setPositiveButton("عالی", null)
                    .show()
            } else {
                val error = prefs.getString("weather_error", "خطای نامشخص؛ اتصال اینترنت را بررسی کن.")
                AlertDialog.Builder(this)
                    .setTitle("دریافت آب‌وهوا ناموفق بود")
                    .setMessage(error)
                    .setPositiveButton("باشه", null)
                    .show()
            }
        }
    }

    private fun editCity() {
        val input = EditText(this).apply {
            setText(prefs.getString("city", "Tehran"))
            hint = "مثلاً Tehran یا Shiraz"
            isSingleLine = true
            setTextColor(0xFFFFFFFF.toInt())
        }
        AlertDialog.Builder(this)
            .setTitle("شهر آب‌وهوا")
            .setView(input)
            .setPositiveButton("ذخیره") { _, _ ->
                val city = input.text.toString().trim()
                if (city.isNotBlank()) {
                    prefs.edit().putString("city", city).remove("weather_cached_at").apply()
                    refreshStatus()
                }
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("بازنشانی")
            .setMessage("تنظیمات ظاهری، شهر و زمان‌بندی به حالت پیش‌فرض برگردند؟ تصاویر انتخابی حذف نمی‌شوند.")
            .setPositiveButton("بازنشانی") { _, _ ->
                val images = prefs.getString("image_uris", null)
                val legacy = prefs.getString("background_uri", null)
                val remote = prefs.getString("remote_image_url", null)
                prefs.edit().clear().apply()
                prefs.edit().apply {
                    if (images != null) putString("image_uris", images)
                    if (legacy != null) putString("background_uri", legacy)
                    if (remote != null) putString("remote_image_url", remote)
                    apply()
                }
                refreshStatus()
            }
            .setNegativeButton("لغو", null)
            .show()
    }

    private fun refreshStatus() {
        if (!::status.isInitialized) return
        val imageCount = readImageUris().size
        val remote = prefs.getString("remote_image_url", null)
        val city = prefs.getString("city", "Tehran") ?: "Tehran"
        val interval = prefs.getInt("slide_interval_sec", 60)
        val intervalText = if (interval < 60) interval.toString() + " ثانیه" else (interval / 60).toString() + " دقیقه"
        status.text = "شهر: " + city + "   •   عکس‌ها: " + imageCount +
            (if (remote.isNullOrBlank()) "" else " + لینک") + "\nتعویض هر " + intervalText
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}