package com.ahmedsamy.imagetype

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahmedsamy.imagetype.data.local.SmartPromptType
import com.ahmedsamy.imagetype.ui.components.SmartPromptDialog
import com.ahmedsamy.imagetype.ui.screens.TabEditorWorkspace
import com.ahmedsamy.imagetype.ui.screens.TabLivePreviewWorkspace
import com.ahmedsamy.imagetype.ui.screens.TabSettingsWorkspace
import com.ahmedsamy.imagetype.ui.screens.WelcomeScreen
import com.ahmedsamy.imagetype.ui.theme.MyApplicationTheme
import com.ahmedsamy.imagetype.util.AppLinks
import com.ahmedsamy.imagetype.util.ShareIntent
import com.ahmedsamy.imagetype.util.AppTheme
import com.ahmedsamy.imagetype.util.LocalAppLanguage
import com.ahmedsamy.imagetype.util.SmartPromptManager
import com.ahmedsamy.imagetype.util.resolveLanguage
import com.ahmedsamy.imagetype.util.stringRes
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    /**
     * Text another app shared into ImageType. It is a flow rather than a one-off
     * read so a share that arrives while the app is already open is handled too:
     * without onNewIntent the second share was silently dropped.
     */
    private val incomingSharedText = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: EditorViewModel = viewModel()

            val sharedText by incomingSharedText.collectAsState()
            LaunchedEffect(sharedText) {
                val text = sharedText ?: return@LaunchedEffect
                viewModel.applySharedText(text)
                incomingSharedText.value = null
            }

            val themeState by viewModel.appTheme.collectAsState()
            val forceDark = when (themeState) {
                AppTheme.Dark -> true
                AppTheme.Light -> false
                AppTheme.System -> isSystemInDarkTheme()
            }

            val appLanguage by viewModel.appLanguage.collectAsState()

            CompositionLocalProvider(
                LocalAppLanguage provides appLanguage
            ) {
                MyApplicationTheme(darkTheme = forceDark) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MainScreen(viewModel)
                    }
                }
            }
        }

        // The share that launched the activity, if there was one, and only on a fresh
        // launch. A recreate (rotation, theme or locale change) keeps the same SEND intent
        // attached to the activity, so applying it again overwrote whatever had been typed
        // since without a word.
        if (savedInstanceState == null) handleSharedText(intent)
    }

    /** A share that arrives while the activity is already running. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedText(intent)
    }

    private fun handleSharedText(intent: Intent?) {
        ShareIntent.textFrom(intent)?.let { incomingSharedText.value = it }
    }
}

@Composable
fun MainScreen(viewModel: EditorViewModel) {
    val currentLang by viewModel.appLanguage.collectAsState()
    val resolvedLang = resolveLanguage(currentLang)
    val isRtl = resolvedLang in setOf("ar", "fa", "he", "ur", "ps", "sd", "yi")

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        val hasSeenWelcome by viewModel.hasSeenWelcome.collectAsState()
        var showGuide by rememberSaveable { mutableStateOf(false) }

        // Any guide display in this Activity suppresses growth prompts until the next launch.
        var guideShownThisLaunch by remember { mutableStateOf(false) }
        var pendingPrompt by remember { mutableStateOf<SmartPromptType?>(null) }
        var promptEvaluated by remember { mutableStateOf(false) }

        val context = LocalContext.current
        val shareAppTitle = stringRes(R.string.share_app_title)

        // Hoisted above tab/guide switching so Editor and Settings scroll positions are never lost.
        val editorScrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
        val settingsScrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

        LaunchedEffect(hasSeenWelcome) {
            if (hasSeenWelcome == false) guideShownThisLaunch = true
        }

        // One evaluation point per Activity, only after onboarding and never on a guide launch.
        LaunchedEffect(hasSeenWelcome, showGuide, guideShownThisLaunch) {
            if (!promptEvaluated &&
                !guideShownThisLaunch &&
                hasSeenWelcome == true &&
                SmartPromptManager.canEvaluatePrompts(
                    hasSeenWelcome = true,
                    guideVisible = showGuide
                )
            ) {
                promptEvaluated = true
                pendingPrompt = viewModel.evaluateSmartPrompt()
            }
        }

        val openGuide = {
            guideShownThisLaunch = true
            showGuide = true
        }

        when (hasSeenWelcome) {
            null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )

            false -> WelcomeScreen(
                onGetStarted = { viewModel.markWelcomeSeen() }
            )

            true -> {
                if (showGuide) {
                    BackHandler { showGuide = false }
                    WelcomeScreen(
                        onGetStarted = { showGuide = false },
                        onClose = { showGuide = false }
                    )
                } else {
                    MainWorkspace(
                        viewModel = viewModel,
                        onOpenGuide = openGuide,
                        editorScrollState = editorScrollState,
                        settingsScrollState = settingsScrollState
                    )
                }
            }
        }

        pendingPrompt?.let { type ->
            SmartPromptDialog(
                type = type,
                onRating = {
                    AppLinks.openStore(context)
                    viewModel.retirePrompt(type)
                    pendingPrompt = null
                },
                onShare = {
                    AppLinks.shareApp(context, shareAppTitle)
                    viewModel.retirePrompt(type)
                    pendingPrompt = null
                },
                onPaypal = {
                    AppLinks.open(context, AppLinks.PAYPAL_URL)
                    viewModel.retirePrompt(type)
                    pendingPrompt = null
                },
                onInstapay = {
                    AppLinks.open(context, AppLinks.INSTAPAY_URL)
                    viewModel.retirePrompt(type)
                    pendingPrompt = null
                },
                onNotNow = {
                    viewModel.recordPromptDismissal(type)
                    pendingPrompt = null
                },
                onDontShowAgain = {
                    viewModel.retirePrompt(type)
                    pendingPrompt = null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspace(
    viewModel: EditorViewModel,
    onOpenGuide: () -> Unit,
    editorScrollState: ScrollState,
    settingsScrollState: ScrollState
) {
    // The selected tab lives in the ViewModel so a share that arrives from another app can
    // bring the editor forward from wherever the user was.
    val selectedTabIndex by viewModel.selectedTab.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val sharedTextReceivedText = stringRes(R.string.shared_text_received)
    LaunchedEffect(Unit) {
        viewModel.sharedTextEvents.collect {
            snackbarHostState.showSnackbar(sharedTextReceivedText, duration = SnackbarDuration.Long)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
            )
        },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "ImageType",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars,
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                val haptics = LocalHapticFeedback.current
                val isHapticsEnabled by viewModel.hapticsEnabled.collectAsState()

                NavigationBarItem(
                    selected = selectedTabIndex == 0,
                    onClick = {
                        viewModel.selectTab(0)
                        if (isHapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    icon = { Icon(Icons.Default.Edit, contentDescription = stringRes(R.string.tab_editor)) },
                    label = {
                        Text(
                            text = stringRes(R.string.tab_editor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_editor")
                )
                NavigationBarItem(
                    selected = selectedTabIndex == 1,
                    onClick = {
                        viewModel.selectTab(1)
                        if (isHapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    icon = { Icon(Icons.Default.Image, contentDescription = stringRes(R.string.tab_preview)) },
                    label = {
                        Text(
                            text = stringRes(R.string.tab_preview),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_preview")
                )
                NavigationBarItem(
                    selected = selectedTabIndex == 2,
                    onClick = {
                        viewModel.selectTab(2)
                        if (isHapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = stringRes(R.string.tab_settings)) },
                    label = {
                        Text(
                            text = stringRes(R.string.tab_settings),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_settings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTabIndex) {
                0 -> TabEditorWorkspace(viewModel, snackbarHostState, editorScrollState)
                1 -> TabLivePreviewWorkspace(viewModel, snackbarHostState)
                2 -> TabSettingsWorkspace(viewModel, snackbarHostState, onOpenGuide, settingsScrollState)
            }
        }
    }
}
