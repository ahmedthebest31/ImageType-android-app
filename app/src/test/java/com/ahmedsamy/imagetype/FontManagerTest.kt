package com.ahmedsamy.imagetype

import android.content.Context
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Guards the rule this app now follows: every font in the picker is a file in
 * the APK, so a name can never point at something that will silently render as
 * the system font.
 */
@RunWith(RobolectricTestRunner::class)
class FontManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun everyOfferedFamilyHasAFileInTheApk() {
        val assets = context.assets
        for (family in FontManager.fontFamilies) {
            val path = FontManager.assetPathFor(family)
            if (family == FontManager.SYSTEM_FONT) {
                assertEquals("the system font must not map to a file", null, path)
                continue
            }
            assertTrue("$family is offered but has no asset", path != null)
            // Throws FileNotFoundException, failing the test, if the file is missing.
            assets.open(path!!).use { stream ->
                assertTrue("$family ($path) is empty", stream.read() >= 0)
            }
        }
    }

    @Test
    fun everyOfferedFamilyResolvesWithoutFallingBack() {
        for (family in FontManager.fontFamilies) {
            val resolved = FontManager.resolveTypeface(context, family, Typeface.NORMAL, isArabic = false)
            assertEquals("$family should be drawn as itself", FontManager.FallbackReason.NONE, resolved.reason)
            assertEquals(family, resolved.actualFamily)
        }
    }

    @Test
    fun aFamilyThatIsNotOfferedIsReportedAndNotSwappedSilently() {
        val resolved = FontManager.resolveTypeface(context, "Comic Sans MS", Typeface.NORMAL, isArabic = false)
        assertEquals(FontManager.FallbackReason.LOAD_FAILED, resolved.reason)
        assertEquals("Comic Sans MS", resolved.requestedFamily)
        assertEquals(FontManager.SYSTEM_FONT, resolved.actualFamily)
    }

    @Test
    fun oldSystemFontNamesBecomeTheSystemFontWithoutAFailureNotice() {
        for (legacy in listOf("Roboto", "Noto Sans", "Droid Sans")) {
            assertEquals(FontManager.SYSTEM_FONT, FontManager.normalize(legacy))
            val resolved = FontManager.resolveTypeface(context, legacy, Typeface.NORMAL, isArabic = false)
            assertEquals(FontManager.FallbackReason.NONE, resolved.reason)
            assertEquals(FontManager.SYSTEM_FONT, resolved.actualFamily)
        }
    }

    @Test
    fun arabicTextInALatinOnlyFamilyIsReportedAsAmiri() {
        for (family in listOf("Oswald", "Open Sans", "Montserrat")) {
            val resolved = FontManager.resolveTypeface(context, family, Typeface.NORMAL, isArabic = true)
            assertEquals(
                "$family cannot draw Arabic and must say so",
                FontManager.FallbackReason.ARABIC_UNSUPPORTED,
                resolved.reason
            )
            assertEquals("Amiri", resolved.actualFamily)
            assertEquals(family, resolved.requestedFamily)
        }
    }

    @Test
    fun arabicCapableFamiliesKeepArabicText() {
        for (family in listOf("Cairo", "Amiri", "Noto Sans Arabic", "Reem Kufi", "Aref Ruqaa", "Lemonada")) {
            val resolved = FontManager.resolveTypeface(context, family, Typeface.NORMAL, isArabic = true)
            assertEquals(FontManager.FallbackReason.NONE, resolved.reason)
            assertEquals(family, resolved.actualFamily)
        }
    }

    @Test
    fun aTemplateSavedWithARemovedFamilyFallsBackAndSaysSo() {
        for (removed in listOf("Lato", "Raleway")) {
            val resolved = FontManager.resolveTypeface(context, removed, Typeface.NORMAL, isArabic = false)
            assertEquals("$removed is gone and must not be silent", FontManager.FallbackReason.REMOVED, resolved.reason)
            assertEquals(FontManager.DEFAULT_FONT, resolved.actualFamily)
            assertEquals(removed, resolved.requestedFamily)
        }
    }

    @Test
    fun boldIsDrawnFromARealFileWhereOneExists() {
        assertTrue(FontManager.hasRealBold("Cairo"))
        assertTrue(FontManager.hasRealBold("Amiri"))
        assertFalse(FontManager.hasRealBold("Montserrat"))
        val bold = FontManager.resolveTypeface(context, "Cairo", Typeface.BOLD, isArabic = false)
        val regular = FontManager.resolveTypeface(context, "Cairo", Typeface.NORMAL, isArabic = false)
        assertNotSame("bold has to be its own file, not the regular one", regular.typeface, bold.typeface)
    }

    @Test
    fun systemFontIsNotBundledButStillResolves() {
        assertFalse(FontManager.isBundled(FontManager.SYSTEM_FONT))
        val resolved = FontManager.resolveTypeface(context, FontManager.SYSTEM_FONT, Typeface.NORMAL, isArabic = true)
        assertEquals(FontManager.FallbackReason.NONE, resolved.reason)
    }

    @Test
    fun thePickerOffersNoDuplicatesAndNoDeadNames() {
        val families = FontManager.fontFamilies
        assertEquals("duplicate entries in the font picker", families.size, families.toSet().size)
        for (dead in listOf("Roboto", "Noto Sans", "Droid Sans")) {
            assertFalse("$dead must not be offered as its own font", families.contains(dead))
        }
        for (family in families) {
            if (family == FontManager.SYSTEM_FONT) continue
            assertTrue("$family is offered but not bundled", FontManager.isBundled(family))
        }
    }

    @Test
    fun boldAndItalicStylesResolveForEveryFamily() {
        for (style in listOf(Typeface.BOLD, Typeface.ITALIC, Typeface.BOLD_ITALIC)) {
            for (family in FontManager.fontFamilies) {
                val resolved = FontManager.resolveTypeface(context, family, style, isArabic = false)
                assertEquals(FontManager.FallbackReason.NONE, resolved.reason)
                assertNotEquals(null, resolved.typeface)
            }
        }
    }
}
