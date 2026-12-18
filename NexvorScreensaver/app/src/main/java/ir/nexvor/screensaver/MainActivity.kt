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
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xFF080B17.toInt())
            isFocusable = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(36, 28, 36, 48)
        }
        val contentWidth = (resources.displayMetrics.widthPixels * 0.76f).toInt().coerceAtLeast(520)
        root.layoutParams = android.widget.FrameLayout.LayoutParams(contentWidth, android.widget.FrameLayout.LayoutParams.WRAP_CONTENT)

        root.addView(label("N E X V O R", 34f, 0xFFBDA5FF.toInt()))
        root.addView(label("AMBIENT DISPLAY  /  ANDROID TV", 12f, 0xFF7F89A8.toInt()))
        root.addView(label("مرکز کنترل اسکرین‌سیور", 23f, 0xFFF4F2FF.toInt()))
        status = label("", 14f, 0xFFB8C5E8.toInt())
        status.setPadding(12, 14, 12, 18)
        root.addView(status)

        section(root, "پس‌زمینه و تصاویر")
        addButton(root, "افزودن چند تصویر از حافظه یا فلش") { chooseImages() }
        addButton(root, "تنظیم تصویر از لینک مستقیم") { editRemoteImage() }
        addButton(root, "پاک‌کردن همه‌ی تصاویر") { clearImages() }

        section(root, "ظاهر و زمان‌بندی")
        addButton(root, "فاصله‌ی تعویض اسلایدها") { chooseInterval() }
        addButton(root, "انتخاب تم و رنگ‌بندی") { chooseTheme() }
        addButton(root, "تنظیم میزان تیرگی تصویر") { editDim() }
        addButton(root, "اجزای قابل نمایش") { editDisplayOptions() }

        section(root, "اطلاعات و آب‌وهوا")
        addButton(root, "تنظیم شهر آب‌وهوا") { editCity() }
        addButton(root, "پیش‌نمایش زنده") { startActivity(Intent(this, PreviewActivity::class.java)) }

        section(root, "کنترل اندروید")
        addButton(root, "فعال‌سازی در تنظیمات اسکرین‌سیور") {
            runCatching { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                .onFailure { toast("از تنظیمات نمایشگر، بخش Screen saver را باز کن.") }
        }
        addButton(root, "بازنشانی تنظیمات") { confirmReset() }

        root.addView(label("NEXVOR  •  BUILT FOR THE BIG SCREEN", 11f, 0xFF68718C.toInt()).apply {
            setPadding(8, 24, 8, 8)
        })
        scroll.addView(root)
        setContentView(scroll)
        refreshStatus()
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        setPadding(8, 5, 8, 5)
    }

    private fun section(root: LinearLayout, title: String) {
        root.addView(TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(0xFFBDA5FF.toInt())
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(4, 20, 4, 5)
        })
    }

    private fun addButton(root: LinearLayout, title: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = title
            textSize = 16f
            isAllCaps = false
            isFocusable = true
            isFocusableInTouchMode = true
            setTextColor(0xFFF7F5FF.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF1A2035.toInt()))
            setPadding(16, 5, 16, 5)
            setOnFocusChangeListener { view, hasFocus ->
                view.scaleX = if (hasFocus) 1.025f else 1f
                view.scaleY = if (hasFocus) 1.025f else 1f
                view.alpha = if (hasFocus) 1f else 0.91f
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    if (hasFocus) 0xFF514080.toInt() else 0xFF1A2035.toInt()
                ))
            }
            setOnClickListener { action() }
        }
        root.addView(button, LinearLayout.LayoutParams(-1, 60).apply {
            topMargin = 5
            bottomMargin = 5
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
        val seconds = intArrayOf(30, 60, 120, 300, 600)
        val labels = arrayOf("۳۰ ثانیه", "۱ دقیقه", "۲ دقیقه", "۵ دقیقه", "۱۰ دقیقه")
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