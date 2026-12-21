package com.ahmedsamy.imagetype

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import com.ahmedsamy.imagetype.util.BgType
import com.ahmedsamy.imagetype.util.ImageDimensions
import com.ahmedsamy.imagetype.util.ImageGenerator
import com.ahmedsamy.imagetype.util.TextColor
import com.ahmedsamy.imagetype.util.TextPosition
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * A picture of every Arabic family, small and large, so the new faces can be looked at rather
 * than described. The fonts are drawn through the same renderer the app uses, so what comes
 * out is what a person will see on the canvas.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FontSamplesTest {

    private lateinit var context: Context
    private lateinit var generator: ImageGenerator
    private lateinit var outputDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        generator = ImageGenerator(context)
        outputDir = File("build/reports/font-samples").apply { mkdirs() }
    }

    private fun render(family: String, size: Float, bold: Boolean): Bitmap {
        val typeface = FontManager.resolveTypeface(
            context,
            family,
            if (bold) Typeface.BOLD else Typeface.NORMAL,
            isArabic = true
        ).typeface
        val bitmap = generator.generate(
            inputText = "صورة ونص ImageType",
            fitText = false,
            fontSize = size,
            textPosition = TextPosition.Center,
            textColor = TextColor.Black,
            textOutline = false,
            textShadow = false,
            dimensions = ImageDimensions.Square,
            bgType = BgType.SolidColor,
            bgColor = TextColor.White,
            bgImageUri = null,
            typeface = typeface
        )
        assertNotNull("$family produced no image", bitmap)
        return bitmap!!
    }

    @Test
    fun everyArabicFamilyIsDrawnSmallAndLarge() {
        val arabic = FontManager.fontFamilies.filter { FontManager.isArabicCapable(it) }
        assertTrue("no Arabic families to draw", arabic.isNotEmpty())

        for (family in arabic) {
            for ((label, size) in listOf("small" to 40f, "large" to 120f)) {
                val bitmap = render(family, size, bold = false)
                val name = "font-${family.replace(' ', '-')}-$label.png"
                FileOutputStream(File(outputDir, name)).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }

        for (family in listOf("Cairo", "Amiri")) {
            val bitmap = render(family, 120f, bold = true)
            FileOutputStream(File(outputDir, "font-${family.replace(' ', '-')}-bold-large.png")).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }

        assertTrue("no samples were written", (outputDir.listFiles()?.size ?: 0) > 0)
    }
}
