package ir.nexvor.screensaver

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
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
        window.statusBarColor = 0xFF080B16.toInt()
        window.navigationBarColor = 0xFF080B16.toInt()

        val contentWidth = (resources.displayMetrics.widthPixels * 0.94f)
            .toInt().coerceAtMost(dp(1180))
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xFF080B16.toInt())
            isFocusable = false
            overScrollMode = View.OVER_SCROLL_NEVER
            descendantFocusability = android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(22), 0, dp(38))
            layoutParams = android.widget.FrameLayout.LayoutParams(
                contentWidth, android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            )
        }

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(28), dp(24), dp(28), dp(24))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF252346.toInt(), 0xFF151B31.toInt(), 0xFF101725.toInt())
            ).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), 0x665B5A91)
            }
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        brand.addView(TextView(this).apply {
            text = "N E X V O R"
            textSize = 29f
            letterSpacing = 0.14f
            setTextColor(0xFFE0D5FF.toInt())
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        })
        brand.addView(TextView(this).apply {
            text = "AMBIENT  /  YOUR SPACE, REIMAGINED"
            textSize = 11f
            letterSpacing = 0.12f
            setTextColor(0xFFA8A9CC.toInt())
            setPadding(0, dp(4), 0, dp(12))
        })
        brand.addView(label("یک نمایشگر آرام، شخصی و زنده", 23f, 0xFFF7F5FF.toInt(), true))
        brand.addView(label("ظاهر تلویزیونت را با عکس‌ها، ساعت و حال‌وهوای دلخواهت بساز.", 14f, 0xFFB7C0D8.toInt()))
        hero.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))

        val heroMark = TextView(this).apply {
            text = "✦"
            textSize = 54f
            gravity = Gravity.CENTER
            setTextColor(0xFFCAB8FF.toInt())
            setShadowLayer(dp(22).toFloat(), 0f, 0f, 0xFF9B7CFF.toInt())
        }
        hero.addView(heroMark, LinearLayout.LayoutParams(dp(110), dp(110)))
        root.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

        status = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFFDCE3F7.toInt())
            gravity = Gravity.CENTER_VERTICAL
            textDirection = View.TEXT_DIRECTION_RTL
            setPadding(dp(20), dp(15), dp(20), dp(15))
            background = panelBackground(0xFF172237.toInt(), 18, 0x554E6592)
        }
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

        val quickActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val preview = addQuickAction(quickActions, "▶   پیش‌نمایش زنده", "دیدن نتیجه روی تمام صفحه") {
            startActivity(Intent(this, PreviewActivity::class.java))
        }
        addQuickAction(quickActions, "◉   فعال‌سازی اسکرین‌سیور", "انتخاب Nexvor در تنظیمات اندروید") {
            runCatching { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                .onFailure { toast("از تنظیمات نمایشگر، بخش Screen saver را باز کن.") }
        }
        root.addView(quickActions, LinearLayout.LayoutParams(-1, dp(82)).apply {
            bottomMargin = dp(8)
        })

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val leftColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rightColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val photoCard = sectionCard(leftColumn, "گالری و پس‌زمینه", "عکس‌های خودت را به نمایشگر بیاور")
        addSettingRow(photoCard, "افزودن عکس یا آلبوم", "انتخاب چند تصویر از حافظه یا فلش", "＋") { chooseImages() }
        addSettingRow(photoCard, "تصویر از لینک اینترنتی", "استفاده از یک تصویر مستقیم", "↗") { editRemoteImage() }
        addSettingRow(photoCard, "پاک‌کردن تصاویر", "حذف عکس‌ها و پس‌زمینه اینترنتی", "⌫") { clearImages() }

        val slideCard = sectionCard(leftColumn, "اسلایدشو", "ریتم و حرکت تصاویر را تنظیم کن")
        addSettingRow(slideCard, "زمان هر تصویر", "از ۱۵ ثانیه تا ۳۰ دقیقه", "◷") { chooseInterval() }
        addSettingRow(slideCard, "انتقال سینمایی", "مدت محو شدن بین دو تصویر", "✧") { chooseCrossfadeDuration() }

        val lookCard = sectionCard(rightColumn, "استایل و تایپوگرافی", "امضای بصری نمایشگرت را انتخاب کن")
        addSettingRow(lookCard, "تم و پالت رنگ", "شفق بنفش، نیمه‌شب، غروب و تک‌رنگ", "◈") { chooseTheme() }
        addSettingRow(lookCard, "فونت ساعت", "نازک، متعادل، فشرده یا گرد", "Aa") { editClockStyle() }
        addSettingRow(lookCard, "اندازه ساعت", "تنظیم اندازه نوشته روی صفحه", "↕") { editClockSize() }
        addSettingRow(lookCard, "تیرگی و خوانایی", "تنظیم نور پس‌زمینه تصاویر", "◐") { editDim() }

        val displayCard = sectionCard(rightColumn, "چیدمان نمایشگر", "فقط چیزهایی را نشان بده که لازم داری")
        addSettingRow(displayCard, "اجزای قابل نمایش", "ساعت، تاریخ، آب‌وهوا، نشان و افکت‌ها", "☷") { editDisplayOptions() }

        val weatherCard = sectionCard(rightColumn, "آب‌وهوا", "رونماهوا با پشتیبان خودکار")
        addSettingRow(weatherCard, "انتخاب شهر", "نام شهر را فارسی یا انگلیسی وارد کن", "⌖") { editCity() }
        addSettingRow(weatherCard, "آزمایش و تازه‌سازی", "در صورت قطعی، داده ذخیره‌شده حفظ می‌شود", "↻") { testWeather() }

        val deviceCard = sectionCard(rightColumn, "تلویزیون و برنامه", "آماده‌سازی برای نمایش بزرگ")
        addSettingRow(deviceCard, "بازنشانی تنظیمات", "حفظ عکس‌ها و بازگرداندن تنظیمات دیگر", "⟲") { confirmReset() }

        val wide = contentWidth >= dp(740)
        if (wide) {
            body.addView(leftColumn, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = dp(9)
            })
            body.addView(rightColumn, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginStart = dp(9)
            })
            root.addView(body)
        } else {
            root.addView(leftColumn)
            root.addView(rightColumn)
        }

        root.addView(label("NEXVOR  •  BUILT FOR THE BIG SCREEN", 11f, 0xFF717D9D.toInt()).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(26), dp(8), dp(8))
        })
        scroll.addView(root)
        setContentView(scroll)
        refreshStatus()
        preview.requestFocus()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun panelBackground(
        color: Int,
        radius: Int,
        stroke: Int = 0x334F5C7D
    ) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun label(
        value: String,
        size: Float,
        color: Int,
        medium: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.START
        textDirection = View.TEXT_DIRECTION_RTL
        includeFontPadding = false
        typeface = android.graphics.Typeface.create(
            if (medium) "sans-serif-medium" else "sans-serif",
            android.graphics.Typeface.NORMAL
        )
        setPadding(dp(2), dp(5), dp(2), dp(5))
    }

    private fun sectionCard(parent: LinearLayout, title: String, subtitle: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(14))
            background = panelBackground(0xFF111A2B.toInt(), 22, 0x334C5B7A)
        }
        card.addView(TextView(this).apply {
            text = title
            textSize = 19f
            setTextColor(0xFFD5C7FF.toInt())
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            textDirection = View.TEXT_DIRECTION_RTL
            includeFontPadding = false
        })
        card.addView(TextView(this).apply {
            text = subtitle
            textSize = 12f
            setTextColor(0xFF98A6C3.toInt())
            textDirection = View.TEXT_DIRECTION_RTL
            includeFontPadding = false
            setPadding(0, dp(5), 0, dp(10))
        })
        parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(14)
        })
        return card
    }

    private fun addSettingRow(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        symbol: String,
        action: () -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = panelBackground(0xFF19243A.toInt(), 16, 0x334A5875)
            contentDescription = title + ". " + subtitle
            setOnFocusChangeListener { view, hasFocus ->
                view.scaleX = if (hasFocus) 1.018f else 1f
                view.scaleY = if (hasFocus) 1.018f else 1f
                view.elevation = if (hasFocus) dp(7).toFloat() else 0f
                view.background = panelBackground(
                    if (hasFocus) 0xFF2A3152.toInt() else 0xFF19243A.toInt(),
                    16,
                    if (hasFocus) 0xFFD0BFFF.toInt() else 0x334A5875
                )
            }
            setOnClickListener { action() }
        }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        texts.addView(TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(0xFFF4F3FF.toInt())
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            textDirection = View.TEXT_DIRECTION_RTL
            includeFontPadding = false
        })
        texts.addView(TextView(this).apply {
            text = subtitle
            textSize = 11.5f
            setTextColor(0xFFA8B4CC.toInt())
            textDirection = View.TEXT_DIRECTION_RTL
            includeFontPadding = false
            setPadding(0, dp(4), 0, 0)
        })
        row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(this).apply {
            text = symbol
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(0xFFCBB9FF.toInt())
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        parent.addView(row, LinearLayout.LayoutParams(-1, dp(68)).apply {
            topMargin = dp(4)
            bottomMargin = dp(4)
        })
    }

    private fun addQuickAction(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        action: () -> Unit
    ): TextView {
        val button = TextView(this).apply {
            text = title + "\n" + subtitle
            textSize = 15f
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            textDirection = View.TEXT_DIRECTION_RTL
            includeFontPadding = false
            setTextColor(0xFFF7F4FF.toInt())
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = panelBackground(0xFF453A72.toInt(), 18, 0x99C2ADFF.toInt())
            setOnFocusChangeListener { view, hasFocus ->
                view.scaleX = if (hasFocus) 1.025f else 1f
                view.scaleY = if (hasFocus) 1.025f else 1f
                view.background = panelBackground(
                    if (hasFocus) 0xFF6655A0.toInt() else 0xFF453A72.toInt(),
                    18,
                    if (hasFocus) 0xFFE3D8FF.toInt() else 0x99C2ADFF.toInt()
                )
            }
            setOnClickListener { action() }
        }
        parent.addView(button, LinearLayout.LayoutParams(0, -1, 1f).apply {
            if (parent.childCount == 0) marginEnd = dp(8) else marginStart = dp(8)
        })
        return button
    }

    private fun chooseImages() {
        val candidates = listOf(
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            },
            Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            Intent(Intent.ACTION_PICK).apply {
                setDataAndType(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        )
        var lastError: Exception? = null
        for (intent in candidates) {
            try {
                startActivityForResult(intent, 4102)
                return
            } catch (error: android.content.ActivityNotFoundException) {
                lastError = error
            } catch (error: SecurityException) {
                lastError = error
            }
        }
        AlertDialog.Builder(this)
            .setTitle("انتخاب‌گر عکس در دسترس نیست")
            .setMessage("تلویزیون هیچ ابزار سازگاری برای بازکردن عکس‌ها معرفی نکرده است. یک فایل‌منیجر یا گالری سازگار نصب کن؛ بعد دوباره «افزودن عکس» را بزن.")
            .setPositiveButton("متوجه شدم", null)
            .show()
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
            val savedUri = runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                uri
            }.getOrElse {
                runCatching {
                    val target = java.io.File(filesDir, "photo_${System.currentTimeMillis()}_${existing.size}.img")
                    contentResolver.openInputStream(uri)?.use { input ->
                        java.io.FileOutputStream(target).use { output ->
                            val buffer = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total > 25L * 1024L * 1024L) throw java.io.IOException("Image exceeds 25 MB")
                                output.write(buffer, 0, count)
                            }
                        }
                    } ?: throw java.io.IOException("Unable to read selected image")
                    Uri.fromFile(target)
                }.getOrNull()
            }
            if (savedUri != null && !existing.contains(savedUri.toString())) {
                existing.add(savedUri.toString())
            }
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

    private fun chooseCrossfadeDuration() {
        val seconds = intArrayOf(1, 2, 3, 5, 7)
        val labels = arrayOf("۱ ثانیه", "۲ ثانیه", "۳ ثانیه", "۵ ثانیه", "۷ ثانیه")
        val current = prefs.getInt("crossfade_duration_sec", 3)
        AlertDialog.Builder(this)
            .setTitle("مدت انتقال تصاویر")
            .setSingleChoiceItems(labels, seconds.indexOf(current).coerceAtLeast(2)) { dialog, which ->
                prefs.edit().putInt("crossfade_duration_sec", seconds[which]).apply()
                dialog.dismiss()
                toast("مدت انتقال ذخیره شد.")
            }
            .setNegativeButton("بستن", null)
            .show()
    }

    private fun editClockSize() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(18), dp(24), dp(8))
        }
        val value = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFF1EDFF.toInt())
        }
        val seek = SeekBar(this).apply {
            max = 50
            progress = (prefs.getInt("clock_scale", 100) - 75).coerceIn(0, 50)
            isFocusable = true
        }
        fun update() { value.text = "اندازه ساعت: " + (seek.progress + 75) + "٪" }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) { update() }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        update()
        layout.addView(value)
        layout.addView(seek)
        AlertDialog.Builder(this)
            .setTitle("اندازه ساعت")
            .setView(layout)
            .setPositiveButton("ذخیره") { _, _ ->
                prefs.edit().putInt("clock_scale", seek.progress + 75).apply()
                toast("اندازه ساعت ذخیره شد.")
            }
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
            "تعویض تصادفی تصاویر" to "shuffle_images",
            "حرکت آرام ذرات و افکت‌ها" to "ambient_motion"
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
        "show_clock", "show_date", "show_weather", "show_brand", "clock_24h", "ambient_motion" -> true
        else -> false
    }

    private fun editClockStyle() {
        val styles = arrayOf("مدرن و نازک", "خوانا و متعادل", "فشرده و دیجیتال", "گرد و نرم")
        val current = prefs.getInt("clock_style", 0).coerceIn(0, 3)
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
        toast("در حال بررسی آب‌وهوا برای " + city + " ...")
        WeatherRepository.load(this, city, true) { result ->
            if (result != null) {
                val details = buildString {
                    append(city).append("\n")
                    append(result.temperature).append("  •  ").append(result.description)
                    if (result.humidity.isNotBlank()) append("\nرطوبت: ").append(result.humidity).append("٪")
                    if (result.feelsLike.isNotBlank()) append("\nدمای احساسی: ").append(result.feelsLike).append("°")
                    if (result.windSpeed.isNotBlank()) append("\nسرعت باد: ").append(result.windSpeed).append(" km/h")
                    append("\n\nمنبع: ").append(result.provider)
                    if (result.isStale) {
                        append("\n\nاتصال تازه برقرار نشد؛ این اطلاعات از حافظه ذخیره‌شده است.")
                        append("\n").append(prefs.getString("weather_error", ""))
                    } else {
                        append("\n\nاطلاعات با موفقیت تازه‌سازی شد.")
                    }
                }
                AlertDialog.Builder(this)
                    .setTitle(if (result.isStale) "نمایش آخرین اطلاعات ذخیره‌شده" else "آب‌وهوا به‌روز است")
                    .setMessage(details)
                    .setPositiveButton("باشه", null)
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
        status.text = "وضعیت فعلی  •  شهر: " + city + "   |   تصاویر: " + imageCount +
            (if (remote.isNullOrBlank()) "" else " + لینک") + "   |   هر تصویر: " + intervalText
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}