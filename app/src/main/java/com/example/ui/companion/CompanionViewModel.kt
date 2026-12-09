package com.example.ui.companion

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCorrectionResult
import com.example.ai.AiGrammarAssistant
import com.example.ai.AiGrammarTarget
import com.example.ai.AiProviderMode
import com.example.ai.AiToneResult
import com.example.ai.AiToneStyle
import com.example.ai.AiTranslationResult
import com.example.ai.LocalInferenceBackend
import com.example.ai.LocalLlmCatalog
import com.example.ai.LocalLlmManager
import com.example.ai.LocalLlmRuntimeState
import com.example.ai.LocalLlmSpec
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.data.ClipboardHistoryRepository
import com.example.data.KeyboardBackgroundType
import com.example.data.KeyboardHeightMode
import com.example.data.KeyboardMediaStorage
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardSoundStyle
import com.example.data.KeyboardThemeId
import com.example.data.OneHandedMode
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SystemImeStatus(
  val isEnabledInSettings: Boolean = false,
  val isSelectedDefault: Boolean = false,
  val hasMicPermission: Boolean = false,
)

sealed interface AiTestUiState {
  data object Idle : AiTestUiState
  data object Loading : AiTestUiState
  data class Success(
    val correctedText: String,
    val explanation: String,
    val hasChanges: Boolean,
  ) : AiTestUiState
  data class Error(val message: String) : AiTestUiState
}

sealed interface AiTranslationTestState {
  data object Idle : AiTranslationTestState
  data object Loading : AiTranslationTestState
  data class Success(
    val translatedText: String,
    val targetLanguage: AppLanguage,
    val detectedSourceLanguage: String,
  ) : AiTranslationTestState
  data class Error(val message: String) : AiTranslationTestState
}

sealed interface AiToneTestState {
  data object Idle : AiToneTestState
  data class Loading(val style: AiToneStyle) : AiToneTestState
  data class Success(
    val rewrittenText: String,
    val style: AiToneStyle,
  ) : AiToneTestState
  data class Error(val message: String) : AiToneTestState
}

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = KeyboardPreferencesRepository.getInstance(application)
  private val clipboardRepository = ClipboardHistoryRepository.getInstance(application)
  private val localLlmManager = LocalLlmManager.getInstance(application)
  private val aiGrammarAssistant = AiGrammarAssistant(application)

  val settings: StateFlow<KeyboardSettings> = repository.settings
  val clipboardEntries: StateFlow<List<ClipboardEntry>> = clipboardRepository.entries
  val localLlmState: StateFlow<LocalLlmRuntimeState> = localLlmManager.state

  private val _imeStatus = MutableStateFlow(SystemImeStatus())
  val imeStatus: StateFlow<SystemImeStatus> = _imeStatus.asStateFlow()

  private val _aiTestState = MutableStateFlow<AiTestUiState>(AiTestUiState.Idle)
  val aiTestState: StateFlow<AiTestUiState> = _aiTestState.asStateFlow()

  private val _translationTestState = MutableStateFlow<AiTranslationTestState>(AiTranslationTestState.Idle)
  val translationTestState: StateFlow<AiTranslationTestState> = _translationTestState.asStateFlow()

  private val _toneTestState = MutableStateFlow<AiToneTestState>(AiToneTestState.Idle)
  val toneTestState: StateFlow<AiToneTestState> = _toneTestState.asStateFlow()

  init {
    refreshSystemStatus()
    localLlmManager.refreshDiskState()
  }

  fun refreshSystemStatus() {
    val ctx = getApplication<Application>()
    val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    val enabledList = imm?.enabledInputMethodList.orEmpty()
    val isEnabled = enabledList.any { it.packageName == ctx.packageName }

    val defaultIme = try {
      Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    } catch (_: Exception) {
      null
    }
    val isSelected = defaultIme?.contains(ctx.packageName) == true

    val hasMic = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED

    _imeStatus.value = SystemImeStatus(
      isEnabledInSettings = isEnabled,
      isSelectedDefault = isSelected,
      hasMicPermission = hasMic,
    )
  }

  fun correctTestTextWithAi(text: String) {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) {
      _aiTestState.value = AiTestUiState.Error(stringsFor(settings.value.appLanguage).imeTypeFirstError)
      return
    }
    val target = if (trimmed.contains(' ')) AiGrammarTarget.FULL_TEXT else AiGrammarTarget.CURRENT_WORD
    viewModelScope.launch {
      _translationTestState.value = AiTranslationTestState.Idle
      _aiTestState.value = AiTestUiState.Loading
      try {
        when (val result = aiGrammarAssistant.correctPortuguese(trimmed, target)) {
          is AiCorrectionResult.Success -> {
            _aiTestState.value = AiTestUiState.Success(
              correctedText = result.correctedText,
              explanation = result.explanation,
              hasChanges = result.hasChanges,
            )
          }
          is AiCorrectionResult.Error -> {
            _aiTestState.value = AiTestUiState.Error(result.message)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _aiTestState.value = AiTestUiState.Error(e.localizedMessage ?: "Erro ao corrigir com IA.")
      }
    }
  }

  fun translateTestText(text: String, targetLanguage: AppLanguage) {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) {
      _translationTestState.value = AiTranslationTestState.Error(stringsFor(settings.value.appLanguage).imeTypeFirstError)
      return
    }
    repository.setTranslationTargetLanguage(targetLanguage)
    viewModelScope.launch {
      _aiTestState.value = AiTestUiState.Idle
      _toneTestState.value = AiToneTestState.Idle
      _translationTestState.value = AiTranslationTestState.Loading
      try {
        when (val result = aiGrammarAssistant.translateText(trimmed, targetLanguage)) {
          is AiTranslationResult.Success -> {
            _translationTestState.value = AiTranslationTestState.Success(
              translatedText = result.translatedText,
              targetLanguage = targetLanguage,
              detectedSourceLanguage = result.detectedSourceLanguage,
            )
          }
          is AiTranslationResult.Error -> {
            _translationTestState.value = AiTranslationTestState.Error(result.message)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _translationTestState.value = AiTranslationTestState.Error(e.localizedMessage ?: "Erro ao traduzir com IA.")
      }
    }
  }

  fun rewriteTestTextTone(text: String, style: AiToneStyle) {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) {
      _toneTestState.value = AiToneTestState.Error(stringsFor(settings.value.appLanguage).imeTypeFirstError)
      return
    }
    viewModelScope.launch {
      _aiTestState.value = AiTestUiState.Idle
      _translationTestState.value = AiTranslationTestState.Idle
      _toneTestState.value = AiToneTestState.Loading(style)
      try {
        when (val result = aiGrammarAssistant.rewriteTone(trimmed, style)) {
          is AiToneResult.Success -> {
            _toneTestState.value = AiToneTestState.Success(
              rewrittenText = result.rewrittenText,
              style = style,
            )
          }
          is AiToneResult.Error -> {
            _toneTestState.value = AiToneTestState.Error(result.message)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _toneTestState.value = AiToneTestState.Error(e.localizedMessage ?: "Erro ao reescrever o tom.")
      }
    }
  }

  fun setAiProviderMode(mode: AiProviderMode) {
    repository.setAiProviderMode(mode)
    if (mode == AiProviderMode.LOCAL_OFFLINE) {
      val candidateId = localLlmManager.resolveModelPath(settings.value.activeLocalModelId)?.let {
        settings.value.activeLocalModelId
      } ?: localLlmManager.anyDownloadedModelId()
      if (candidateId != null) {
        selectAndPreloadLocalModel(candidateId)
      }
    }
  }

  fun selectAndPreloadLocalModel(modelId: String) {
    repository.setActiveLocalModelId(modelId)
    val path = localLlmManager.resolveModelPath(modelId) ?: return
    viewModelScope.launch {
      localLlmManager.preloadModel(path, settings.value.localInferenceBackend)
    }
  }

  fun setLocalInferenceBackend(backend: LocalInferenceBackend) {
    repository.setLocalInferenceBackend(backend)
    if (settings.value.aiProviderMode == AiProviderMode.LOCAL_OFFLINE) {
      val path = localLlmManager.resolveModelPath(settings.value.activeLocalModelId)
      if (path != null) {
        viewModelScope.launch {
          localLlmManager.preloadModel(path, backend)
        }
      }
    }
  }

  fun setHfAccessToken(token: String) {
    repository.setHfAccessToken(token)
  }

  fun downloadLocalModel(spec: LocalLlmSpec) {
    localLlmManager.startDownload(spec, settings.value.hfAccessToken)
  }

  fun cancelLocalModelDownload(modelId: String) {
    localLlmManager.cancelDownload(modelId)
  }

  fun deleteLocalModel(modelId: String) {
    viewModelScope.launch {
      localLlmManager.deleteModel(modelId)
      if (settings.value.activeLocalModelId == modelId) {
        val fallback = localLlmManager.anyDownloadedModelId()
        if (fallback != null) {
          repository.setActiveLocalModelId(fallback)
        } else if (settings.value.aiProviderMode == AiProviderMode.LOCAL_OFFLINE) {
          repository.setAiProviderMode(AiProviderMode.GEMINI_CLOUD)
        }
      }
    }
  }

  fun importLocalModelFromUri(uri: Uri, onResult: (Boolean, String) -> Unit) {
    viewModelScope.launch {
      val result = localLlmManager.importModelFromUri(uri)
      result.onSuccess { imported ->
        repository.setActiveLocalModelId(LocalLlmCatalog.CUSTOM_IMPORTED_ID)
        repository.setAiProviderMode(AiProviderMode.LOCAL_OFFLINE)
        localLlmManager.preloadModel(imported.filePath, settings.value.localInferenceBackend)
        onResult(true, imported.displayName)
      }.onFailure { err ->
        onResult(false, err.localizedMessage ?: "Falha ao importar arquivo.")
      }
    }
  }

  fun clearAiTestState() {
    _aiTestState.value = AiTestUiState.Idle
  }

  fun clearTranslationTestState() {
    _translationTestState.value = AiTranslationTestState.Idle
  }

  fun clearToneTestState() {
    _toneTestState.value = AiToneTestState.Idle
  }

  fun setBooleanSetting(key: String, value: Boolean) {
    repository.updateBoolean(key, value)
  }

  fun setTheme(themeId: KeyboardThemeId) {
    repository.setTheme(themeId)
  }

  fun setHeightMode(heightMode: KeyboardHeightMode) {
    repository.setHeightMode(heightMode)
  }

  fun setOneHandedMode(mode: OneHandedMode) {
    repository.setOneHandedMode(mode)
  }

  fun setSoundStyle(style: KeyboardSoundStyle) {
    repository.setSoundStyle(style)
  }

  fun setBackgroundMediaFromUri(
    uri: Uri,
    type: KeyboardBackgroundType,
    onResult: (Boolean) -> Unit,
  ) {
    viewModelScope.launch {
      val savedPath = KeyboardMediaStorage.savePickedBackground(getApplication(), uri, type)
      if (savedPath != null) {
        repository.setBackgroundMedia(type, savedPath)
        onResult(true)
      } else {
        onResult(false)
      }
    }
  }

  fun setBackgroundDimAlpha(alpha: Float) {
    repository.setBackgroundDimAlpha(alpha)
  }

  fun clearBackgroundMedia() {
    repository.clearBackgroundMedia()
  }

  fun setAppLanguage(language: AppLanguage) {
    repository.setAppLanguage(language)
  }

  fun setTranslationTargetLanguage(language: AppLanguage) {
    repository.setTranslationTargetLanguage(language)
  }

  fun clearLearnedWords() {
    repository.clearLearnedWords()
  }

  fun clearUnpinnedClipboard() {
    clipboardRepository.clearUnpinned()
  }
}
