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
 * What the two text effects actually put on the canvas, measured in pixels rather than
 * assumed from the values handed to Paint.
 *
 * The outline is supposed to hug the letters on every side; the shadow is supposed to sit
 * behind them, below and to the right, and to leave the top edge alone. Those are the
 * differences the two settings exist to offer, so those are what is measured. The renders
 * are also written to build/reports/text-effects, because whether the result is good is a
 * question only a person looking at it can answer.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TextEffectSamplesTest {

    private lateinit var context: Context
    private lateinit var generator: ImageGenerator
    private lateinit var typeface: Typeface
    private lateinit var outputDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        generator = ImageGenerator(context)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        outputDir = File("build/reports/text-effects").apply { mkdirs() }
    }

    private fun render(
        background: TextColor,
        text: TextColor,
        fontSize: Float,
        outline: Boolean,
        shadow: Boolean
    ): Bitmap {
        val bitmap = generator.generate(
            inputText = "ImageType",
            fitText = false,
            fontSize = fontSize,
            textPosition = TextPosition.Center,
            textColor = text,
            textOutline = outline,
            textShadow = shadow,
            dimensions = ImageDimensions.Square,
            bgType = BgType.SolidColor,
            bgColor = background,
            bgImageUri = null,
            typeface = typeface
        )
        assertNotNull("the renderer returned no image", bitmap)
        return bitmap!!
    }

    private fun save(bitmap: Bitmap, name: String) {
        FileOutputStream(File(outputDir, "$name.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /** The rectangle every pixel that is not the background colour falls inside. */
    private data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

    private fun inkBounds(bitmap: Bitmap, background: Int): Bounds? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var left = w
        var top = h
        var right = -1
        var bottom = -1
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (!sameColor(pixels[y * w + x], background)) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }
        return if (right < 0) null else Bounds(left, top, right, bottom)
    }

    private fun sameColor(a: Int, b: Int): Boolean {
        val dr = kotlin.math.abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF))
        val dg = kotlin.math.abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF))
        val db = kotlin.math.abs((a and 0xFF) - (b and 0xFF))
        return dr <= 6 && dg <= 6 && db <= 6
    }

    /**
     * Light text on a dark background, which is where the outline is drawn in black and is
     * therefore visible; on a light background it is white and invisible, which is why this
     * effect is measured here.
     */
    @Test
    fun theOutlineGrowsTheTextOnEverySide() {
        val plain = render(TextColor.CharcoalSlate, TextColor.White, 140f, outline = false, shadow = false)
        val outlined = render(TextColor.CharcoalSlate, TextColor.White, 140f, outline = true, shadow = false)
        save(plain, "control-no-effects-dark")
        save(outlined, "outline-only-dark-background")

        val plainBounds = inkBounds(plain, TextColor.CharcoalSlate.hexColor)!!
        val outlinedBounds = inkBounds(outlined, TextColor.CharcoalSlate.hexColor)!!

        assertTrue(
            "outline must reach above the letters: plain top ${plainBounds.top}, outlined top ${outlinedBounds.top}",
            outlinedBounds.top < plainBounds.top
        )
        assertTrue("outline must reach below the letters", outlinedBounds.bottom > plainBounds.bottom)
        assertTrue("outline must reach left of the letters", outlinedBounds.left < plainBounds.left)
        assertTrue("outline must reach right of the letters", outlinedBounds.right > plainBounds.right)
    }

    @Test
    fun theShadowFallsBelowAndRightAndLeavesTheTopAlone() {
        val plain = render(TextColor.White, TextColor.Black, 140f, outline = false, shadow = false)
        val shadowed = render(TextColor.White, TextColor.Black, 140f, outline = false, shadow = true)
        save(plain, "control-no-effects-light")
        save(shadowed, "shadow-only-light-background")

        val plainBounds = inkBounds(plain, TextColor.White.hexColor)!!
        val shadowBounds = inkBounds(shadowed, TextColor.White.hexColor)!!

        val below = shadowBounds.bottom - plainBounds.bottom
        val above = plainBounds.top - shadowBounds.top
        val right = shadowBounds.right - plainBounds.right
        val left = plainBounds.left - shadowBounds.left
        assertTrue("shadow must fall below the letters, not above them: $below below, $above above", below >= 2 && below > above)
        assertTrue("shadow must fall to the right, not to the left: $right right, $left left", right >= 1 && right > left)
    }

    @Test
    fun theShadowIsVisibleOnADarkBackgroundToo() {
        val plain = render(TextColor.CharcoalSlate, TextColor.White, 140f, outline = false, shadow = false)
        val shadowed = render(TextColor.CharcoalSlate, TextColor.White, 140f, outline = false, shadow = true)
        save(shadowed, "shadow-only-dark-background")

        val plainBounds = inkBounds(plain, TextColor.CharcoalSlate.hexColor)!!
        val shadowBounds = inkBounds(shadowed, TextColor.CharcoalSlate.hexColor)!!
        assertTrue(
            "the shadow has to be visible on a dark background as well: plain bottom ${plainBounds.bottom}, shadow bottom ${shadowBounds.bottom}",
            shadowBounds.bottom > plainBounds.bottom && shadowBounds.right > plainBounds.right
        )
    }

    /** The four pictures worth looking at: light and dark, small and large. */
    @Test
    fun samplesAreWrittenForInspection() {
        save(render(TextColor.White, TextColor.Black, 40f, outline = true, shadow = true), "light-small-both")
        save(render(TextColor.White, TextColor.Black, 140f, outline = true, shadow = true), "light-large-both")
        save(render(TextColor.CharcoalSlate, TextColor.White, 40f, outline = true, shadow = true), "dark-small-both")
        save(render(TextColor.CharcoalSlate, TextColor.White, 140f, outline = true, shadow = true), "dark-large-both")

        val written = outputDir.listFiles()?.map { it.name }?.toSet() ?: emptySet()
        for (name in listOf("light-small-both", "light-large-both", "dark-small-both", "dark-large-both")) {
            assertTrue("$name.png was not written", written.contains("$name.png"))
        }
    }
}
