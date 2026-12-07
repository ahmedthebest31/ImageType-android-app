package com.ahmedsamy.imagetype

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Guards the STRICT LOCALIZATION RULE: every supported locale must expose the
 * exact same string keys as the default English resources, with no missing keys.
 */
class LocalizationParityTest {

    private val locales = listOf("ar", "de", "es", "fr", "in", "it", "pt", "ru", "tr")

    @Test
    fun allLocales_haveExactlyTheSameStringKeysAsEnglish() {
        val resDir = resolveResDir()
        val base = stringKeys(File(resDir, "values/strings.xml"))

        for (locale in locales) {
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
    fun brandName_isUntranslatedInEveryLocale() {
        val resDir = resolveResDir()
        val files = listOf(File(resDir, "values/strings.xml")) +
            locales.map { File(resDir, "values-$it/strings.xml") }

        for (file in files) {
            assertEquals("app_name must stay ImageType in ${file.path}", "ImageType", valueOf(file, "app_name"))
        }
    }

    @Test
    fun newPhase3Strings_existInEveryLocale() {
        val resDir = resolveResDir()
        val required = setOf(
            "welcome_title", "welcome_subtitle", "welcome_get_started", "welcome_close",
            "settings_app_guide_button", "section_support", "support_body",
            "support_paypal_button", "support_instapay_button",
            "prompt_rating_title", "prompt_rating_body", "prompt_rating_primary",
            "prompt_share_title", "prompt_share_body", "prompt_share_primary",
            "prompt_support_title", "prompt_support_body", "prompt_support_paypal",
            "prompt_support_instapay", "prompt_not_now", "prompt_dont_show_again"
        )
        val files = listOf(File(resDir, "values/strings.xml")) +
            locales.map { File(resDir, "values-$it/strings.xml") }

        for (file in files) {
            val missing = required - stringKeys(file)
            assertEquals("Missing Phase 3 keys in ${file.path}: ${missing.sorted()}", emptySet<String>(), missing)
        }
    }

    private fun resolveResDir(): File {
        val candidates = listOf(File("src/main/res"), File("app/src/main/res"))
        return candidates.firstOrNull { File(it, "values/strings.xml").isFile }
            ?: error("Could not locate res directory from ${File(".").absolutePath}")
    }

    private fun stringKeys(file: File): Set<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        val keys = mutableSetOf<String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            keys += element.getAttribute("name")
        }
        return keys
    }

    private fun valueOf(file: File, key: String): String {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            if (element.getAttribute("name") == key) return element.textContent.trim()
        }
        return ""
    }
}
