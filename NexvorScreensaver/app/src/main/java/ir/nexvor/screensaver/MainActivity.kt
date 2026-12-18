package ir.nexvor.screensaver

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("nexvor", MODE_PRIVATE) }
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 24, 48, 24)
            setBackgroundColor(0xFF090B18.toInt())
        }
        fun label(value: String, size: Float, color: Int = 0xFFFFFFFF.toInt()) =
            TextView(this).apply { text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER; setPadding(8, 8, 8, 8) }
        root.addView(label("NEXVOR", 36f, 0xFFB79CFF.toInt()))
        root.addView(label("SMART AMBIENT DISPLAY  •  v1.0.0", 13f, 0xFF8F94AD.toInt()))
        root.addView(label("تنظیمات اسکرین‌سیور", 22f))
        status = label("", 14f, 0xFF9FE8C1.toInt())
        root.addView(status)
        addButton(root, "انتخاب تصویر از حافظه یا فلش") { chooseImage() }
        addButton(root, "تنظیم شهر آب‌وهوا") { editCity() }
        addButton(root, "پیش‌نمایش اسکرین‌سیور") { startActivity(Intent(this, PreviewActivity::class.java)) }
        addButton(root, "انتخاب اسکرین‌سیور در تنظیمات اندروید") {
            runCatching { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                .onFailure { AlertDialog.Builder(this).setMessage("از تنظیمات نمایشگر، بخش Screen saver را باز کن.").setPositiveButton("باشه", null).show() }
        }
        addButton(root, "حذف تصویر پس‌زمینه") { prefs.edit().remove("background_uri").apply(); refreshStatus() }
        setContentView(root)
        refreshStatus()
    }

    private fun addButton(root: LinearLayout, title: String, action: () -> Unit) {
        root.addView(Button(this).apply {
            text = title
            textSize = 16f
            isFocusable = true
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, 58).apply { topMargin = 6; bottomMargin = 6 })
    }

    private fun chooseImage() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 4102)
    }

    @Deprecated("Use Activity Result API in a future update")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 4102 && resultCode == RESULT_OK) data?.data?.let { uri: Uri ->
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            prefs.edit().putString("background_uri", uri.toString()).apply()
            refreshStatus()
        }
    }

    private fun editCity() {
        val input = EditText(this).apply { setText(prefs.getString("city", "Tehran")); hint = "مثلاً Tehran"; isSingleLine = true }
        AlertDialog.Builder(this).setTitle("شهر آب‌وهوا").setView(input)
            .setPositiveButton("ذخیره") { _, _ -> prefs.edit().putString("city", input.text.toString().trim()).apply(); refreshStatus() }
            .setNegativeButton("انصراف", null).show()
    }

    private fun refreshStatus() {
        val image = prefs.getString("background_uri", null)
        status.text = "شهر: " + prefs.getString("city", "Tehran") + "   •   تصویر: " + if (image == null) "پیش‌فرض" else "انتخاب شده"
    }
}
