package com.ahmedsamy.imagetype

import com.ahmedsamy.imagetype.util.ClipboardText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardTextTest {

    @Test
    fun plainTextIsPasted() {
        assertEquals("hello", ClipboardText.from(hasClip = true, isPlainText = true, text = "hello"))
    }

    @Test
    fun whitespaceOnlyIsNotPasted() {
        assertNull(ClipboardText.from(hasClip = true, isPlainText = true, text = "   \n "))
        assertNull(ClipboardText.from(hasClip = true, isPlainText = true, text = ""))
    }

    @Test
    fun anEmptyClipboardGivesNothing() {
        assertNull(ClipboardText.from(hasClip = false, isPlainText = false, text = null))
    }

    @Test
    fun nonTextClipboardContentGivesNothing() {
        assertNull(ClipboardText.from(hasClip = true, isPlainText = false, text = "caption of an image"))
    }
}
