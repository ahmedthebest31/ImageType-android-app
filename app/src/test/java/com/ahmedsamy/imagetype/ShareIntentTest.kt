package com.ahmedsamy.imagetype

import android.content.Intent
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import com.ahmedsamy.imagetype.util.ShareIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareIntentTest {

    private fun shareIntent(type: String?, text: String?): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type?.let { this.type = it }
            text?.let { putExtra(Intent.EXTRA_TEXT, it) }
        }

    @Test
    fun plainTextShareIsAccepted() {
        assertEquals("hello", ShareIntent.textFrom(shareIntent("text/plain", "hello")))
    }

    @Test
    fun aSecondShareIsReadTheSameWayAsTheFirst() {
        // The activity feeds both the launch intent and onNewIntent through this
        // one function, so a second share can no longer be dropped.
        val first = shareIntent("text/plain", "first")
        val second = shareIntent("text/plain", "second")
        assertEquals("first", ShareIntent.textFrom(first))
        assertEquals("second", ShareIntent.textFrom(second))
    }

    @Test
    fun formattedTextIsAcceptedToo() {
        // getStringExtra answers null for a Spanned, and several apps share one.
        val formatted = SpannableStringBuilder("bold hello").apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, formatted as CharSequence)
        }
        assertEquals("bold hello", ShareIntent.textFrom(intent))
    }

    @Test
    fun blankTextIsIgnored() {
        assertNull(ShareIntent.textFrom(shareIntent("text/plain", "   ")))
        assertNull(ShareIntent.textFrom(shareIntent("text/plain", null)))
    }

    @Test
    fun otherActionsAndTypesAreIgnored() {
        assertNull(ShareIntent.textFrom(Intent(Intent.ACTION_VIEW)))
        assertNull(ShareIntent.textFrom(shareIntent("image/png", "caption")))
        assertNull(ShareIntent.textFrom(null))
    }
}
