package com.ahmedsamy.imagetype.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ahmedsamy.imagetype.R
import com.ahmedsamy.imagetype.util.LocalAppLanguage
import com.ahmedsamy.imagetype.util.resolveLanguage
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("DEPRECATION")
fun <T> ImageTypeDropdown(
    label: String,
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    getLabel: (T) -> String = { it.toString() },
    // A non-null group name is shown as a heading above the first option of that group, so a
    // long list can be read as sections instead of one run of names.
    groupOf: (T) -> String? = { null },
    modifier: Modifier = Modifier,
    hapticFeedback: HapticFeedback? = null,
    hapticsEnabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val localConfig = LocalConfiguration.current
    val currentLang = LocalAppLanguage.current
    val resolvedLang = resolveLanguage(currentLang)

    val localizedContext = remember(context, localConfig, resolvedLang) {
        val locale = Locale.forLanguageTag(resolvedLang)
        val config = Configuration(localConfig).apply {
            setLocale(locale)
        }
        context.createConfigurationContext(config)
    }

    val localizedGetLabel: (T) -> String = { item ->
        val stringRepresentation = getLabel(item)
        val resId = getDropdownItemStringResId(stringRepresentation)
        if (resId != 0) {
            localizedContext.getString(resId)
        } else {
            stringRepresentation
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            expanded = !expanded
            if (hapticsEnabled) hapticFeedback?.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        OutlinedTextField(
            readOnly = true,
            value = localizedGetLabel(selectedOption),
            onValueChange = {},
            label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription = localizedContext.getString(
                        R.string.dropdown_selection_a11y,
                        label,
                        localizedGetLabel(selectedOption)
                    )
                }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            var shownGroup: String? = null
            options.forEach { option ->
                val group = groupOf(option)
                if (group != null && group != shownGroup) {
                    shownGroup = group
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = group,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.semantics { heading() }
                            )
                        },
                        onClick = {},
                        enabled = false
                    )
                }
                DropdownMenuItem(
                    text = { Text(localizedGetLabel(option), style = MaterialTheme.typography.bodyLarge) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                        if (hapticsEnabled) hapticFeedback?.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    modifier = Modifier
                )
            }
        }
    }
}

fun getDropdownItemStringResId(option: String): Int {
    return when (option) {
        "White" -> R.string.color_white
        "Black" -> R.string.color_black
        "Red" -> R.string.color_red
        "Blue" -> R.string.color_blue
        "Green" -> R.string.color_green
        "Islamic Green" -> R.string.color_islamic_green
        "Emerald Green" -> R.string.color_emerald_green
        "Royal Navy" -> R.string.color_royal_navy
        "Deep Burgundy" -> R.string.color_deep_burgundy
        "Warm Gold" -> R.string.color_warm_gold
        "Soft Ivory" -> R.string.color_soft_ivory
        "Charcoal Slate" -> R.string.color_charcoal_slate
        "Coral" -> R.string.color_coral
        "Sky Blue" -> R.string.color_sky_blue
        "Yellow" -> R.string.color_yellow
        "Orange" -> R.string.color_orange
        "Pink" -> R.string.color_pink
        "Purple" -> R.string.color_purple
        "Gray" -> R.string.color_gray
        "Cyan" -> R.string.color_cyan
        "Magenta" -> R.string.color_magenta
        "Light Blue" -> R.string.color_light_blue
        "Light Green" -> R.string.color_light_green
        "Top Left" -> R.string.pos_top_left
        "Top Center" -> R.string.pos_top_center
        "Top Right" -> R.string.pos_top_right
        "Middle Left" -> R.string.pos_middle_left
        "Center" -> R.string.pos_center
        "Middle Right" -> R.string.pos_middle_right
        "Bottom Left" -> R.string.pos_bottom_left
        "Bottom Center" -> R.string.pos_bottom_center
        "Bottom Right" -> R.string.pos_bottom_right
        "Solid Color" -> R.string.bg_solid
        "Transparent" -> R.string.bg_transparent
        "Existing Image" -> R.string.bg_existing
        "Standard (1920x1080)" -> R.string.dim_standard
        "Standard HD (1280x720)" -> R.string.dim_hd
        "Square (1080x1080)" -> R.string.dim_square
        "Portrait/Reels (1080x1920)" -> R.string.dim_portrait
        "4:3 (1024x768)" -> R.string.dim_4_3
        "3:4 (768x1024)" -> R.string.dim_3_4
        "Ultrawide (2560x1080)" -> R.string.dim_ultrawide
        "Twitter Header (1500x500)" -> R.string.dim_twitter
        "Facebook Post (1200x630)" -> R.string.dim_facebook_post
        "Facebook Story (1080x1920)" -> R.string.dim_facebook_story
        "Instagram Post (1080x1080)" -> R.string.dim_instagram_post
        "Instagram Story/Reels (1080x1920)" -> R.string.dim_instagram_story
        "YouTube Thumbnail (1280x720)" -> R.string.dim_youtube_thumb
        "YouTube Shorts (1080x1920)" -> R.string.dim_youtube_shorts
        "X Post (1600x900)" -> R.string.dim_x_post
        "LinkedIn Post (1200x627)" -> R.string.dim_linkedin_post
        "100% (High)" -> R.string.qual_high
        "80% (Medium)" -> R.string.qual_medium
        "60% (Low)" -> R.string.qual_low
        "Regular" -> R.string.style_regular
        "Bold" -> R.string.style_bold
        "Italic" -> R.string.style_italic
        "Bold-Italic" -> R.string.style_bold_italic
        "Dark Mode" -> R.string.theme_dark
        "Light Mode" -> R.string.theme_light
        "System Default" -> R.string.theme_system
        "System font" -> R.string.font_family_system
        "System" -> R.string.language_system_default
        else -> 0
    }
}
