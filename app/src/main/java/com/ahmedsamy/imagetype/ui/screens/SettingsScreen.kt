package com.ahmedsamy.imagetype.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ahmedsamy.imagetype.EditorViewModel
import com.ahmedsamy.imagetype.R
import com.ahmedsamy.imagetype.TemplateLoadOutcome
import com.ahmedsamy.imagetype.ui.components.ImageTypeDropdown
import com.ahmedsamy.imagetype.util.AppLinks
import com.ahmedsamy.imagetype.util.AppVersion
import com.ahmedsamy.imagetype.util.AppTheme
import com.ahmedsamy.imagetype.ui.components.AccessibleToggleRow
import com.ahmedsamy.imagetype.util.stringRes
import kotlinx.coroutines.launch

@Composable
fun TabSettingsWorkspace(
    viewModel: EditorViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenGuide: () -> Unit,
    scrollState: ScrollState
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val appTheme by viewModel.appTheme.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val savedTemplates by viewModel.savedTemplates.collectAsState()

    // rememberSaveable, not remember: a rotation mid-typing used to wipe the name, and a
    // rotation with a prompt open used to close it and lose the decision.
    var templateInputName by rememberSaveable { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf<com.ahmedsamy.imagetype.util.Template?>(null) }
    // The id, not the template: it is the part that survives rotation, and the template is
    // looked up from the list when the prompt is drawn.
    var templatePendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    // A save that would replace a template of the same name waits here: nothing is written
    // until the person says which of the two they meant.
    var templatePendingReplace by rememberSaveable { mutableStateOf<String?>(null) }

    val templateNameErrorText = stringRes(R.string.template_name_error)
    val shareAppTitleText = stringRes(R.string.share_app_title)
    val templateLoadedText = stringRes(R.string.template_loaded)
    val templateLoadedNoBackgroundText = stringRes(R.string.template_loaded_no_background)
    val deleteTemplateText = stringRes(R.string.delete_template_button)
    val templateDeletedText = stringRes(R.string.template_deleted)
    val templateDeleteTitleText = stringRes(R.string.template_delete_title)
    val templateDeleteBodyText = stringRes(R.string.template_delete_body)
    val templateSaveErrorText = stringRes(R.string.template_save_error)
    val templateUnreadableText = stringRes(R.string.template_unreadable)
    val unreadableTemplates by viewModel.unreadableTemplates.collectAsState()
    LaunchedEffect(unreadableTemplates) {
        val count = unreadableTemplates
        if (count > 0) {
            // Said once, and only when there is something to say: the templates that did
            // read are on screen, so this is the missing half of the story.
            snackbarHostState.showSnackbar(
                String.format(templateUnreadableText, count),
                duration = SnackbarDuration.Long
            )
            viewModel.consumeUnreadableTemplatesNotice()
        }
    }
    val templateExistsTitleText = stringRes(R.string.template_exists_title)
    val templateExistsBodyText = stringRes(R.string.template_exists_body)
    val templateReplaceActionText = stringRes(R.string.template_replace_action)
    val templateRenameActionText = stringRes(R.string.template_rename_action)
    val successTemplateText = stringRes(R.string.success_template)
    // Defined here rather than next to the button: the replace prompt above can reach it too,
    // and a save must not be reachable from only one of the two places that can start one.
    val saveTemplate: (String) -> Unit = { name ->
        // Announced only once the write has landed, and the typed name is kept if it did not,
        // so nothing is lost and nothing is claimed early.
        viewModel.saveAsTemplate(name) { saved ->
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (saved) successTemplateText else templateSaveErrorText,
                    duration = SnackbarDuration.Long
                )
            }
            if (saved) templateInputName = ""
        }
    }
    val templateDeleteErrorText = stringRes(R.string.template_delete_error)
    val cancelText = stringRes(R.string.cancel_action)
    val officialWebsiteText = stringRes(R.string.official_website_button)

    // Deleting a template used to happen on the first tap of the bin icon, with no
    // way back, so it now asks first and names the template it will remove.
    templatePendingReplace?.let { pendingName ->
        AlertDialog(
            onDismissRequest = { templatePendingReplace = null },
            modifier = Modifier.semantics { paneTitle = templateExistsTitleText },
            title = { Text(templateExistsTitleText) },
            text = { Text(String.format(templateExistsBodyText, pendingName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        templatePendingReplace = null
                        saveTemplate(pendingName)
                    },
                    modifier = Modifier.testTag("template_replace_confirm")
                ) {
                    Text(templateReplaceActionText)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { templatePendingReplace = null },
                    modifier = Modifier.testTag("template_rename_confirm")
                ) {
                    Text(templateRenameActionText)
                }
            }
        )
    }

    val templatePendingDelete = templatePendingDeleteId?.let { id ->
        savedTemplates.firstOrNull { it.id == id }
    }
    templatePendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { templatePendingDeleteId = null },
            title = { Text(templateDeleteTitleText, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    String.format(templateDeleteBodyText, pending.name),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        templatePendingDeleteId = null
                        viewModel.deleteTemplate(pending) { deleted ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (deleted) templateDeletedText else templateDeleteErrorText,
                                    duration = SnackbarDuration.Long
                                )
                            }
                            if (deleted && selectedTemplate?.id == pending.id) selectedTemplate = null
                        }
                    },
                    modifier = Modifier.testTag("template_delete_confirm")
                ) { Text(deleteTemplateText) }
            },
            dismissButton = {
                TextButton(
                    onClick = { templatePendingDeleteId = null },
                    modifier = Modifier.testTag("template_delete_cancel")
                ) { Text(cancelText) }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsSectionCard(title = stringRes(R.string.section_preferences)) {
            ImageTypeDropdown(
                label = stringRes(R.string.theme_label),
                options = AppTheme.entries.toList(),
                selectedOption = appTheme,
                getLabel = { it.value },
                onOptionSelected = { viewModel.updateTheme(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            val languages = listOf("system", "en", "ar", "de", "es", "fr", "in", "it", "pt", "ru", "tr")
            val languageDisplayNames = mapOf(
                "system" to stringRes(R.string.language_system_default),
                "en" to "English",
                "ar" to "\u0627\u0644\u0639\u0631\u0628\u064a\u0629",
                "de" to "Deutsch",
                "es" to "Espa\u00f1ol",
                "fr" to "Fran\u00e7ais",
                "in" to "Bahasa Indonesia",
                "it" to "Italiano",
                "pt" to "Portugu\u00eas",
                "ru" to "\u0420\u0443\u0441\u0441\u043a\u0438\u0439",
                "tr" to "T\u00fcrk\u00e7e"
            )

            ImageTypeDropdown(
                label = stringRes(R.string.language_label),
                options = languages,
                selectedOption = appLanguage,
                getLabel = { languageDisplayNames[it] ?: "English" },
                onOptionSelected = { viewModel.updateLanguage(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            AccessibleToggleRow(
                label = stringRes(R.string.haptic_toggle),
                hint = stringRes(R.string.haptic_toggle_hint),
                checked = hapticsEnabled,
                onCheckedChange = {
                    viewModel.updateHaptics(it)
                    if (it) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                testTag = "switch_haptic_feedback"
            )
        }

        SettingsSectionCard(title = stringRes(R.string.section_templates)) {
            OutlinedTextField(
                value = templateInputName,
                onValueChange = { templateInputName = it },
                label = { Text(stringRes(R.string.template_name_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("template_name_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    val name = templateInputName.trim()
                    if (name.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar(templateNameErrorText, duration = SnackbarDuration.Long) }
                    } else if (savedTemplates.any { it.name.trim().equals(name, ignoreCase = true) }) {
                        // Replacing a template silently would let someone who cannot see the
                        // screen lose a working one without ever knowing it happened.
                        templatePendingReplace = name
                    } else {
                        saveTemplate(name)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringRes(R.string.save_template_button))
            }

            if (savedTemplates.isNotEmpty()) {
                if (selectedTemplate == null || savedTemplates.none { it.id == selectedTemplate!!.id }) {
                    selectedTemplate = savedTemplates.first()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ImageTypeDropdown(
                        label = stringRes(R.string.load_template_label),
                        options = savedTemplates,
                        selectedOption = selectedTemplate ?: savedTemplates.first(),
                        getLabel = { it.name },
                        onOptionSelected = { template ->
                            selectedTemplate = template
                            val outcome = viewModel.loadTemplate(template)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (outcome == TemplateLoadOutcome.LOADED_WITHOUT_BACKGROUND) {
                                        String.format(templateLoadedNoBackgroundText, template.name)
                                    } else {
                                        String.format(templateLoadedText, template.name)
                                    }
                                )
                            }
                        },
                        hapticFeedback = hapticFeedback,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            templatePendingDeleteId = selectedTemplate?.id
                        },
                        modifier = Modifier.testTag("template_delete_button")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = deleteTemplateText,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                selectedTemplate = null
            }
        }

        SettingsSectionCard(title = stringRes(R.string.section_app_info)) {
            // The version belongs where a person looks for it, so a bug report can carry
            // the exact build without anyone hunting through settings screens.
            Text(
                text = String.format(stringRes(R.string.app_version_label), AppVersion.label(context)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_app_version")
            )

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    AppLinks.open(context, AppLinks.DOWNLOADS_URL)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_official_website_button")
                    .semantics { contentDescription = officialWebsiteText },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Language, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringRes(R.string.official_website_button))
            }

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    AppLinks.shareApp(context, shareAppTitleText)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringRes(R.string.share_app_button))
            }

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    AppLinks.openStore(context)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.StarRate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringRes(R.string.rate_app_button))
            }

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenGuide()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_guide_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringRes(R.string.settings_app_guide_button))
            }
        }

        SettingsSectionCard(title = stringRes(R.string.section_support)) {
            Text(
                text = stringRes(R.string.support_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    AppLinks.open(context, AppLinks.PAYPAL_URL)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_paypal_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Payments, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringRes(R.string.support_paypal_button))
            }

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    AppLinks.open(context, AppLinks.INSTAPAY_URL)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_instapay_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Favorite, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringRes(R.string.support_instapay_button))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            content()
        }
    }
}
