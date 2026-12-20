package com.ahmedsamy.imagetype.util

import android.content.Intent

/**
 * Reads the text another app hands over with ACTION_SEND.
 *
 * Kept out of the activity so the parsing can be tested without a device, and
 * so the same rule applies whether the share started the app or arrived while
 * it was already open.
 */
object ShareIntent {

    private const val PLAIN_TEXT = "text/plain"

    /** The shared text, or null when this is not a usable plain-text share. */
    fun textFrom(intent: Intent?): String? {
        if (intent == null) return null
        if (intent.action != Intent.ACTION_SEND) return null
        if (intent.type != PLAIN_TEXT) return null
        // getCharSequenceExtra, not getStringExtra: plenty of apps share a Spanned
        // (formatted text) rather than a String, and getStringExtra answers null for
        // those, which dropped the share without a word.
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT) ?: return null
        return text.toString().takeIf { it.isNotBlank() }
    }
}
