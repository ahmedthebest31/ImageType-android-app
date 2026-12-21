package com.ahmedsamy.imagetype

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Guards the STRICT LOCALIZATION RULE: every supported locale must expose exactly the same
 * string, plural and array keys as the default English resources, with the same placeholders
 * and with the text actually translated.
 *
 * Missing translations have been this app's most reported problem, so this fails the build
 * rather than leaving a gap to be noticed on a phone in a language nobody on the project
 * reads. The locales are discovered from the resource directory, so a new values-xx folder
 * is covered the moment it exists.
 */
class LocalizationParityTest {

    @Test
    fun everyLocaleHasExactlyTheSameKeysAsEnglish() {
        val resDir = resolveResDir()
        val base = stringKeys(File(resDir, "values/strings.xml"))
        assertTrue("English resources have no strings", base.isNotEmpty())

        for (locale in locales(resDir)) {
            val file = File(resDir, "values-$locale/strings.xml")
            assertTrue("Missing locale file: ${file.path}", file.isFile)
            val localeKeys = stringKeys(file)
            assertEquals(
                "Missing keys in $locale: ${(base - localeKeys).sorted()}",
                emptySet<String>(),
                base - localeKeys
            )
            assertEquals(
                "Extra keys in $locale: ${(localeKeys - base).sorted()}",
                emptySet<String>(),
                localeKeys - base
            )
        }
    }

    @Test
    fun pluralsAndArraysMatchEnglishInEveryLocale() {
        val resDir = resolveResDir()
        val base = resourceKeys(File(resDir, "values/strings.xml"))

        for (locale in locales(resDir)) {
            val file = File(resDir, "values-$locale/strings.xml")
            val localeKeys = resourceKeys(file)
            assertEquals(
                "Missing plurals/arrays in $locale: ${(base - localeKeys).sorted()}",
                emptySet<String>(),
                base - localeKeys
            )
            assertEquals(
                "Extra plurals/arrays in $locale: ${(localeKeys - base).sorted()}",
                emptySet<String>(),
                localeKeys - base
            )
        }
    }

    @Test
    fun placeholdersSurviveTranslation() {
        val resDir = resolveResDir()
        val base = values(File(resDir, "values/strings.xml"))

        for (locale in locales(resDir)) {
            val translated = values(File(resDir, "values-$locale/strings.xml"))
            for ((key, english) in base) {
                val localized = translated[key] ?: continue
                assertEquals(
                    "Placeholders changed in $locale for $key: \"$localized\"",
                    placeholders(english),
                    placeholders(localized)
                )
            }
        }
    }

    /**
     * A value identical to the English one is almost always a translation that was never
     * done. The allowlist holds the ones that are the same word in that language, or are
     * brand names, or carry no words at all.
     */
    @Test
    fun noLocaleIsLeftInEnglish() {
        val resDir = resolveResDir()
        val base = values(File(resDir, "values/strings.xml"))

        for (locale in locales(resDir)) {
            val translated = values(File(resDir, "values-$locale/strings.xml"))
            val leftInEnglish = base
                .filter { (key, english) -> key !in SAME_IN_ANY_LANGUAGE && translated[key]?.trim() == english.trim() }
                .keys
                .sorted()
            assertEquals(
                "Untranslated in $locale: $leftInEnglish",
                emptyList<String>(),
                leftInEnglish
            )
        }
    }

    @Test
    fun brandName_isUntranslatedInEveryLocale() {
        val resDir = resolveResDir()
        val files = listOf(File(resDir, "values/strings.xml")) +
            locales(resDir).map { File(resDir, "values-$it/strings.xml") }

        for (file in files) {
            assertEquals("app_name must stay ImageType in ${file.path}", "ImageType", valueOf(file, "app_name"))
        }
    }

    private fun resolveResDir(): File {
        val candidates = listOf(File("src/main/res"), File("app/src/main/res"))
        return candidates.firstOrNull { File(it, "values/strings.xml").isFile }
            ?: error("Could not locate res directory from ${File(".").absolutePath}")
    }

    /** Locale folders that carry a strings.xml, discovered rather than listed. */
    private fun locales(resDir: File): List<String> =
        resDir.listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("values-") && File(it, "strings.xml").isFile }
            ?.map { it.name.removePrefix("values-") }
            ?.sorted()
            ?: emptyList()

    private fun parse(file: File) =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)

    private fun stringKeys(file: File): Set<String> {
        val nodes = parse(file).getElementsByTagName("string")
        val keys = mutableSetOf<String>()
        for (index in 0 until nodes.length) {
            keys += (nodes.item(index) as Element).getAttribute("name")
        }
        return keys
    }

    private fun resourceKeys(file: File): Set<String> {
        val document = parse(file)
        val keys = mutableSetOf<String>()
        for (tag in listOf("plurals", "string-array")) {
            val nodes = document.getElementsByTagName(tag)
            for (index in 0 until nodes.length) {
                keys += "${tag}:${(nodes.item(index) as Element).getAttribute("name")}"
            }
        }
        return keys
    }

    private fun values(file: File): Map<String, String> {
        val nodes = parse(file).getElementsByTagName("string")
        val out = mutableMapOf<String, String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            out[element.getAttribute("name")] = element.textContent.trim()
        }
        return out
    }

    private fun valueOf(file: File, key: String): String = values(file)[key] ?: ""

    private fun placeholders(value: String): List<String> =
        PLACEHOLDER.findAll(value).map { it.value }.sorted().toList()

    private companion object {
        val PLACEHOLDER = Regex("""%(?:\d+\$)?[a-zA-Z]""")

        /**
         * Keys that may legitimately read the same as English: the brand, the two support
         * brands, a bare number format, sizes whose only words are digits and ratios, colour
         * names that are the same word in that language, and UI words that several of these
         * languages spell exactly as English does.
         */
        val SAME_IN_ANY_LANGUAGE = setOf(
            "app_name", "prompt_support_paypal", "prompt_support_instapay", "welcome_step_number",
            "dim_3_4", "dim_4_3", "dim_youtube_shorts",
            "color_cyan", "color_magenta", "color_orange", "color_coral",
            "bg_transparent",
            "dim_standard", "dim_hd", "dim_portrait", "dim_ultrawide",
            "tab_editor", "text_position_label", "zoom_level", "app_version_label",
            "dimensions_label", "font_style_label", "font_family_label", "style_regular"
        )
    }
}
