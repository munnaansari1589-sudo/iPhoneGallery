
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
    private lateinit var message: TextView

    private val blue = Color.rgb(52, 120, 246)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createScreen()

        if (hasPermission()) {
            loadPhotos()
        } else {
            requestPhotoPermission()
        }
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 247, 247))
        }

        val header = TextView(this).apply {
            text = "Photos"
            textSize = 30f
            setTextColor(Color.BLACK)
            setPadding(20, 35, 20, 20)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        root.addView(header)

        message = TextView(this).apply {
            text = "Loading photos..."
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }

        root.addView(
            message,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val scroll = ScrollView(this)

        grid = GridLayout(this).apply {
            columnCount = 3
            setPadding(3, 3, 3, 3)
        }

        scroll.addView(grid)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        val bottom = TextView(this).apply {
            text = "▦   Library          ◫   Albums          ♡   Favorites"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(blue)
            setPadding(8, 18, 8, 18)
            setBackgroundColor(Color.WHITE)
        }

        root.addView(bottom)
        setContentView(root)
    }

    private fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 34) {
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
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 101) {
            if (hasPermission()) {
                loadPhotos()
            } else {
                message.text = "Photo permission is required to show photos."
            }
        }
    }

    private fun loadPhotos() {
        grid.removeAllViews()
        message.text = "Loading photos..."

        var count = 0

        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Images.Media._ID
        )

        try {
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
                    count++
                }
            }

            message.text = if (count == 0) {
                "No photos found on this device."
            } else {
                "$count Photos"
            }

        } catch (e: Exception) {
            message.text = "Unable to load photos."
        }
    }

    private fun addPhoto(uri: Uri) {
        val image = ImageView(this)

        val size = (resources.displayMetrics.widthPixels / 3) - 3

        val params = GridLayout.LayoutParams().apply {
            width = size
            height = size
            setMargins(1, 1, 1, 1)
        }

        image.layoutParams = params
        image.scaleType = ImageView.ScaleType.CENTER_CROP

        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val source = ImageDecoder.createSource(
                    contentResolver,
                    uri
                )
                image.setImageBitmap(
                    ImageDecoder.decodeBitmap(source)
                )
            } else {
                contentResolver.openInputStream(uri).use {
                    image.setImageBitmap(
                        BitmapFactory.decodeStream(it)
                    )
                }
            }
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
            if (Build.VERSION.SDK_INT >= 29) {
                image.setImageBitmap(
                    ImageDecoder.decodeBitmap(
                        ImageDecoder.createSource(contentResolver, uri)
                    )
                )
            } else {
                contentResolver.openInputStream(uri).use {
                    image.setImageBitmap(
                        BitmapFactory.decodeStream(it)
                    )
                }
            }
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Cannot open photo",
                Toast.LENGTH_SHORT
            ).show()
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
