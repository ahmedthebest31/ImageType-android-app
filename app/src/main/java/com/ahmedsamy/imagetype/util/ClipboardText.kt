package com.ahmedsamy.imagetype.util

/**
 * Decides what a paste should insert.
 *
 * The clipboard can hold nothing at all, something that is not text (an image, a file),
 * or text that is only whitespace. All three leave the editor unchanged, and the caller
 * says so instead of doing nothing at all.
 */
object ClipboardText {
    fun from(hasClip: Boolean, isPlainText: Boolean, text: String?): String? =
        if (hasClip && isPlainText) text?.takeIf { it.isNotBlank() } else null
}
