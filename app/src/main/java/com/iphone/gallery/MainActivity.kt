package com.iphone.gallery

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.widget.*
import android.view.Gravity
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.view.ViewGroup
import android.app.AlertDialog

class MainActivity : Activity() {

    private lateinit var grid: GridLayout

    private val blue = Color.rgb(52, 120, 246)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(247, 247, 247)
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        createScreen()

        if (hasPermission()) {
            loadPhotos()
        } else {
            requestPhotoPermission()
        }
    }

    private fun createScreen() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.rgb(247, 247, 247))

        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.setPadding(20, 24, 20, 16)

        val title = TextView(this)
        title.text = "Photos"
        title.textSize = 30f
        title.setTextColor(Color.BLACK)
        title.setTypeface(null, android.graphics.Typeface.BOLD)

        val subtitle = TextView(this)
        subtitle.text = "Your memories, beautifully organized"
        subtitle.textSize = 13f
        subtitle.setTextColor(Color.GRAY)

        header.addView(title)
        header.addView(subtitle)
        root.addView(header)

        val scroll = ScrollView(this)
        grid = GridLayout(this)
        grid.columnCount = 3
        grid.setPadding(3, 3, 3, 3)

        scroll.addView(grid)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        val bottom = TextView(this)
        bottom.text = "▦   Library          ◫   Albums          ♡   Favorites"
        bottom.textSize = 14f
        bottom.gravity = Gravity.CENTER
        bottom.setTextColor(blue)
        bottom.setPadding(8, 18, 8, 18)
        bottom.setBackgroundColor(Color.WHITE)

        root.addView(bottom)
        setContentView(root)
    }

    private fun hasPermission(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= 34) {
            checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                PackageManager.PERMISSION_GRANTED
        } else if (Build.VERSION.SDK_INT >= 33) {
            checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
        return permissions
    }

    private fun requestPhotoPermission() {
        val permissions = if (Build.VERSION.SDK_INT >= 34) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        } else if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        requestPermissions(permissions, 101)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && hasPermission()) {
            loadPhotos()
        }
    }

    private fun loadPhotos() {
        grid.removeAllViews()

        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )

        contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->

            val idColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Images.Media._ID
            )

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val uri = Uri.withAppendedPath(
                    collection,
                    id.toString()
                )

                addPhoto(uri)
            }
        }
    }

    private fun addPhoto(uri: Uri) {
        val image = ImageView(this)

        val size = (resources.displayMetrics.widthPixels / 3) - 3

        val params = GridLayout.LayoutParams()
        params.width = size
        params.height = size
        params.setMargins(1, 1, 1, 1)

        image.layoutParams = params
        image.scaleType = ImageView.ScaleType.CENTER_CROP

        try {
            val bitmap = if (Build.VERSION.SDK_INT >= 29) {
                val source = ImageDecoder.createSource(
                    contentResolver,
                    uri
                )
                ImageDecoder.decodeBitmap(source)
            } else {
                contentResolver.openInputStream(uri).use {
                    BitmapFactory.decodeStream(it)
                }
            }

            image.setImageBitmap(bitmap)
        } catch (e: Exception) {
            image.setBackgroundColor(Color.LTGRAY)
        }

        image.setOnClickListener {
            showPhoto(uri)
        }

        grid.addView(image)
    }

    private fun showPhoto(uri: Uri) {
        val image = ImageView(this)

        try {
            val bitmap = if (Build.VERSION.SDK_INT >= 29) {
                ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(contentResolver, uri)
                )
            } else {
                contentResolver.openInputStream(uri).use {
                    BitmapFactory.decodeStream(it)
                }
            }
            image.setImageBitmap(bitmap)
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open photo", Toast.LENGTH_SHORT).show()
            return
        }

        image.adjustViewBounds = true
        image.scaleType = ImageView.ScaleType.FIT_CENTER

        AlertDialog.Builder(this)
            .setView(image)
            .setPositiveButton("Close", null)
            .show()
    }
}
