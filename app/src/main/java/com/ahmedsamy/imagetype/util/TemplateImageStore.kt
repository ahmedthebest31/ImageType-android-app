package com.ahmedsamy.imagetype.util

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.util.Locale

/**
 * The background picture a template was made with.
 *
 * A template used to record only that a picture had been chosen, never the picture itself.
 * The URI the photo picker returns is a permission that lives as long as the process that
 * asked for it, so a template loaded after the app had been closed had nothing left to
 * draw and came back on a solid colour. The bytes are copied in here instead, into the
 * app's own storage, which stays readable for as long as the template exists.
 */
class TemplateImageStore(private val context: Context) {
    private val TAG = "TemplateImageStore"

    /**
     * Copies the chosen picture in and returns the name it is stored under, or null when it
     * could not be read. A template is then saved without a picture rather than with a
     * reference to one that will not be there next time.
     */
    fun save(templateId: String, source: Uri): String? {
        val name = "$templateId.${extensionFor(source)}"
        val target = File(directory(), name)
        return try {
            val copied = context.contentResolver.openInputStream(source)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            if (copied == null || target.length() == 0L) {
                target.delete()
                Log.e(TAG, "The chosen picture could not be read, so the template keeps none")
                null
            } else {
                name
            }
        } catch (e: Exception) {
            target.delete()
            Log.e(TAG, "Could not copy a template background", e)
            null
        }
    }

    /** The stored picture as a URI the renderer can read, or null when it is gone. */
    fun uriFor(name: String): Uri? {
        val file = fileFor(name) ?: return null
        return if (file.isFile && file.length() > 0L) Uri.fromFile(file) else null
    }

    fun delete(name: String?) {
        val file = name?.let { fileFor(it) } ?: return
        if (file.exists() && !file.delete()) {
            Log.e(TAG, "Could not remove a template background")
        }
    }

    private fun directory(): File = File(context.filesDir, DIRECTORY).apply { if (!exists()) mkdirs() }

    /** Only names this store wrote are resolved: a stored name never points outside it. */
    private fun fileFor(name: String): File? {
        if (name.isBlank() || name.contains('/') || name.contains('\\')) return null
        return File(directory(), name)
    }

    private fun extensionFor(source: Uri): String {
        val type = runCatching { context.contentResolver.getType(source) }.getOrNull()
        val subtype = type?.substringAfter('/', "")?.lowercase(Locale.ROOT)
        return if (subtype != null && subtype in KNOWN_EXTENSIONS) subtype else DEFAULT_EXTENSION
    }

    companion object {
        private const val DIRECTORY = "template-images"
        private const val DEFAULT_EXTENSION = "img"
        private val KNOWN_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "heic", "heif", "gif", "bmp")
    }
}
