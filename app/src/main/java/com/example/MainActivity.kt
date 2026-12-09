package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiProviderMode
import com.example.ai.configureAppCheck
import com.example.ui.companion.AiModelsScreen
import com.example.ui.companion.CompanionViewModel
import com.example.ui.companion.LanguagePickerDialog
import com.example.ui.companion.SettingsScreen
import com.example.ui.companion.SetupAndTestScreen
import com.example.ui.companion.ThemesScreen
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.TecladoInteligenteTheme
import kotlinx.coroutines.launch

enum class CompanionTab(
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  SETUP(Icons.Filled.Home, Icons.Outlined.Home, "nav_setup"),
  AI_MODELS(Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_models"),
  THEMES(Icons.Filled.Palette, Icons.Outlined.Palette, "nav_themes"),
  SETTINGS(Icons.Filled.Tune, Icons.Outlined.Tune, "nav_settings"),
}

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    val shouldPromptMicOnLaunch = intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true

    setContent {
      TecladoInteligenteTheme {
        CompanionAppRoot(shouldPromptMicOnLaunch = shouldPromptMicOnLaunch)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
  }

  companion object {
    const val EXTRA_REQUEST_MIC = "extra_request_mic"
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionAppRoot(
  shouldPromptMicOnLaunch: Boolean = false,
  viewModel: CompanionViewModel = viewModel(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
  val localLlmState by viewModel.localLlmState.collectAsStateWithLifecycle()
  val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
  val aiTestState by viewModel.aiTestState.collectAsStateWithLifecycle()
  val translationTestState by viewModel.translationTestState.collectAsStateWithLifecycle()
  val toneTestState by viewModel.toneTestState.collectAsStateWithLifecycle()

  val strings = remember(settings.appLanguage) { stringsFor(settings.appLanguage) }
  var currentTab by rememberSaveable { mutableStateOf(CompanionTab.SETUP) }
  var showLanguageDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    viewModel.refreshSystemStatus()
    scope.launch {
      snackbarHostState.showSnackbar(
        if (granted) strings.micGrantedSnackbar else strings.micDeniedSnackbar
      )
    }
  }

  LaunchedEffect(shouldPromptMicOnLaunch) {
    if (shouldPromptMicOnLaunch && !imeStatus.hasMicPermission) {
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  val windowInfo = LocalWindowInfo.current
  LaunchedEffect(windowInfo.isWindowFocused) {
    if (windowInfo.isWindowFocused) {
      viewModel.refreshSystemStatus()
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = currentTab != CompanionTab.SETUP) {
    currentTab = CompanionTab.SETUP
  }

  val openImeSettings = {
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }

  val showImePicker = {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.showInputMethodPicker()
    Unit
  }

  CompositionLocalProvider(LocalAppStrings provides strings) {
    if (showLanguageDialog) {
      LanguagePickerDialog(
        selectedLanguage = settings.appLanguage,
        onSelectLanguage = viewModel::setAppLanguage,
        onDismiss = { showLanguageDialog = false },
      )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 700.dp

      Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          TopAppBar(
            title = {
              Text(
                text = when (currentTab) {
                  CompanionTab.SETUP -> strings.topBarSetup
                  CompanionTab.AI_MODELS -> strings.topBarAiModels
                  CompanionTab.THEMES -> strings.topBarThemes
                  CompanionTab.SETTINGS -> strings.topBarSettings
                },
                style = MaterialTheme.typography.titleLarge,
              )
            },
            actions = {
              FilledTonalButton(
                onClick = { showLanguageDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .padding(end = 12.dp)
                  .testTag("topbar_language_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Language,
                  contentDescription = strings.chooseLanguageDialogTitle,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "${settings.appLanguage.flag} ${settings.appLanguage.code.uppercase()}",
                  fontSize = 12.sp,
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
          )
        },
        bottomBar = {
          if (!useRail) {
            NavigationBar {
              CompanionTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val label = when (tab) {
                  CompanionTab.SETUP -> strings.tabSetup
                  CompanionTab.AI_MODELS -> strings.tabAiModels
                  CompanionTab.THEMES -> strings.tabThemes
                  CompanionTab.SETTINGS -> strings.tabSettings
                }
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useRail) {
            NavigationRail {
              CompanionTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val label = when (tab) {
                  CompanionTab.SETUP -> strings.tabSetup
                  CompanionTab.AI_MODELS -> strings.tabAiModels
                  CompanionTab.THEMES -> strings.tabThemes
                  CompanionTab.SETTINGS -> strings.tabSettings
                }
                NavigationRailItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            when (currentTab) {
              CompanionTab.SETUP -> SetupAndTestScreen(
                imeStatus = imeStatus,
                aiTestState = aiTestState,
                translationTestState = translationTestState,
                toneTestState = toneTestState,
                aiGrammarEnabled = settings.aiGrammarEnabled,
                aiToneRewriteEnabled = settings.aiToneRewriteEnabled,
                translationEnabled = settings.translationEnabled,
                translationTargetLanguage = settings.translationTargetLanguage,
                onOpenImeSettings = openImeSettings,
                onShowInputMethodPicker = showImePicker,
                onRequestMicPermission = {
                  micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onCorrectWithAi = viewModel::correctTestTextWithAi,
                onTranslateWithAi = viewModel::translateTestText,
                onRewriteToneWithAi = viewModel::rewriteTestTextTone,
                onSelectTranslationTarget = viewModel::setTranslationTargetLanguage,
                onClearAiState = viewModel::clearAiTestState,
                onClearTranslationState = viewModel::clearTranslationTestState,
                onClearToneState = viewModel::clearToneTestState,
              )
              CompanionTab.AI_MODELS -> AiModelsScreen(
                settings = settings,
                runtimeState = localLlmState,
                onSelectProviderMode = viewModel::setAiProviderMode,
                onSelectBackend = viewModel::setLocalInferenceBackend,
                onDownloadModel = viewModel::downloadLocalModel,
                onCancelDownload = viewModel::cancelLocalModelDownload,
                onActivateModel = { modelId ->
                  viewModel.selectAndPreloadLocalModel(modelId)
                  viewModel.setAiProviderMode(AiProviderMode.LOCAL_OFFLINE)
                },
                onDeleteModel = viewModel::deleteLocalModel,
                onImportModelUri = { uri ->
                  viewModel.importLocalModelFromUri(uri) { ok, detail ->
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        if (ok) strings.aiImportSuccessSnackbar(detail) else detail
                      )
                    }
                  }
                },
                onSaveHfToken = { token ->
                  viewModel.setHfAccessToken(token)
                  scope.launch {
                    snackbarHostState.showSnackbar(strings.aiHfTokenSavedSnackbar)
                  }
                },
              )
              CompanionTab.THEMES -> ThemesScreen(
                settings = settings,
                onSelectTheme = viewModel::setTheme,
                onSelectHeightMode = viewModel::setHeightMode,
                onSelectOneHandedMode = viewModel::setOneHandedMode,
                onToggleSetting = viewModel::setBooleanSetting,
                onPickBackgroundMedia = { uri, type ->
                  viewModel.setBackgroundMediaFromUri(uri, type) { success ->
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        if (success) strings.backgroundSavedSnackbar else strings.backgroundErrorSnackbar
                      )
                    }
                  }
                },
                onBackgroundDimChange = viewModel::setBackgroundDimAlpha,
                onClearBackgroundMedia = viewModel::clearBackgroundMedia,
              )
              CompanionTab.SETTINGS -> SettingsScreen(
                settings = settings,
                clipboardCount = clipboardEntries.size,
                onToggleSetting = viewModel::setBooleanSetting,
                onSelectAppLanguage = viewModel::setAppLanguage,
                onSelectOneHandedMode = viewModel::setOneHandedMode,
                onSelectSoundStyle = viewModel::setSoundStyle,
                onClearLearnedWords = {
                  viewModel.clearLearnedWords()
                  scope.launch {
                    snackbarHostState.showSnackbar(strings.dictClearedSnackbar)
                  }
                },
                onClearClipboard = {
                  viewModel.clearUnpinnedClipboard()
                  scope.launch {
                    snackbarHostState.showSnackbar(strings.clipboardClearUnpinned)
                  }
                },
              )
            }
          }
        }
      }
    }
  }
}
