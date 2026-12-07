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
import com.ahmedsamy.imagetype.util.AppTheme
import com.ahmedsamy.imagetype.util.LocalAppLanguage
import com.ahmedsamy.imagetype.util.PlayReviewLauncher
import com.ahmedsamy.imagetype.util.SmartPromptManager
import com.ahmedsamy.imagetype.util.findActivity
import com.ahmedsamy.imagetype.util.resolveLanguage
import com.ahmedsamy.imagetype.util.stringRes

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: EditorViewModel = viewModel()

            LaunchedEffect(Unit) {
                val intent = this@MainActivity.intent
                if (intent != null && intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrBlank()) {
                        viewModel.setInputText(sharedText)
                    }
                }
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
        val activity = context.findActivity()
        val reviewLauncher = remember(context) { PlayReviewLauncher(context) }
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
                    reviewLauncher.launch(activity) { AppLinks.openStore(context) }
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
    var selectedTabIndex by rememberSaveable { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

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
                        selectedTabIndex = 0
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
                        selectedTabIndex = 1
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
                        selectedTabIndex = 2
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
                1 -> TabLivePreviewWorkspace(viewModel)
                2 -> TabSettingsWorkspace(viewModel, snackbarHostState, onOpenGuide, settingsScrollState)
            }
        }
    }
}
