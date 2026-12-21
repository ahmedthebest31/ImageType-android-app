package com.ahmedsamy.imagetype.ui.screens

import android.Manifest
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ahmedsamy.imagetype.EditorViewModel
import com.ahmedsamy.imagetype.FontManager
import com.ahmedsamy.imagetype.R
import com.ahmedsamy.imagetype.ui.components.AccessibleToggleRow
import com.ahmedsamy.imagetype.ui.components.ImageTypeDropdown
import com.ahmedsamy.imagetype.util.BgType
import com.ahmedsamy.imagetype.util.ClipboardText
import com.ahmedsamy.imagetype.util.GallerySavePermission
import com.ahmedsamy.imagetype.util.ImageStorageManager
import com.ahmedsamy.imagetype.util.FontStyle
import com.ahmedsamy.imagetype.util.ImageDimensions
import com.ahmedsamy.imagetype.util.ImageQuality
import com.ahmedsamy.imagetype.util.TextColor
import com.ahmedsamy.imagetype.util.TextPosition
import com.ahmedsamy.imagetype.util.stringRes
import kotlinx.coroutines.launch

@Composable
fun TabEditorWorkspace(
    viewModel: EditorViewModel,
    snackbarHostState: SnackbarHostState,
    scrollState: ScrollState
) {
    val hapticFeedback = LocalHapticFeedback.current
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val scope = rememberCoroutineScope()

    val inputText by viewModel.inputText.collectAsState()
    val fitText by viewModel.fitText.collectAsState()
    val fontSize by viewModel.fontSize.collectAsState()
    val textPosition by viewModel.textPosition.collectAsState()
    val fontFamily by viewModel.fontFamily.collectAsState()
    val fontStyle by viewModel.fontStyle.collectAsState()
    val textColor by viewModel.textColor.collectAsState()
    val textOutline by viewModel.textOutline.collectAsState()
    val textShadow by viewModel.textShadow.collectAsState()
    val dimensions by viewModel.dimensions.collectAsState()
    val bgType by viewModel.bgType.collectAsState()
    val bgColor by viewModel.bgColor.collectAsState()
    val bgImageUri by viewModel.bgImageUri.collectAsState()
    val imageQuality by viewModel.imageQuality.collectAsState()
    val fontNotice by viewModel.fontNotice.collectAsState()

    val context = LocalContext.current

    val pasteSuccessText = stringRes(R.string.paste_success)
    val pasteErrorText = stringRes(R.string.paste_error)
    val saveErrorText = stringRes(R.string.save_error)
    val shareErrorText = stringRes(R.string.share_error)
    val fontSizeSliderText = stringRes(R.string.font_size_slider)
    val fontSizeLabelText = stringRes(R.string.font_size_label)
    val inputPlaceholderText = stringRes(R.string.input_placeholder)
    val shareChooserTitleText = stringRes(R.string.share_chooser_title)
    val fontArabicFallbackText = stringRes(R.string.font_notice_arabic_fallback)
    val fontLoadFailedText = stringRes(R.string.font_notice_load_failed)
    val fontRemovedText = stringRes(R.string.font_notice_removed)

    // A font that is not the one that was picked is announced once, when it changes.
    LaunchedEffect(fontNotice) {
        val notice = fontNotice ?: return@LaunchedEffect
        val message = when (notice.reason) {
            FontManager.FallbackReason.ARABIC_UNSUPPORTED ->
                fontArabicFallbackText.format(notice.requestedFamily, notice.actualFamily)

            FontManager.FallbackReason.LOAD_FAILED ->
                fontLoadFailedText.format(notice.requestedFamily)

            FontManager.FallbackReason.REMOVED ->
                fontRemovedText.format(notice.requestedFamily, notice.actualFamily)

            FontManager.FallbackReason.NONE -> return@LaunchedEffect
        }
        snackbarHostState.showSnackbar(message)
        viewModel.consumeFontNotice()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.setBgImageUri(uri)
                if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    )

    // Saving to the gallery needs a storage permission on Android 9 and older only.
    // It is asked for here, at the moment of saving, and never at startup.
    val saveSuccessText = stringRes(R.string.success_save)
    val storageTitleText = stringRes(R.string.storage_permission_title)
    val storageReasonText = stringRes(R.string.storage_permission_reason)
    val storageContinueText = stringRes(R.string.storage_permission_continue)
    val storageDeniedText = stringRes(R.string.storage_permission_denied)
    val notNowText = stringRes(R.string.prompt_not_now)
    val shareActionText = stringRes(R.string.share_image_button)

    var showStorageRationale by remember { mutableStateOf(false) }
    var showSaveDenied by remember { mutableStateOf(false) }

    val shareNow: () -> Unit = {
        viewModel.shareGeneratedImage(shareChooserTitleText) { success ->
            if (!success) {
                scope.launch { snackbarHostState.showSnackbar(shareErrorText, duration = SnackbarDuration.Long) }
            }
        }
    }

    // Refusing the permission is not a dead end: say what happened and offer the
    // route that still works. A dialog rather than a snackbar, because a snackbar
    // with an action stays until it is acted on and is easy to miss with a screen
    // reader, while a dialog takes focus, reads out and can be dismissed.
    val announceSaveDenied: () -> Unit = { showSaveDenied = true }

    val saveNow: () -> Unit = {
        viewModel.saveImageToGallery { outcome ->
            when (outcome) {
                ImageStorageManager.SaveOutcome.SAVED ->
                    scope.launch { snackbarHostState.showSnackbar(saveSuccessText) }

                ImageStorageManager.SaveOutcome.PERMISSION_DENIED -> announceSaveDenied()

                ImageStorageManager.SaveOutcome.FAILED ->
                    scope.launch { snackbarHostState.showSnackbar(saveErrorText, duration = SnackbarDuration.Long) }
            }
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> if (granted) saveNow() else announceSaveDenied() }
    )

    if (showStorageRationale) {
        AlertDialog(
            onDismissRequest = { showStorageRationale = false },
            title = { Text(storageTitleText, style = MaterialTheme.typography.titleLarge) },
            text = { Text(storageReasonText, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStorageRationale = false
                        storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    },
                    modifier = Modifier.testTag("storage_permission_continue")
                ) { Text(storageContinueText) }
            },
            dismissButton = {
                TextButton(onClick = { showStorageRationale = false }) { Text(notNowText) }
            }
        )
    }

    if (showSaveDenied) {
        AlertDialog(
            onDismissRequest = { showSaveDenied = false },
            title = { Text(storageDeniedText, style = MaterialTheme.typography.titleLarge) },
            text = { Text(storageReasonText, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSaveDenied = false
                        shareNow()
                    },
                    modifier = Modifier.testTag("storage_denied_share")
                ) { Text(shareActionText) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveDenied = false },
                    modifier = Modifier.testTag("storage_denied_dismiss")
                ) { Text(notNowText) }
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
        SectionCard(title = stringRes(R.string.section_text_content)) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { viewModel.setInputText(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_text_field")
                    .semantics { contentDescription = inputPlaceholderText },
                minLines = 3,
                maxLines = 6,
                label = { Text(stringRes(R.string.input_placeholder)) },
                placeholder = { Text(stringRes(R.string.input_placeholder)) },
                shape = RoundedCornerShape(12.dp)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FilledTonalButton(
                    onClick = {
                        if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val pasteText = ClipboardText.from(
                            hasClip = clipboard.hasPrimaryClip(),
                            isPlainText = clipboard.primaryClipDescription
                                ?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true,
                            text = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                        )
                        if (pasteText != null) {
                            viewModel.setInputText(inputText + pasteText)
                            scope.launch { snackbarHostState.showSnackbar(pasteSuccessText) }
                        } else {
                            // An empty clipboard, or a picture on it, used to leave the button
                            // looking dead. Every outcome now says something.
                            scope.launch { snackbarHostState.showSnackbar(pasteErrorText, duration = SnackbarDuration.Long) }
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringRes(R.string.paste_button))
                }
            }
        }

        SectionCard(title = stringRes(R.string.section_typography_style)) {
            AccessibleToggleRow(
                label = stringRes(R.string.fit_text_checkbox),
                hint = stringRes(R.string.fit_text_hint),
                checked = fitText,
                onCheckedChange = {
                    viewModel.setFitText(it)
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                testTag = "checkbox_fit_text"
            )

            AnimatedVisibility(
                visible = !fitText,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringRes(R.string.font_size_label, fontSize.toInt()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = fontSize,
                            onValueChange = { size -> viewModel.setFontSize(size) },
                            valueRange = 10f..200f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_font_size")
                                .semantics {
                                    contentDescription = fontSizeSliderText
                                    stateDescription = fontSizeLabelText.format(fontSize.toInt())
                                }
                        )
                    }
                }
            }

            // Outside the fit-text block on purpose: where the text sits is an anchor, not a
            // size, so hiding it whenever Fit text was on made the nine positions the guide
            // advertises unreachable in the default state.
            ImageTypeDropdown(
                label = stringRes(R.string.text_position_label),
                options = TextPosition.entries.toList(),
                selectedOption = textPosition,
                getLabel = { it.value },
                onOptionSelected = { viewModel.setTextPosition(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            val fontOptionLabels = FontManager.fontFamilies
            val arabicGroup = stringRes(R.string.font_group_arabic)
            val latinGroup = stringRes(R.string.font_group_latin)
            ImageTypeDropdown(
                label = stringRes(R.string.font_family_label),
                options = fontOptionLabels,
                selectedOption = fontFamily,
                groupOf = { if (FontManager.isArabicCapable(it)) arabicGroup else latinGroup },
                onOptionSelected = { viewModel.setFontFamily(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            ImageTypeDropdown(
                label = stringRes(R.string.font_style_label),
                options = FontStyle.entries.toList(),
                selectedOption = fontStyle,
                getLabel = { it.value },
                onOptionSelected = { viewModel.setFontStyle(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            ImageTypeDropdown(
                label = stringRes(R.string.text_color_label),
                options = TextColor.entries.toList(),
                selectedOption = textColor,
                getLabel = { it.value },
                onOptionSelected = { viewModel.setTextColor(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            // Two settings, stacked, each announced with what it draws: neither effect can
            // be seen by the person turning it on.
            AccessibleToggleRow(
                label = stringRes(R.string.enable_outline_label),
                hint = stringRes(R.string.enable_outline_hint),
                checked = textOutline,
                onCheckedChange = {
                    viewModel.setTextOutline(it)
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                testTag = "checkbox_text_outline"
            )

            AccessibleToggleRow(
                label = stringRes(R.string.enable_shadow_label),
                hint = stringRes(R.string.enable_shadow_hint),
                checked = textShadow,
                onCheckedChange = {
                    viewModel.setTextShadow(it)
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                testTag = "checkbox_text_shadow"
            )
        }

        SectionCard(title = stringRes(R.string.section_canvas_background)) {
            ImageTypeDropdown(
                label = stringRes(R.string.dimensions_label),
                options = ImageDimensions.entries.toList(),
                selectedOption = dimensions,
                getLabel = { it.value },
                onOptionSelected = { viewModel.setDimensions(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            ImageTypeDropdown(
                label = stringRes(R.string.bg_type_label),
                options = BgType.entries.toList(),
                selectedOption = bgType,
                getLabel = { it.value },
                onOptionSelected = { viewModel.setBgType(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )

            AnimatedVisibility(
                visible = bgType == BgType.SolidColor,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                ImageTypeDropdown(
                    label = stringRes(R.string.bg_color_label),
                    options = TextColor.entries.toList(),
                    selectedOption = bgColor,
                    getLabel = { it.value },
                    onOptionSelected = { viewModel.setBgColor(it) },
                    hapticFeedback = hapticFeedback,
                    hapticsEnabled = hapticsEnabled
                )
            }

            AnimatedVisibility(
                visible = bgType == BgType.ExistingImage,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringRes(R.string.existing_image_button))
                    }

                    if (bgImageUri != null) {
                        Text(
                            text = stringRes(R.string.bg_selected, bgImageUri?.lastPathSegment ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            ImageTypeDropdown(
                label = stringRes(R.string.image_quality_label),
                options = ImageQuality.entries.toList(),
                selectedOption = imageQuality,
                getLabel = { it.value },
                onOptionSelected = { viewModel.setImageQuality(it) },
                hapticFeedback = hapticFeedback,
                hapticsEnabled = hapticsEnabled
            )
        }

        val errorText = stringRes(R.string.error_empty_text)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (inputText.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar(errorText, duration = SnackbarDuration.Long) }
                    } else if (
                        GallerySavePermission.needsRequest(
                            Build.VERSION.SDK_INT,
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                            ) == PackageManager.PERMISSION_GRANTED
                        )
                    ) {
                        showStorageRationale = true
                    } else {
                        saveNow()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("action_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringRes(R.string.save_gallery_button), style = MaterialTheme.typography.titleMedium)
            }

            FilledTonalButton(
                onClick = {
                    if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (inputText.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar(errorText, duration = SnackbarDuration.Long) }
                    } else {
                        shareNow()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("action_share_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringRes(R.string.share_image_button), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = androidx.compose.material3.CardDefaults.outlinedCardColors(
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
