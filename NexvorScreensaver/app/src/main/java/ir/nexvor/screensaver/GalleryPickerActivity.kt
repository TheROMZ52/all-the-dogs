package ir.nexvor.screensaver

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class GalleryPickerActivity : Activity() {
    private val photos = mutableListOf<Photo>()
    private val selected = linkedSetOf<Uri>()
    private lateinit var grid: GridView
    private lateinit var adapter: PhotoAdapter
    private lateinit var countButton: TextView
    private lateinit var empty: TextView

    private data class Photo(val uri: Uri, val id: Long, val name: String)
    private data class Holder(val image: ImageView, val mark: TextView)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 11, 22)
        window.navigationBarColor = Color.rgb(8, 11, 22)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(26), dp(18), dp(26), dp(18))
            setBackgroundColor(Color.rgb(8, 11, 22))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.nexvor_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Nexvor"
        }, LinearLayout.LayoutParams(dp(58), dp(58)))
        val titleBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        titleBlock.addView(TextView(this).apply {
            text = "گالری Nexvor"
            textSize = 23f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        titleBlock.addView(TextView(this).apply {
            text = "عکس‌ها را با دکمه OK انتخاب کن؛ امکان انتخاب چند عکس وجود دارد."
            textSize = 12f
            setTextColor(0xFF9EABC7.toInt())
        })
        header.addView(titleBlock, LinearLayout.LayoutParams(0, -2, 1f))
        val close = actionButton("بازگشت") { finish() }
        header.addView(close, LinearLayout.LayoutParams(dp(126), dp(52)))
        root.addView(header, LinearLayout.LayoutParams(-1, dp(68)))

        val divider = View(this).apply { setBackgroundColor(0x334C5B7A) }
        root.addView(divider, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(12)
            bottomMargin = dp(12)
        })

        grid = GridView(this).apply {
            numColumns = 4
            columnWidth = dp(190)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(12)
            verticalSpacing = dp(12)
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            clipToPadding = false
            isFocusable = true
            isFocusableInTouchMode = true
        }
        adapter = PhotoAdapter()
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, position, _ ->
            togglePhoto(position)
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))

        empty = TextView(this).apply {
            text = "هنوز عکسی پیدا نشده است.\nعکس‌ها را در حافظه تلویزیون یا فلش قرار بده و دوباره وارد گالری شو."
            textSize = 17f
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setTextColor(0xFFB7C2D9.toInt())
            visibility = View.GONE
        }
        root.addView(empty, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val hint = TextView(this).apply {
            text = "حداکثر ۸ تصویر  •  حرکت با جهت‌ها  •  انتخاب با OK"
            textSize = 12f
            setTextColor(0xFF8795B2.toInt())
        }
        footer.addView(hint, LinearLayout.LayoutParams(0, -2, 1f))
        countButton = actionButton("افزودن انتخاب‌شده (۰)") { finishSelection() }
        footer.addView(countButton, LinearLayout.LayoutParams(dp(260), dp(58)))
        root.addView(footer, LinearLayout.LayoutParams(-1, dp(70)).apply {
            topMargin = dp(12)
        })

        setContentView(root)
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 5201)
        } else {
            loadPhotos()
        }
    }

    private fun loadPhotos() {
        photos.clear()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )
        val sort = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(collection, projection, null, null, sort)
            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameColumn = it.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                while (it.moveToNext()) {
                    val id = it.getLong(idColumn)
                    val uri = Uri.withAppendedPath(collection, id.toString())
                    val name = if (nameColumn >= 0) it.getString(nameColumn).orEmpty() else "تصویر"
                    photos.add(Photo(uri, id, name))
                }
            }
        } catch (_: Exception) {
            // Keep the empty state visible if the TV media index is unavailable.
        }
        adapter.notifyDataSetChanged()
        val hasPhotos = photos.isNotEmpty()
        grid.visibility = if (hasPhotos) View.VISIBLE else View.GONE
        empty.visibility = if (hasPhotos) View.GONE else View.VISIBLE
        updateCount()
    }

    private fun togglePhoto(position: Int) {
        val photo = photos.getOrNull(position) ?: return
        if (selected.contains(photo.uri)) {
            selected.remove(photo.uri)
        } else if (selected.size < 8) {
            selected.add(photo.uri)
        } else {
            android.widget.Toast.makeText(this, "حداکثر ۸ عکس می‌توانی انتخاب کنی.", android.widget.Toast.LENGTH_SHORT).show()
        }
        adapter.notifyDataSetChanged()
        updateCount()
    }

    private fun finishSelection() {
        if (selected.isEmpty()) {
            android.widget.Toast.makeText(this, "اول حداقل یک عکس انتخاب کن.", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val uris = selected.toList()
        val result = Intent().apply {
            data = uris.first()
            clipData = ClipData.newUri(contentResolver, "Nexvor photos", uris.first()).also { clip ->
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        setResult(RESULT_OK, result)
        finish()
    }

    private fun updateCount() {
        if (::countButton.isInitialized) {
            countButton.text = "افزودن انتخاب‌شده (" + selected.size.toString() + ")"
            countButton.alpha = if (selected.isEmpty()) 0.65f else 1f
        }
    }

    private fun actionButton(textValue: String, action: () -> Unit) = TextView(this).apply {
        text = textValue
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        isFocusable = true
        isFocusableInTouchMode = true
        background = rounded(0xFF493B78.toInt(), 16, 0xFF9C87D5.toInt())
        setOnFocusChangeListener { view, focus ->
            view.scaleX = if (focus) 1.035f else 1f
            view.scaleY = if (focus) 1.035f else 1f
            view.background = rounded(
                if (focus) 0xFF65539F.toInt() else 0xFF493B78.toInt(),
                16,
                if (focus) Color.WHITE else 0xFF9C87D5.toInt()
            )
        }
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 5201) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) loadPhotos()
            else {
                empty.text = "برای نمایش عکس‌های دستگاه، دسترسی رسانه را تأیید کن.\nاز تنظیمات برنامه هم می‌توانی دسترسی را فعال کنی."
                empty.visibility = View.VISIBLE
                grid.visibility = View.GONE
            }
        }
    }

    private inner class PhotoAdapter : BaseAdapter() {
        override fun getCount() = photos.size
        override fun getItem(position: Int) = photos[position]
        override fun getItemId(position: Int) = photos[position].id

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val frame: FrameLayout
            val holder: Holder
            if (convertView == null) {
                frame = FrameLayout(this@GalleryPickerActivity).apply {
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    background = rounded(0xFF172237.toInt(), 14, 0x554C5B7A)
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                    setOnClickListener { togglePhoto(position) }
                    setOnFocusChangeListener { view, focused ->
                        view.scaleX = if (focused) 1.045f else 1f
                        view.scaleY = if (focused) 1.045f else 1f
                        view.background = rounded(
                            if (focused) 0xFF342B58.toInt() else 0xFF172237.toInt(),
                            14,
                            if (focused) Color.WHITE else 0x554C5B7A
                        )
                    }
                }
                val image = ImageView(this@GalleryPickerActivity).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = rounded(0xFF202B42.toInt(), 10, Color.TRANSPARENT)
                }
                frame.addView(image, FrameLayout.LayoutParams(-1, -1))
                val mark = TextView(this@GalleryPickerActivity).apply {
                    textSize = 19f
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    background = rounded(0xCC493B78.toInt(), 18, 0xFFD8CCFF.toInt())
                }
                frame.addView(mark, FrameLayout.LayoutParams(dp(34), dp(34), Gravity.TOP or Gravity.END).apply {
                    setMargins(0, dp(7), dp(7), 0)
                })
                holder = Holder(image, mark)
                frame.tag = holder
            } else {
                frame = convertView as FrameLayout
                holder = frame.tag as Holder
            }
            val photo = photos[position]
            holder.image.setImageBitmap(loadBitmap(photo))
            val isSelected = selected.contains(photo.uri)
            holder.mark.text = if (isSelected) "✓" else "+"
            holder.mark.visibility = View.VISIBLE
            frame.background = rounded(
                if (isSelected) 0xFF44376F.toInt() else 0xFF172237.toInt(),
                14,
                if (isSelected) 0xFFE0D5FF.toInt() else 0x554C5B7A
            )
            frame.contentDescription = photo.name + if (isSelected) "، انتخاب شده" else "، انتخاب نشده"
            return frame
        }

        private fun loadBitmap(photo: Photo): Bitmap? {
            return try {
                if (Build.VERSION.SDK_INT >= 29) {
                    contentResolver.loadThumbnail(photo.uri, Size(dp(220), dp(160)), null)
                } else {
                    MediaStore.Images.Thumbnails.getThumbnail(
                        contentResolver, photo.id, MediaStore.Images.Thumbnails.MINI_KIND, null
                    )
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
