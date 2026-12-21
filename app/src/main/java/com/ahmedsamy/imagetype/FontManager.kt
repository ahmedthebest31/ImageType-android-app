package com.ahmedsamy.imagetype

import android.content.Context
import android.graphics.Typeface
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * Every font the app offers is a file bundled in app/src/main/assets/fonts.
 *
 * Earlier versions offered six more families and fetched them from Google Fonts
 * on first use. That fetch asked for a URL ending in .ttf, Google answers with
 * .woff, so those six never loaded and quietly rendered in the system font, and
 * three more "system" families were only ever aliases of the same default.
 *
 * Bundling takes the network out of the font path completely. A name in
 * [fontFamilies] is either a real font inside the APK or it is not offered at
 * all, and anything that still cannot be drawn comes back through
 * [Resolved.reason] so the UI can say so instead of swapping silently.
 */
object FontManager {
    private const val TAG = "FontManager"

    /** The device's own typeface, offered as an explicit choice. */
    const val SYSTEM_FONT = "System font"

    /**
     * The Arabic families come first, then the Latin ones, because that is the order the
     * picker shows and the order this app's audience looks for them in.
     */
    private val bundledFonts: Map<String, String> = linkedMapOf(
        "Cairo" to "fonts/cairo-regular.ttf",
        "Amiri" to "fonts/amiri-regular.ttf",
        "Noto Sans Arabic" to "fonts/notosansarabic-regular.ttf",
        "Reem Kufi" to "fonts/reemkufi-regular.ttf",
        "Aref Ruqaa" to "fonts/arefruqaa-regular.ttf",
        "Lemonada" to "fonts/lemonada-regular.ttf",
        "Open Sans" to "fonts/opensans-regular.ttf",
        "Montserrat" to "fonts/montserrat-regular.ttf",
        "Oswald" to "fonts/oswald-regular.ttf"
    )

    /**
     * The families that ship a real 700. Bold is drawn from these files; for anything else
     * the renderer synthesises it, which is why the list is short and explicit.
     */
    private val boldFonts: Map<String, String> = mapOf(
        "Cairo" to "fonts/cairo-bold.ttf",
        "Amiri" to "fonts/amiri-bold.ttf"
    )

    /** Families that carry Arabic glyphs, so Arabic text can stay in them. */
    private val arabicFamilies: Set<String> = setOf(
        "Cairo", "Amiri", "Noto Sans Arabic", "Reem Kufi", "Aref Ruqaa", "Lemonada"
    )

    /** Names earlier versions offered as separate "system" fonts. Saved templates may still carry them. */
    private val legacySystemNames: Set<String> = setOf("Roboto", "Noto Sans", "Droid Sans")

    /**
     * Families this version stopped shipping. A template saved with one still has to open:
     * it falls back to the default family, and the editor says so rather than leaving the
     * person to wonder why their template looks different.
     */
    private val removedFamilies: Set<String> = setOf("Lato", "Raleway")

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()

    /** The families the editor offers, in menu order. */
    val fontFamilies: List<String> = bundledFonts.keys.toList() + SYSTEM_FONT

    /** True when this name is backed by a file in the APK. */
    fun isBundled(family: String): Boolean = bundledFonts.containsKey(family)

    /** The asset path behind a family, or null when it is not bundled. */
    fun assetPathFor(family: String): String? = bundledFonts[family]

    /** True when this family can draw Arabic without falling back. */
    fun isArabicCapable(family: String): Boolean = family in arabicFamilies

    /** True when this family ships a real 700 rather than having bold synthesised. */
    fun hasRealBold(family: String): Boolean = boldFonts.containsKey(family)

    /** The default family a template falls back to when the one it names is gone. */
    const val DEFAULT_FONT = "Cairo"

    /** Maps names from saved templates onto the choices this version actually offers. */
    fun normalize(family: String): String = when {
        bundledFonts.containsKey(family) -> family
        family == SYSTEM_FONT || family in legacySystemNames -> SYSTEM_FONT
        else -> family
    }

    enum class FallbackReason {
        /** The requested family is what gets drawn. */
        NONE,

        /** The text is Arabic and the requested family has no Arabic glyphs. */
        ARABIC_UNSUPPORTED,

        /** The family is no longer shipped, so the default family is drawn instead. */
        REMOVED,

        /** The requested family is not in the APK or its file could not be read. */
        LOAD_FAILED
    }

    /** What was asked for, what is actually drawn, and why they differ. */
    data class Resolved(
        val typeface: Typeface,
        val requestedFamily: String,
        val actualFamily: String,
        val reason: FallbackReason = FallbackReason.NONE
    )

    fun containsArabic(text: String): Boolean {
        for (char in text) {
            val block = Character.UnicodeBlock.of(char)
            if (block == Character.UnicodeBlock.ARABIC ||
                block == Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_A ||
                block == Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_B ||
                block == Character.UnicodeBlock.ARABIC_SUPPLEMENT
            ) {
                return true
            }
        }
        return false
    }

    fun resolveTypeface(
        context: Context,
        family: String,
        style: Int,
        isArabic: Boolean
    ): Resolved {
        val requested = normalize(family)

        if (requested == SYSTEM_FONT) {
            return Resolved(systemTypeface(style), requested, SYSTEM_FONT)
        }

        if (requested in removedFamilies) {
            // Guarded like every other load: this runs from the view model's constructor, so
            // an unreadable default font would take the app down at launch instead of
            // falling back to the system font and saying so.
            val fallback = try {
                loadBundled(context, DEFAULT_FONT, style)
            } catch (e: Exception) {
                Log.e(TAG, "The default font could not be loaded while replacing \"$requested\"", e)
                systemTypeface(style)
            }
            return Resolved(fallback, requested, DEFAULT_FONT, FallbackReason.REMOVED)
        }

        val selected = if (isArabic && !isArabicCapable(requested)) "Amiri" else requested
        val assetPath = bundledFonts[selected]
        if (assetPath == null) {
            Log.e(TAG, "No bundled font named \"$selected\"; using the system font")
            return Resolved(
                systemTypeface(style),
                requested,
                SYSTEM_FONT,
                FallbackReason.LOAD_FAILED
            )
        }

        return try {
            val typeface = loadBundled(context, selected, style)
            val reason = if (selected != requested) {
                FallbackReason.ARABIC_UNSUPPORTED
            } else {
                FallbackReason.NONE
            }
            Resolved(typeface, requested, selected, reason)
        } catch (e: Exception) {
            Log.e(TAG, "Bundled font \"$selected\" ($assetPath) could not be loaded", e)
            Resolved(
                systemTypeface(style),
                requested,
                SYSTEM_FONT,
                FallbackReason.LOAD_FAILED
            )
        }
    }

    /**
     * A bundled family at the requested style. A real bold file is used when the family has
     * one, so bold is a drawn weight rather than a thickened regular; italic is still
     * synthesised, because no family ships an italic cut.
     */
    private fun loadBundled(context: Context, family: String, style: Int): Typeface =
        typefaceCache.getOrPut("$family|$style") {
            val regular = Typeface.createFromAsset(context.assets, bundledFonts.getValue(family))
            val boldPath = boldFonts[family]
            when {
                boldPath != null && style and Typeface.BOLD != 0 -> {
                    val bold = Typeface.createFromAsset(context.assets, boldPath)
                    if (style and Typeface.ITALIC != 0) Typeface.create(bold, Typeface.ITALIC) else bold
                }
                style != Typeface.NORMAL -> Typeface.create(regular, style)
                else -> regular
            }
        }

    private fun systemTypeface(style: Int): Typeface = Typeface.create("sans-serif", style)
}
