package com.ahmedsamy.imagetype

import android.content.Context
import android.graphics.Typeface
import android.text.Layout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.test.core.app.ApplicationProvider
import com.ahmedsamy.imagetype.util.ImageGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Phase2RenderingTest {

    @Test
    fun fitText_doesNotSplitSingleLongWord() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val generator = ImageGenerator(context)
        val paint = TextPaint().apply {
            isAntiAlias = true
            typeface = Typeface.DEFAULT
        }

        val text = "ImageType"
        val maxWidth = 220f
        val maxHeight = 600f

        val chosenSize = generator.binarySearchBestFontSize(
            text = text,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            paint = paint,
            alignment = Layout.Alignment.ALIGN_CENTER
        )

        paint.textSize = chosenSize
        val widestWord = generator.widestWordWidth(text, paint)

        assertTrue("Chosen size should keep the whole word within max width", widestWord <= maxWidth + 0.5f)
        assertTrue("Chosen size should be above minimum", chosenSize > 10f)
    }

    @Test
    fun resolveTextDirection_mixedArabicEnglish_usesFirstStrongRtl() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val generator = ImageGenerator(context)

        val direction = generator.resolveTextDirection("تطوير: Ahmed Samy")

        assertEquals(TextDirectionHeuristics.FIRSTSTRONG_RTL, direction)
        assertTrue(generator.firstStrongIsRtl("تطوير: Ahmed Samy") == true)
    }

    @Test
    fun resolveTextDirection_englishFirst_usesFirstStrongLtr() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val generator = ImageGenerator(context)

        val direction = generator.resolveTextDirection("ImageType تطوير")

        assertEquals(TextDirectionHeuristics.FIRSTSTRONG_LTR, direction)
        assertFalse(generator.firstStrongIsRtl("ImageType تطوير") == true)
    }

}
