package com.ahmedsamy.imagetype

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Every check that only asked whether a font file exists passed over a file that was
 * not a font at all: cairo-regular.ttf was a GitHub "page not found" web page saved
 * under a .ttf name, and because Cairo is the default family the app had never drawn
 * its default font.
 *
 * These tests read the same asset bytes the app loads and require a real font behind
 * every offered name, carrying that name, with the tables a renderer needs.
 */
@RunWith(RobolectricTestRunner::class)
class FontAssetIntegrityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun bytesFor(family: String): ByteArray {
        val path = FontManager.assetPathFor(family)
        assertNotNull("$family is offered but maps to no asset", path)
        return context.assets.open(path!!).use { it.readBytes() }
    }

    private fun bundledFamilies(): List<String> =
        FontManager.fontFamilies.filter { it != FontManager.SYSTEM_FONT }

    @Test
    fun everyBundledFontIsARealFontFile() {
        assertTrue("no bundled families to check", bundledFamilies().isNotEmpty())
        for (family in bundledFamilies()) {
            val bytes = bytesFor(family)
            val font = FontFile.parse(bytes)
            assertNotNull(
                "$family is not a TrueType or OpenType file: it starts with " +
                    "'${String(bytes.take(16).toByteArray())}'",
                font
            )
        }
    }

    @Test
    fun everyBundledFontCarriesTheFamilyNameItIsOfferedUnder() {
        for (family in bundledFamilies()) {
            val font = FontFile.parse(bytesFor(family))
            assertNotNull("$family is not a font", font)
            assertTrue(
                "$family is offered, but the file calls itself '${font!!.familyName}'",
                font.familyName.contains(family, ignoreCase = true)
            )
        }
    }

    @Test
    fun everyBundledFontHasTheTablesARendererNeeds() {
        val required = listOf("cmap", "glyf", "head", "hhea", "hmtx", "maxp", "name")
        for (family in bundledFamilies()) {
            val font = FontFile.parse(bytesFor(family))
            assertNotNull("$family is not a font", font)
            for (table in required) {
                assertTrue(
                    "$family is missing the '$table' table, so it cannot be drawn",
                    font!!.tables.contains(table)
                )
            }
        }
    }

    @Test
    fun everyBundledFontCanDrawLatinText() {
        for (family in bundledFamilies()) {
            val font = FontFile.parse(bytesFor(family))!!
            assertTrue("$family has no glyph for 'A'", font.hasGlyph('A'.code))
        }
    }

    @Test
    fun theArabicFamiliesCanActuallyDrawArabic() {
        for (family in bundledFamilies().filter { FontManager.isArabicCapable(it) }) {
            val font = FontFile.parse(bytesFor(family))!!
            // Alef, lam, meem and the Arabic comma: enough to prove the Arabic block is there.
            for (codePoint in listOf(0x0627, 0x0644, 0x0645, 0x060C)) {
                assertTrue(
                    "$family is offered as Arabic-capable but has no glyph for U+%04X".format(codePoint),
                    font.hasGlyph(codePoint)
                )
            }
        }
    }

    @Test
    fun aWebPageSavedAsAFontIsRejected() {
        // The exact shape of the file this test replaced: leading newlines, then HTML.
        val page = "\n\n\n\n\n\n\n\n<!DOCTYPE html>\n<html lang=\"en\"><head><title>Page not found</title></head></html>"
            .toByteArray()
        assertNull("a web page must never pass as a font", FontFile.parse(page))
    }
}

/**
 * A small TrueType/OpenType reader: enough to prove a file really is a font, which
 * family it carries, and whether it has a glyph for a code point. Test-only on
 * purpose, so the check cannot be skipped by the app itself.
 */
internal object FontFile {

    private const val SFNT_TRUETYPE = 0x00010000
    private const val SFNT_CFF = 0x4F54544F // 'OTTO'
    private const val SFNT_TRUE = 0x74727565 // 'true'

    class Parsed(val tables: Set<String>, val familyName: String, internal val cmap: Cmap) {
        fun hasGlyph(codePoint: Int): Boolean = cmap.glyphFor(codePoint) != 0
    }

    fun parse(bytes: ByteArray): Parsed? {
        if (bytes.size < 12) return null
        val signature = readU32(bytes, 0)
        if (signature != SFNT_TRUETYPE && signature != SFNT_CFF && signature != SFNT_TRUE) return null

        val tableCount = readU16(bytes, 4)
        if (tableCount == 0 || 12 + tableCount * 16 > bytes.size) return null

        val tables = HashMap<String, Pair<Int, Int>>()
        for (index in 0 until tableCount) {
            val record = 12 + index * 16
            val tag = String(bytes, record, 4, Charsets.US_ASCII)
            val offset = readU32(bytes, record + 8)
            val length = readU32(bytes, record + 12)
            if (offset < 0 || length < 0 || offset + length > bytes.size) return null
            tables[tag] = offset to length
        }

        val nameTable = tables["name"] ?: return null
        val family = familyName(bytes, nameTable.first, nameTable.second) ?: return null
        val cmapTable = tables["cmap"] ?: return null

        return Parsed(tables.keys, family, Cmap(bytes, cmapTable.first, cmapTable.second))
    }

    private fun familyName(bytes: ByteArray, offset: Int, length: Int): String? {
        if (offset + 6 > bytes.size) return null
        val count = readU16(bytes, offset + 2)
        val stringOffset = readU16(bytes, offset + 4)
        var family: String? = null
        for (index in 0 until count) {
            val record = offset + 6 + index * 12
            if (record + 12 > offset + length) break
            val platformId = readU16(bytes, record)
            val nameId = readU16(bytes, record + 6)
            val textLength = readU16(bytes, record + 8)
            val textOffset = readU16(bytes, record + 10)
            // 1 is the family name, 16 the typographic family name.
            if (nameId != 1 && nameId != 16) continue
            val start = offset + stringOffset + textOffset
            if (start + textLength > bytes.size) continue
            val text = if (platformId == 3) {
                String(bytes, start, textLength, Charsets.UTF_16BE)
            } else {
                String(bytes, start, textLength, Charsets.ISO_8859_1)
            }
            if (text.isNotBlank()) {
                if (nameId == 16) return text.trim()
                family = text.trim()
            }
        }
        return family
    }

    internal class Cmap(private val bytes: ByteArray, offset: Int, length: Int) {

        private val subtables: List<Int> = buildList {
            if (offset + 4 > bytes.size) return@buildList
            val count = readU16(bytes, offset + 2)
            for (index in 0 until count) {
                val record = offset + 4 + index * 8
                if (record + 8 > offset + length) break
                val subtable = offset + readU32(bytes, record + 4)
                if (subtable + 2 <= bytes.size) {
                    val format = readU16(bytes, subtable)
                    if (format == 4 || format == 12) add(subtable)
                }
            }
        }

        fun glyphFor(codePoint: Int): Int {
            for (subtable in subtables) {
                val glyph = when (readU16(bytes, subtable)) {
                    4 -> glyphFromFormat4(subtable, codePoint)
                    12 -> glyphFromFormat12(subtable, codePoint)
                    else -> 0
                }
                if (glyph != 0) return glyph
            }
            return 0
        }

        private fun glyphFromFormat4(subtable: Int, codePoint: Int): Int {
            if (codePoint > 0xFFFF) return 0
            val segCountX2 = readU16(bytes, subtable + 6)
            val segCount = segCountX2 / 2
            val endCodes = subtable + 14
            val startCodes = endCodes + segCountX2 + 2
            val idDeltas = startCodes + segCountX2
            val idRangeOffsets = idDeltas + segCountX2
            for (segment in 0 until segCount) {
                val end = readU16(bytes, endCodes + segment * 2)
                if (codePoint > end) continue
                val start = readU16(bytes, startCodes + segment * 2)
                if (codePoint < start) return 0
                val delta = readU16(bytes, idDeltas + segment * 2)
                val rangeOffset = readU16(bytes, idRangeOffsets + segment * 2)
                if (rangeOffset == 0) return (codePoint + delta) and 0xFFFF
                val glyphAddress = idRangeOffsets + segment * 2 + rangeOffset + (codePoint - start) * 2
                if (glyphAddress + 2 > bytes.size) return 0
                val glyph = readU16(bytes, glyphAddress)
                return if (glyph == 0) 0 else (glyph + delta) and 0xFFFF
            }
            return 0
        }

        private fun glyphFromFormat12(subtable: Int, codePoint: Int): Int {
            val groupCount = readU32(bytes, subtable + 12)
            for (group in 0 until groupCount) {
                val record = subtable + 16 + group * 12
                if (record + 12 > bytes.size) return 0
                val start = readU32(bytes, record)
                val end = readU32(bytes, record + 4)
                if (codePoint in start..end) {
                    return readU32(bytes, record + 8) + (codePoint - start)
                }
            }
            return 0
        }
    }

}

private fun readU16(bytes: ByteArray, offset: Int): Int {
    if (offset + 2 > bytes.size) return 0
    return ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
}

private fun readU32(bytes: ByteArray, offset: Int): Int {
    if (offset + 4 > bytes.size) return 0
    return ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)
}
