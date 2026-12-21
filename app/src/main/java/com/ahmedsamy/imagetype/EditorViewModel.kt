package com.ahmedsamy.imagetype

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedsamy.imagetype.data.local.SmartPromptType
import com.ahmedsamy.imagetype.util.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Why the font that is drawn is not the one that was picked, so the editor can
 * say it out loud instead of leaving the difference invisible.
 */
data class FontNotice(
    val reason: FontManager.FallbackReason,
    val requestedFamily: String,
    val actualFamily: String
)

/** How a saved template came back: with its background, or without one to come back to. */
enum class TemplateLoadOutcome { LOADED, LOADED_WITHOUT_BACKGROUND }

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "EditorViewModel"

    // Services from AppContainer
    private val container = (application as ImageTypeApp).container
    private val preferencesManager = container.preferencesManager
    private val imageGenerator = container.imageGenerator
    private val imageStorageManager = container.imageStorageManager
    private val templateSerializer = container.templateSerializer
    private val templateImageStore = container.templateImageStore
    private val smartPromptManager = container.smartPromptManager

    // --- Tab 1 Editor & Actions UI States ---
    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _fitText = MutableStateFlow(true)
    val fitText: StateFlow<Boolean> = _fitText.asStateFlow()

    private val _fontSize = MutableStateFlow(60f)
    val fontSize: StateFlow<Float> = _fontSize.asStateFlow()

    private val _textPosition = MutableStateFlow(TextPosition.Center)
    val textPosition: StateFlow<TextPosition> = _textPosition.asStateFlow()

    private val _fontFamily = MutableStateFlow("Cairo")
    val fontFamily: StateFlow<String> = _fontFamily.asStateFlow()

    private val _fontStyle = MutableStateFlow(FontStyle.Regular)
    val fontStyle: StateFlow<FontStyle> = _fontStyle.asStateFlow()

    // Resolved once here and kept in step with the text, the family and the style,
    // so what is drawn and what the UI announces never disagree.
    private val _resolvedTypeface = MutableStateFlow(resolveFont().typeface)
    val resolvedTypeface: StateFlow<Typeface> = _resolvedTypeface.asStateFlow()

    /** Set when the family actually drawn is not the one that was asked for. */
    private val _fontNotice = MutableStateFlow<FontNotice?>(null)
    val fontNotice: StateFlow<FontNotice?> = _fontNotice.asStateFlow()

    /** True when the last render attempt produced no image, so the preview can say so. */
    private val _renderFailed = MutableStateFlow(false)
    val renderFailed: StateFlow<Boolean> = _renderFailed.asStateFlow()

    private var announcedFontFallback: Pair<String, String>? = null

    private val _textColor = MutableStateFlow(TextColor.White)
    val textColor: StateFlow<TextColor> = _textColor.asStateFlow()

    private val _textOutline = MutableStateFlow(true)
    val textOutline: StateFlow<Boolean> = _textOutline.asStateFlow()

    private val _textShadow = MutableStateFlow(true)
    val textShadow: StateFlow<Boolean> = _textShadow.asStateFlow()

    private val _dimensions = MutableStateFlow(ImageDimensions.Square)
    val dimensions: StateFlow<ImageDimensions> = _dimensions.asStateFlow()

    private val _bgType = MutableStateFlow(BgType.SolidColor)
    val bgType: StateFlow<BgType> = _bgType.asStateFlow()

    private val _bgColor = MutableStateFlow(TextColor.Black)
    val bgColor: StateFlow<TextColor> = _bgColor.asStateFlow()

    private val _bgImageUri = MutableStateFlow<Uri?>(null)
    val bgImageUri: StateFlow<Uri?> = _bgImageUri.asStateFlow()

    private val _imageQuality = MutableStateFlow(ImageQuality.High)
    val imageQuality: StateFlow<ImageQuality> = _imageQuality.asStateFlow()

    // --- Tab 2 Live Preview Output States ---
    private val _generatedBitmap = MutableStateFlow<Bitmap?>(null)
    val generatedBitmap: StateFlow<Bitmap?> = _generatedBitmap.asStateFlow()

    private val _isRendering = MutableStateFlow(false)
    val isRendering: StateFlow<Boolean> = _isRendering.asStateFlow()

    // Preview viewport (zoom/pan) is held here so switching tabs never discards it.
    private val _previewScale = MutableStateFlow(PREVIEW_MIN_SCALE)
    val previewScale: StateFlow<Float> = _previewScale.asStateFlow()

    private val _previewOffsetX = MutableStateFlow(0f)
    val previewOffsetX: StateFlow<Float> = _previewOffsetX.asStateFlow()

    private val _previewOffsetY = MutableStateFlow(0f)
    val previewOffsetY: StateFlow<Float> = _previewOffsetY.asStateFlow()

    // --- Tab 3 Settings & Metadata States ---
    private val _appTheme = MutableStateFlow(AppTheme.System)
    val appTheme: StateFlow<AppTheme> = _appTheme.asStateFlow()

    private val _appLanguage = MutableStateFlow("system")
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    // Null until DataStore delivers the persisted value, so returning users never see a flash of onboarding.
    private val _hasSeenWelcome = MutableStateFlow<Boolean?>(null)
    val hasSeenWelcome: StateFlow<Boolean?> = _hasSeenWelcome.asStateFlow()

    private val _savedTemplates = MutableStateFlow<List<Template>>(emptyList())
    val savedTemplates: StateFlow<List<Template>> = _savedTemplates.asStateFlow()

    /** How many stored templates could not be read, so the screen can say so once. */
    private val _unreadableTemplates = MutableStateFlow(0)
    val unreadableTemplates: StateFlow<Int> = _unreadableTemplates.asStateFlow()

    /**
     * Set when the stored list could not be read at all. A save is refused while it is set,
     * because writing over a list that was never read is how templates get lost.
     */
    private var templatesUnreadable = false

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    /** One event per text handed over by another app, so the editor can say it arrived. */
    private val _sharedTextEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sharedTextEvents: SharedFlow<Unit> = _sharedTextEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            preferencesManager.themeFlow.collect { _appTheme.value = AppTheme.fromValue(it) }
        }
        viewModelScope.launch {
            preferencesManager.languageFlow.collect { _appLanguage.value = it }
        }
        viewModelScope.launch {
            preferencesManager.hapticsFlow.collect { _hapticsEnabled.value = it }
        }
        viewModelScope.launch {
            preferencesManager.hasSeenWelcomeFlow.collect { _hasSeenWelcome.value = it }
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            // Writes are the other half of the corruption story: a preferences file that
            // cannot be read fails here too, and an uncaught failure on this coroutine
            // ends the process before the first screen is drawn.
            writePreferences { preferencesManager.ensureFirstOpenStamped(now) }
            writePreferences { preferencesManager.recordActiveDay(now) }
        }
        viewModelScope.launch {
            preferencesManager.templatesFlow.collect { json ->
                val result = try {
                    templateSerializer.read(json)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed loading templates JSON block", e)
                    TemplateReadResult(emptyList(), failed = true)
                }
                templatesUnreadable = result.failed
                if (result.failed) {
                    Log.e(TAG, "The stored template list could not be read; saving is blocked")
                }
                // A failed read never clears what is on screen: an empty list shown because
                // the read broke looks exactly like having no templates.
                if (!result.failed) _savedTemplates.value = result.templates
                _unreadableTemplates.value = result.unreadable
            }
        }

        viewModelScope.launch {
            combine(
                _inputText, _fitText, _fontSize, _textPosition, _fontFamily,
                _fontStyle, _textColor, _textOutline, _textShadow, _dimensions, _bgType,
                _bgColor, _bgImageUri
            ) { args -> args }
                .debounce(100)
                .collect {
                    // The Arabic fallback depends on the text as well as the family,
                    // so it has to be re-checked on every edit, not only on a font change.
                    refreshFont()
                    generateImage()
                }
        }
    }

    // --- Change Functions representing State mutation ---
    fun setInputText(text: String) { _inputText.value = text }

    fun selectTab(index: Int) { _selectedTab.value = index }

    /**
     * Text another app shared in. It goes into the editor and brings the editor forward,
     * because a share that arrives while Settings or Preview is open would otherwise
     * change a screen nobody is looking at, and it is announced so the person knows the
     * share was taken.
     */
    fun applySharedText(text: String) {
        _inputText.value = text
        _selectedTab.value = 0
        _sharedTextEvents.tryEmit(Unit)
    }
    fun setFitText(fit: Boolean) { _fitText.value = fit }
    fun setFontSize(size: Float) { _fontSize.value = size }
    fun setTextPosition(position: TextPosition) { _textPosition.value = position }
    fun setFontFamily(family: String) {
        _fontFamily.value = FontManager.normalize(family)
        // A fresh pick always gets its own announcement, even if it is the same
        // fallback the person was told about a minute ago.
        announcedFontFallback = null
        refreshFont()
    }

    fun setFontStyle(style: FontStyle) {
        _fontStyle.value = style
        refreshFont()
    }

    fun consumeFontNotice() {
        _fontNotice.value = null
    }

    private fun resolveFont(): FontManager.Resolved = FontManager.resolveTypeface(
        getApplication(),
        _fontFamily.value,
        _fontStyle.value.androidTypefaceStyle,
        FontManager.containsArabic(_inputText.value)
    )

    private fun refreshFont() {
        val resolved = resolveFont()
        _resolvedTypeface.value = resolved.typeface
        val fallback = if (resolved.reason == FontManager.FallbackReason.NONE) {
            null
        } else {
            resolved.requestedFamily to resolved.actualFamily
        }
        if (fallback != announcedFontFallback) {
            announcedFontFallback = fallback
            _fontNotice.value = fallback?.let {
                FontNotice(resolved.reason, resolved.requestedFamily, resolved.actualFamily)
            }
        }
    }
    fun setTextColor(color: TextColor) { _textColor.value = color }
    fun setTextOutline(outline: Boolean) { _textOutline.value = outline }
    fun setTextShadow(shadow: Boolean) { _textShadow.value = shadow }
    fun setDimensions(dim: ImageDimensions) { _dimensions.value = dim }
    fun setBgType(type: BgType) { _bgType.value = type }
    fun setBgColor(color: TextColor) { _bgColor.value = color }
    fun setBgImageUri(uri: Uri?) { _bgImageUri.value = uri }
    fun setImageQuality(quality: ImageQuality) { _imageQuality.value = quality }

    // --- Tab 2 preview viewport (zoom/pan) ---
    fun onPreviewTransform(zoomChange: Float, panX: Float, panY: Float) {
        _previewScale.value = (_previewScale.value * zoomChange).coerceIn(PREVIEW_MIN_SCALE, PREVIEW_MAX_SCALE)
        _previewOffsetX.value += panX
        _previewOffsetY.value += panY
    }

    fun zoomPreviewBy(factor: Float) {
        _previewScale.value = (_previewScale.value * factor).coerceIn(PREVIEW_MIN_SCALE, PREVIEW_MAX_SCALE)
    }

    fun resetPreviewTransform() {
        _previewScale.value = PREVIEW_MIN_SCALE
        _previewOffsetX.value = 0f
        _previewOffsetY.value = 0f
    }

    // --- Preferences modifications ---
    fun updateTheme(theme: AppTheme) {
        _appTheme.value = theme
        viewModelScope.launch { writePreferences { preferencesManager.saveTheme(theme.value) } }
    }

    fun updateLanguage(lang: String) {
        _appLanguage.value = lang
        viewModelScope.launch { writePreferences { preferencesManager.saveLanguage(lang) } }
    }

    fun updateHaptics(enabled: Boolean) {
        _hapticsEnabled.value = enabled
        viewModelScope.launch { writePreferences { preferencesManager.saveHaptics(enabled) } }
    }

    fun markWelcomeSeen() {
        _hasSeenWelcome.value = true
        viewModelScope.launch { writePreferences { preferencesManager.markWelcomeSeen() } }
    }

    /**
     * A prompt is a nicety: if the preferences behind it cannot be read, the answer is
     * "no prompt this launch" rather than an exception in the composition that opened
     * the app.
     */
    suspend fun evaluateSmartPrompt(): SmartPromptType? = try {
        val stats = preferencesManager.currentUsageStats()
        smartPromptManager.evaluate(
            totalUsage = stats.savedSharedCount,
            streakDays = stats.streakDays
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Could not evaluate a growth prompt", e)
        null
    }

    fun recordPromptDismissal(type: SmartPromptType) {
        viewModelScope.launch { writePreferences { smartPromptManager.recordDismissal(type) } }
    }

    fun retirePrompt(type: SmartPromptType) {
        viewModelScope.launch { writePreferences { smartPromptManager.retire(type) } }
    }

    // --- Templates custom operations ---
    fun saveAsTemplate(name: String, onFinished: (Boolean) -> Unit = {}) {
        if (name.isBlank()) {
            onFinished(false)
            return
        }
        // Every setting is read here, at the moment the button was pressed, so an edit made
        // while the picture is being copied cannot land in a template nobody asked for.
        val id = System.currentTimeMillis().toString()
        val previousList = _savedTemplates.value
        val savedBgType = _bgType.value
        val pickedImage = _bgImageUri.value
        val template = Template(
            id = id,
            name = name,
            text = _inputText.value,
            fitText = _fitText.value,
            fontSize = _fontSize.value,
            textPosition = _textPosition.value.value,
            fontFamily = _fontFamily.value,
            fontStyle = _fontStyle.value.value,
            textColor = _textColor.value.value,
            textOutline = _textOutline.value,
            textShadow = _textShadow.value,
            dimensions = _dimensions.value.value,
            bgType = savedBgType.value,
            bgColor = _bgColor.value.value,
            imageQuality = _imageQuality.value.value
        )
        viewModelScope.launch {
            // The picture is copied in before the template is written. The URI the picker
            // handed back is readable only while this process lives, so a template that kept
            // just the URI came back with nothing to draw after the next launch.
            val storedImage = if (savedBgType == BgType.ExistingImage && pickedImage != null) {
                withContext(Dispatchers.IO) { templateImageStore.save(id, pickedImage) }
            } else {
                null
            }
            val currentList = previousList.toMutableList()
            val replaced = currentList.filter {
                it.name.trim().lowercase(Locale.ROOT) == name.trim().lowercase(Locale.ROOT)
            }
            currentList.removeAll(replaced)
            currentList.add(template.copy(bgImage = storedImage))
            _savedTemplates.value = currentList
            persistTemplates(currentList, previousList, onFinished) {
                // A template replaced by name takes its picture with it, so nothing is left
                // behind that no template points at.
                withContext(Dispatchers.IO) { replaced.forEach { templateImageStore.delete(it.bgImage) } }
            }
        }
    }

    /** Called once the count of unreadable templates has been shown. */
    fun consumeUnreadableTemplatesNotice() { _unreadableTemplates.value = 0 }

    fun deleteTemplate(template: Template, onFinished: (Boolean) -> Unit = {}) {
        val previousList = _savedTemplates.value
        val currentList = previousList.toMutableList()
        currentList.removeAll { it.id == template.id }
        _savedTemplates.value = currentList
        persistTemplates(currentList, previousList, onFinished) {
            // Only once the list without it is stored, so a failed write never leaves a
            // template in the list with its picture already gone.
            withContext(Dispatchers.IO) { templateImageStore.delete(template.bgImage) }
        }
    }

    /**
     * Writes the template list and reports whether it landed. On failure the shown list
     * goes back to what is still stored, so the screen never claims a template was saved
     * or deleted when the stored copy says otherwise.
     */
    private fun persistTemplates(
        updated: List<Template>,
        previous: List<Template>,
        onFinished: (Boolean) -> Unit,
        afterPersisted: suspend () -> Unit = {}
    ) {
        if (templatesUnreadable) {
            // Never write over a list that was not read: that is how one bad entry used to
            // become an empty list on disk.
            Log.e(TAG, "Refusing to save templates: the stored list could not be read")
            onFinished(false)
            return
        }
        viewModelScope.launch {
            val json = templateSerializer.toJson(updated)
            val saved = writePreferences { preferencesManager.saveTemplates(json) }
            if (!saved) {
                Log.e(TAG, "Could not write templates to preferences")
                if (_savedTemplates.value == updated) _savedTemplates.value = previous
            } else {
                afterPersisted()
            }
            if (saved) _unreadableTemplates.value = 0
            onFinished(saved)
        }
    }

    fun loadTemplate(template: Template): TemplateLoadOutcome {
        _inputText.value = template.text
        _fitText.value = template.fitText
        _fontSize.value = template.fontSize
        _textPosition.value = TextPosition.fromValue(template.textPosition)
        _fontFamily.value = FontManager.normalize(template.fontFamily)
        _fontStyle.value = FontStyle.fromValue(template.fontStyle)
        _textColor.value = TextColor.fromValue(template.textColor)
        _textShadow.value = template.textShadow
        // Templates saved before the effects were two settings had one flag that drew both,
        // so the outline follows it for those rather than silently disappearing.
        _textOutline.value = template.textOutline ?: template.textShadow
        _dimensions.value = ImageDimensions.fromValue(template.dimensions)
        _bgColor.value = TextColor.fromValue(template.bgColor)
        _imageQuality.value = ImageQuality.fromValue(template.imageQuality)
        val templateBgType = BgType.fromValue(template.bgType)
        var outcome = TemplateLoadOutcome.LOADED
        if (templateBgType == BgType.ExistingImage) {
            // The template's own picture, copied into the app when it was saved, is the one
            // it was made with and the one that survives a restart, so it wins. A template
            // saved before templates kept their picture has none and is applied on top of a
            // picture already selected; with neither, the caller says the background did not
            // come back rather than announcing a clean load over a solid colour.
            val storedImage = template.bgImage?.let { templateImageStore.uriFor(it) }
            when {
                storedImage != null -> {
                    _bgImageUri.value = storedImage
                    _bgType.value = BgType.ExistingImage
                }
                template.bgImage == null && _bgImageUri.value != null -> {
                    _bgType.value = BgType.ExistingImage
                }
                else -> {
                    _bgImageUri.value = null
                    _bgType.value = BgType.SolidColor
                    outcome = TemplateLoadOutcome.LOADED_WITHOUT_BACKGROUND
                }
            }
        } else {
            _bgType.value = templateBgType
            _bgImageUri.value = null
        }
        announcedFontFallback = null
        refreshFont()
        return outcome
    }

    // --- Image Generation (delegates to ImageGenerator) ---
    private val renderSequence = RenderSequence()
    private var renderJob: Job? = null

    fun generateImage() {
        // A burst of edits starts one render per debounce window; the previous one is
        // cancelled and its result is ignored if it still finishes.
        val token = renderSequence.begin()
        renderJob?.cancel()
        renderJob = viewModelScope.launch(Dispatchers.Default) {
            _isRendering.value = true
            try {
                val bitmap = imageGenerator.generate(
                    inputText = _inputText.value,
                    fitText = _fitText.value,
                    fontSize = _fontSize.value,
                    textPosition = _textPosition.value,
                    textColor = _textColor.value,
                    textOutline = _textOutline.value,
                    textShadow = _textShadow.value,
                    dimensions = _dimensions.value,
                    bgType = _bgType.value,
                    bgColor = _bgColor.value,
                    bgImageUri = _bgImageUri.value,
                    typeface = _resolvedTypeface.value
                )
                if (!renderSequence.isCurrent(token)) return@launch
                _generatedBitmap.value = bitmap
                _renderFailed.value = bitmap == null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exception during image generation", e)
                if (renderSequence.isCurrent(token)) _renderFailed.value = true
            } finally {
                if (renderSequence.isCurrent(token)) _isRendering.value = false
            }
        }
    }

    /**
     * Everything one save or share has to draw, captured in a single read.
     *
     * The preview pipeline is debounced and renders in the background, so at the moment
     * Save or Share is pressed the preview can still be holding the image from before the
     * last edit. A save therefore renders its own image from this snapshot instead of
     * reusing `generatedBitmap`, and reports failure when that render fails instead of
     * handing over an older picture that nobody can see is wrong.
     */
    private data class OutputSnapshot(
        val inputText: String,
        val fitText: Boolean,
        val fontSize: Float,
        val textPosition: TextPosition,
        val textColor: TextColor,
        val textOutline: Boolean,
        val textShadow: Boolean,
        val dimensions: ImageDimensions,
        val bgType: BgType,
        val bgColor: TextColor,
        val bgImageUri: Uri?,
        val typeface: Typeface,
        val imageQuality: ImageQuality
    )

    private fun snapshotForOutput(): OutputSnapshot {
        val text = _inputText.value
        return OutputSnapshot(
            inputText = text,
            fitText = _fitText.value,
            fontSize = _fontSize.value,
            textPosition = _textPosition.value,
            textColor = _textColor.value,
            textOutline = _textOutline.value,
            textShadow = _textShadow.value,
            dimensions = _dimensions.value,
            bgType = _bgType.value,
            bgColor = _bgColor.value,
            bgImageUri = _bgImageUri.value,
            // Resolved here rather than read from the preview's cached typeface, which
            // trails the text by one debounce window, so a save right after switching to
            // Arabic would otherwise draw it in the previous, Latin-only font.
            typeface = FontManager.resolveTypeface(
                getApplication(),
                _fontFamily.value,
                _fontStyle.value.androidTypefaceStyle,
                FontManager.containsArabic(text)
            ).typeface,
            imageQuality = _imageQuality.value
        )
    }

    private suspend fun renderForOutput(snapshot: OutputSnapshot): Bitmap? =
        withContext(Dispatchers.Default) {
            imageGenerator.generate(
                inputText = snapshot.inputText,
                fitText = snapshot.fitText,
                fontSize = snapshot.fontSize,
                textPosition = snapshot.textPosition,
                textColor = snapshot.textColor,
                textOutline = snapshot.textOutline,
                textShadow = snapshot.textShadow,
                dimensions = snapshot.dimensions,
                bgType = snapshot.bgType,
                bgColor = snapshot.bgColor,
                bgImageUri = snapshot.bgImageUri,
                typeface = snapshot.typeface
            )
        }

    // --- Save to Gallery (delegates to ImageStorageManager) ---
    fun saveImageToGallery(onFinished: (ImageStorageManager.SaveOutcome) -> Unit) {
        val snapshot = snapshotForOutput()
        viewModelScope.launch {
            val bitmap = renderForOutput(snapshot)
            if (bitmap == null) {
                onFinished(ImageStorageManager.SaveOutcome.FAILED)
                return@launch
            }
            imageStorageManager.saveToGallery(
                bitmap,
                snapshot.imageQuality.qualityInt,
                snapshot.bgType,
                this,
                onFinished = { outcome ->
                    if (outcome == ImageStorageManager.SaveOutcome.SAVED) recordCompletedUsage()
                    onFinished(outcome)
                }
            )
        }
    }

    // --- Share Image (delegates to ImageStorageManager) ---
    fun shareGeneratedImage(chooserTitle: String, onFinished: (Boolean) -> Unit) {
        val snapshot = snapshotForOutput()
        viewModelScope.launch {
            val bitmap = renderForOutput(snapshot)
            if (bitmap == null) {
                onFinished(false)
                return@launch
            }
            imageStorageManager.shareImage(
                bitmap,
                snapshot.imageQuality.qualityInt,
                snapshot.bgType,
                chooserTitle,
                this,
                onFinished = { success ->
                    if (success) recordCompletedUsage()
                    onFinished(success)
                }
            )
        }
    }

    private fun recordCompletedUsage() {
        viewModelScope.launch {
            writePreferences { preferencesManager.incrementSavedSharedCount() }
            writePreferences { preferencesManager.recordActiveDay(System.currentTimeMillis()) }
        }
    }

    companion object {
        private const val PREVIEW_MIN_SCALE = 1f
        private const val PREVIEW_MAX_SCALE = 6f
    }
}
