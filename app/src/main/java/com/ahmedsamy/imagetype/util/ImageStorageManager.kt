package com.ahmedsamy.imagetype.util

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ImageStorageManager(private val context: Context) {
    private val TAG = "ImageStorageManager"

    enum class SaveOutcome { SAVED, FAILED, PERMISSION_DENIED }

    fun saveToGallery(
        bitmap: Bitmap,
        quality: Int,
        bgType: BgType,
        scope: CoroutineScope,
        onFinished: (SaveOutcome) -> Unit
    ) {
        if (!hasLegacyStorageAccess()) {
            // Nothing is attempted and nothing fails quietly: the caller is told the
            // permission is missing so it can explain and offer sharing instead.
            onFinished(SaveOutcome.PERMISSION_DENIED)
            return
        }
        scope.launch(Dispatchers.IO) {
            var success = false
            try {
                val format = if (bgType == BgType.Transparent) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val extension = if (bgType == BgType.Transparent) "png" else "jpg"
                val mimeType = if (bgType == BgType.Transparent) "image/png" else "image/jpeg"
                val filename = "ImageType_${System.currentTimeMillis()}.$extension"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ImageType")
                        // Hidden until the bytes are all there, so nothing else in the
                        // gallery ever sees a half-written file.
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val imageUri: Uri? = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    if (imageUri != null) {
                        try {
                            resolver.openOutputStream(imageUri).use { outStream ->
                                if (outStream != null) {
                                    success = bitmap.compress(format, quality, outStream)
                                }
                            }
                            if (success) {
                                val published = ContentValues().apply {
                                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                                }
                                resolver.update(imageUri, published, null, null)
                            }
                        } finally {
                            // A row with nothing in it used to stay behind, so a save that
                            // failed still left a broken picture in the user's gallery.
                            if (!success) {
                                runCatching { resolver.delete(imageUri, null, null) }
                            }
                        }
                    }
                } else {
                    val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).resolve("ImageType")
                    if (!imagesDir.exists()) imagesDir.mkdirs()
                    val file = File(imagesDir, filename)
                    FileOutputStream(file).use { outStream ->
                        success = bitmap.compress(format, quality, outStream)
                    }
                    @Suppress("DEPRECATION")
                    val mediaScanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE)
                    mediaScanIntent.data = Uri.fromFile(file)
                    context.sendBroadcast(mediaScanIntent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Save to Gallery Error", e)
            }
            withContext(Dispatchers.Main) {
                onFinished(if (success) SaveOutcome.SAVED else SaveOutcome.FAILED)
            }
        }
    }

    /**
     * Below Android 10 the gallery write goes straight to the public Pictures
     * folder, which needs WRITE_EXTERNAL_STORAGE. From Android 10 MediaStore
     * handles it and no permission exists to check.
     */
    private fun hasLegacyStorageAccess(): Boolean {
        if (!GallerySavePermission.isLegacySdk(Build.VERSION.SDK_INT)) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun shareImage(
        bitmap: Bitmap,
        quality: Int,
        bgType: BgType,
        chooserTitle: String,
        scope: CoroutineScope,
        onFinished: (Boolean) -> Unit
    ) {
        scope.launch(Dispatchers.IO) {
            try {
                val format = if (bgType == BgType.Transparent) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val extension = if (bgType == BgType.Transparent) "png" else "jpg"

                val cachePath = File(context.cacheDir, "shared_images")
                cachePath.mkdirs()
                val file = File(cachePath, "ImageType_share.$extension")
                val stream = FileOutputStream(file)
                bitmap.compress(format, quality, stream)
                stream.close()

                val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                if (contentUri != null) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        setDataAndType(contentUri, context.contentResolver.getType(contentUri))
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        type = "image/*"
                    }
                    val chooser = Intent.createChooser(shareIntent, chooserTitle)
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                    withContext(Dispatchers.Main) { onFinished(true) }
                } else {
                    withContext(Dispatchers.Main) { onFinished(false) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Sharing image error details", e)
                withContext(Dispatchers.Main) { onFinished(false) }
            }
        }
    }
}
