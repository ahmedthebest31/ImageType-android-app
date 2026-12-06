package com.ahmedsamy.imagetype.util

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

val LocalAppLanguage = staticCompositionLocalOf { "system" }

fun resolveLanguage(lang: String): String {
    val resolved = if (lang == "system") {
        Locale.getDefault().toLanguageTag().substringBefore('-')
    } else {
        lang
    }
    return when (resolved) {
        "id" -> "in"
        else -> resolved
    }
}

@Composable
fun stringRes(id: Int, vararg formatArgs: Any): String {
    val context = LocalContext.current
    val localConfig = LocalConfiguration.current
    val lang = resolveLanguage(LocalAppLanguage.current)
    val locale = Locale.forLanguageTag(lang)
    val localizedContext = remember(context, localConfig, lang) {
        val config = Configuration(localConfig).apply {
            setLocale(locale)
        }
        context.createConfigurationContext(config)
    }
    return if (formatArgs.isEmpty()) {
        localizedContext.resources.getString(id)
    } else {
        val template = localizedContext.resources.getString(id)
        String.format(locale, template, *formatArgs)
    }
}
