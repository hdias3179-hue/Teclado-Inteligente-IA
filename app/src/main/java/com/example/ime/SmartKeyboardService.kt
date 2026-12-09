package com.example.ime

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.ai.AiCorrectionResult
import com.example.ai.AiGrammarAssistant
import com.example.ai.AiGrammarTarget
import com.example.ai.AiToneResult
import com.example.ai.AiToneStyle
import com.example.ai.AiTranslationResult
import com.example.ai.configureAppCheck
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.data.ClipboardHistoryRepository
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardSoundStyle
import com.example.data.OneHandedMode
import com.example.ime.nlp.AutoPunctuationEngine
import com.example.ime.nlp.PortugueseGrammarEngine
import com.example.ime.nlp.PortugueseSpellChecker
import com.example.ime.nlp.SuggestionItem
import com.example.ime.ui.KeyboardCallbacks
import com.example.ime.ui.SmartKeyboardView
import com.example.ui.i18n.stringsFor
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Real Android InputMethodService providing Brazilian Portuguese QWERTY typing,
 * auto-spellcheck, contextual grammar correction, auto-punctuation, voice dictation,
 * word suggestions, emojis, symbols, and live customizable themes across any app.
 */
class SmartKeyboardService :
  InputMethodService(),
  LifecycleOwner,
  SavedStateRegistryOwner,
  ViewModelStoreOwner {

  private val lifecycleRegistry = LifecycleRegistry(this)
  private val savedStateRegistryController = SavedStateRegistryController.create(this)
  private val store = ViewModelStore()

  override val lifecycle: Lifecycle get() = lifecycleRegistry
  override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
  override val viewModelStore: ViewModelStore get() = store

  private lateinit var repository: KeyboardPreferencesRepository
  private lateinit var clipboardRepository: ClipboardHistoryRepository
  private var clipboardManager: ClipboardManager? = null
  private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
    syncCurrentClipboard()
  }
  private val spellChecker = PortugueseSpellChecker()
  private val grammarEngine = PortugueseGrammarEngine()
  private val punctuationEngine = AutoPunctuationEngine(grammarEngine)
  private val aiGrammarAssistant = AiGrammarAssistant(this)
  private lateinit var voiceController: VoiceInputController

  private val uiState = MutableStateFlow(KeyboardUiState())
  private var dismissedGrammarOriginal: String? = null
  private var undoAutoCorrectState: AutoCorrectUndo? = null
  private var lastEditorInfo: EditorInfo? = null
  private var aiCorrectionJob: Job? = null
  private var aiTranslationJob: Job? = null
  private var aiToneJob: Job? = null

  private data class AutoCorrectUndo(
    val originalWord: String,
    val correctedWithTrailing: String,
  )

  private data class ExtractedSegment(
    val wasSelection: Boolean,
    val segmentToReplace: String,
    val textToAnalyze: String,
  )

  private val callbacks = object : KeyboardCallbacks {
    override fun onCharacterTap(char: String) = handleCharacterTap(char)
    override fun onBackspace() = handleBackspace()
    override fun onBackspaceWordSwipe() = handleBackspaceWordSwipe()
    override fun onSpaceTap() = handleSpaceTap()
    override fun onSpaceLongPress() = switchKeyboard()
    override fun onCursorStep(deltaSteps: Int) = handleCursorStep(deltaSteps)
    override fun onCursorDragChanged(dragging: Boolean) {
      uiState.value = uiState.value.copy(isCursorDragging = dragging)
    }
    override fun onEnterTap() = handleEnterTap()
    override fun onShiftTap() = handleShiftTap()
    override fun onShiftDoubleTap() {
      keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
      uiState.value = uiState.value.copy(shiftState = ShiftState.CAPS_LOCK)
    }
    override fun onModeChange(mode: KeyboardMode) {
      keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
      if (mode == KeyboardMode.CLIPBOARD) {
        syncCurrentClipboard()
      }
      uiState.value = uiState.value.copy(mode = mode)
    }
    override fun onEmojiTap(emoji: String) = handleEmojiTap(emoji)
    override fun onSuggestionTap(item: SuggestionItem) = handleSuggestionTap(item)
    override fun onApplyGrammar() = handleApplyGrammar()
    override fun onDismissGrammar() {
      dismissedGrammarOriginal = uiState.value.grammarIssue?.originalPhrase
      uiState.value = uiState.value.copy(grammarIssue = null)
    }
    override fun onAiFixTap() = handleAiFixTap()
    override fun onApplyAiCorrection() = handleApplyAiCorrection()
    override fun onDismissAiCorrection() {
      aiCorrectionJob?.cancel()
      uiState.value = uiState.value.copy(aiGrammarState = AiGrammarUiState.Idle)
    }
    override fun onToneTap() = handleToneTap()
    override fun onSelectToneStyle(style: AiToneStyle) = handleSelectToneStyle(style)
    override fun onApplyToneRewrite() = handleApplyToneRewrite()
    override fun onDismissToneRewrite() {
      aiToneJob?.cancel()
      uiState.value = uiState.value.copy(aiToneState = AiToneUiState.Idle)
    }
    override fun onTranslateTap() = handleTranslateTap()
    override fun onSelectTranslationTarget(language: AppLanguage) = handleSelectTranslationTarget(language)
    override fun onApplyTranslation() = handleApplyTranslation()
    override fun onDismissTranslation() {
      aiTranslationJob?.cancel()
      uiState.value = uiState.value.copy(translationState = AiTranslationUiState.Idle)
    }
    override fun onClipboardTap() {
      keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
      val nextMode = if (uiState.value.mode == KeyboardMode.CLIPBOARD) {
        KeyboardMode.LETTERS
      } else {
        syncCurrentClipboard()
        KeyboardMode.CLIPBOARD
      }
      uiState.value = uiState.value.copy(mode = nextMode)
    }
    override fun onClipboardItemTap(entry: ClipboardEntry) = handlePasteClipboardEntry(entry)
    override fun onClipboardPinToggle(id: String) {
      hapticPulse()
      clipboardRepository.togglePin(id)
    }
    override fun onClipboardDelete(id: String) {
      hapticPulse()
      clipboardRepository.deleteEntry(id)
    }
    override fun onClipboardClearUnpinned() {
      hapticPulse()
      clipboardRepository.clearUnpinned()
    }
    override fun onOneHandedToggleTap() {
      hapticPulse()
      val next = when (repository.settings.value.oneHandedMode) {
        OneHandedMode.OFF -> OneHandedMode.RIGHT
        OneHandedMode.RIGHT -> OneHandedMode.LEFT
        OneHandedMode.LEFT -> OneHandedMode.OFF
      }
      repository.setOneHandedMode(next)
    }
    override fun onOneHandedFlipTap() {
      hapticPulse()
      val next = if (repository.settings.value.oneHandedMode == OneHandedMode.LEFT) {
        OneHandedMode.RIGHT
      } else {
        OneHandedMode.LEFT
      }
      repository.setOneHandedMode(next)
    }
    override fun onOneHandedCloseTap() {
      hapticPulse()
      repository.setOneHandedMode(OneHandedMode.OFF)
    }
    override fun onUndoAutoCorrect() = performUndoAutoCorrect()
    override fun onMicTap() {
      keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
      val s = repository.settings.value
      voiceController.startListening(
        autoPunctuate = false,
        applyGrammar = s.autoGrammarCheck,
        languageTag = s.appLanguage.speechLocale,
      )
    }
    override fun onStopVoiceTap() = voiceController.stopListening()
    override fun onCancelVoiceTap() = voiceController.cancelListening()
    override fun onGrantMicPermissionTap() = launchMicPermissionPrompt()
    override fun onDismissVoiceError() = voiceController.clearErrorOrPrompt()
    override fun onOpenSettingsTap() = openCompanionApp()
    override fun onSwitchKeyboardTap() = switchKeyboard()
  }

  override fun onCreate() {
    super.onCreate()
    savedStateRegistryController.performRestore(null)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    configureAppCheck(this, null)

    repository = KeyboardPreferencesRepository.getInstance(this)
    clipboardRepository = ClipboardHistoryRepository.getInstance(this)
    clipboardManager = (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.also { cm ->
      try {
        cm.addPrimaryClipChangedListener(clipboardListener)
      } catch (_: Exception) {
      }
    }

    voiceController = VoiceInputController(
      context = this,
      punctuationEngine = punctuationEngine,
      onTranscriptReady = { transcript -> commitVoiceTranscript(transcript) },
    )

    lifecycleScope.launch {
      voiceController.voiceState.collect { vState ->
        uiState.value = uiState.value.copy(voiceState = vState)
      }
    }
    lifecycleScope.launch {
      clipboardRepository.entries.collect { clips ->
        uiState.value = uiState.value.copy(clipboardEntries = clips)
      }
    }
  }

  override fun onCreateInputView(): View {
    attachViewTreeOwners(window?.window?.decorView)
    if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
      lifecycleRegistry.currentState = Lifecycle.State.STARTED
    }

    return ComposeView(this).apply {
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
      )
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      attachViewTreeOwners(this)
      setContent {
        val state by uiState.collectAsState()
        val settings by repository.settings.collectAsState()
        SmartKeyboardView(
          uiState = state,
          settings = settings,
          callbacks = callbacks,
          applyNavBarPadding = true,
        )
      }
    }
  }

  override fun onEvaluateInputViewShown(): Boolean {
    // Always show the on-screen keyboard when requested, even if a virtual/hardware keyboard is attached.
    super.onEvaluateInputViewShown()
    return true
  }

  override fun onWindowShown() {
    super.onWindowShown()
    attachViewTreeOwners(window?.window?.decorView)
    if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
      lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }
  }

  override fun onWindowHidden() {
    super.onWindowHidden()
    if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
      lifecycleRegistry.currentState = Lifecycle.State.STARTED
    }
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    lastEditorInfo = info
    attachViewTreeOwners(window?.window?.decorView)
    if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
      lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    val inputType = info?.inputType ?: InputType.TYPE_CLASS_TEXT
    val inputClass = inputType and InputType.TYPE_MASK_CLASS
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
      variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
      variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
      variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
    val noSuggestionsFlag = (inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0

    val initialMode = if (inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE) {
      KeyboardMode.SYMBOLS_PRIMARY
    } else {
      KeyboardMode.LETTERS
    }

    dismissedGrammarOriginal = null
    undoAutoCorrectState = null
    aiCorrectionJob?.cancel()
    aiTranslationJob?.cancel()
    aiToneJob?.cancel()

    uiState.value = uiState.value.copy(
      mode = initialMode,
      enterAction = KeyboardLayouts.enterActionFromEditorInfo(info),
      allowSuggestionsInField = !isPassword && !noSuggestionsFlag,
      canUndoAutoCorrect = false,
      aiGrammarState = AiGrammarUiState.Idle,
      translationState = AiTranslationUiState.Idle,
      aiToneState = AiToneUiState.Idle,
      isCursorDragging = false,
    )
    syncCurrentClipboard()
    refreshIntelligenceState()
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    super.onFinishInputView(finishingInput)
    voiceController.cancelListening()
    aiCorrectionJob?.cancel()
    aiTranslationJob?.cancel()
    aiToneJob?.cancel()
    if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
      lifecycleRegistry.currentState = Lifecycle.State.STARTED
    }
  }

  override fun onEvaluateFullscreenMode(): Boolean = false

  override fun onUpdateSelection(
    oldSelStart: Int,
    oldSelEnd: Int,
    newSelStart: Int,
    newSelEnd: Int,
    candidatesStart: Int,
    candidatesEnd: Int,
  ) {
    super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
    refreshIntelligenceState()
  }

  override fun onDestroy() {
    try {
      clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
    } catch (_: Exception) {
    }
    voiceController.destroy()
    if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
      lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
      lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }
    store.clear()
    super.onDestroy()
  }

  private fun attachViewTreeOwners(view: View?) {
    view ?: return
    view.setViewTreeLifecycleOwner(this)
    view.setViewTreeSavedStateRegistryOwner(this)
    view.setViewTreeViewModelStoreOwner(this)
  }

  private fun handleCharacterTap(rawChar: String) {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    val settings = repository.settings.value

    if (rawChar.length == 1 && rawChar[0] in charArrayOf('.', ',', '!', '?', ';', ':')) {
      handlePunctuationCharacter(ic, rawChar, settings)
      return
    }

    undoAutoCorrectState = null
    ic.beginBatchEdit()
    ic.commitText(rawChar, 1)
    ic.endBatchEdit()

    // Reset single-shot shift back to lowercase after typing a letter
    if (uiState.value.shiftState == ShiftState.SHIFT_ONCE && rawChar.any { it.isLetter() }) {
      uiState.value = uiState.value.copy(shiftState = ShiftState.LOWERCASE)
    }

    refreshIntelligenceState()
  }

  private fun handlePunctuationCharacter(
    ic: InputConnection,
    punct: String,
    settings: KeyboardSettings,
  ) {
    val before = ic.getTextBeforeCursor(160, 0)?.toString().orEmpty()
    val currentWord = extractTrailingWord(before)

    ic.beginBatchEdit()
    var replacementWord: String? = null
    if (settings.autoSpellCheck && uiState.value.allowSuggestionsInField && currentWord.isNotEmpty()) {
      replacementWord = spellChecker.autoCorrect(currentWord, settings.learnedWords)
      if (replacementWord != null) {
        ic.deleteSurroundingText(currentWord.length, 0)
        ic.commitText(replacementWord, 1)
      } else {
        repository.learnWord(currentWord)
      }
    }

    // Smart spacing: remove trailing space right before punctuation if user typed "oi ,"
    val updatedBefore = if (replacementWord != null) {
      before.dropLast(currentWord.length) + replacementWord
    } else before

    if (updatedBefore.endsWith(" ")) {
      ic.deleteSurroundingText(1, 0)
    }

    val trailingSpace = if (punct in setOf(".", ",", "!", "?", ";", ":")) " " else ""
    ic.commitText("$punct$trailingSpace", 1)
    ic.endBatchEdit()

    if (replacementWord != null) {
      undoAutoCorrectState = AutoCorrectUndo(
        originalWord = currentWord,
        correctedWithTrailing = "$replacementWord$punct$trailingSpace",
      )
    } else {
      undoAutoCorrectState = null
    }

    refreshIntelligenceState()
  }

  private fun handleSpaceTap() {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_SPACEBAR)
    val settings = repository.settings.value
    val before = ic.getTextBeforeCursor(160, 0)?.toString().orEmpty()

    val currentWord = extractTrailingWord(before)
    ic.beginBatchEdit()

    // Auto spellcheck on current word
    var appliedReplacement: String? = null
    if (settings.autoSpellCheck && uiState.value.allowSuggestionsInField && currentWord.isNotEmpty()) {
      val corrected = spellChecker.autoCorrect(currentWord, settings.learnedWords)
      if (corrected != null) {
        ic.deleteSurroundingText(currentWord.length, 0)
        ic.commitText(corrected, 1)
        appliedReplacement = corrected
      } else {
        repository.learnWord(currentWord)
      }
    }

    // Safe contextual grammar auto-fix on space
    val textAfterSpell = if (appliedReplacement != null) {
      before.dropLast(currentWord.length) + appliedReplacement
    } else before

    var grammarApplied = false
    if (settings.autoGrammarCheck && uiState.value.allowSuggestionsInField) {
      val issue = grammarEngine.analyzeTail(textAfterSpell)
      if (issue != null && issue.autoApplyOnSpace && issue.originalPhrase != dismissedGrammarOriginal) {
        if (textAfterSpell.endsWith(issue.originalPhrase, ignoreCase = false)) {
          ic.deleteSurroundingText(issue.originalPhrase.length, 0)
          ic.commitText("${issue.replacementPhrase} ", 1)
          grammarApplied = true
        }
      }
    }

    if (!grammarApplied) {
      ic.commitText(" ", 1)
    }

    ic.endBatchEdit()

    undoAutoCorrectState = if (appliedReplacement != null && !grammarApplied) {
      AutoCorrectUndo(
        originalWord = currentWord,
        correctedWithTrailing = "$appliedReplacement ",
      )
    } else {
      null
    }

    refreshIntelligenceState()
  }

  private fun handleBackspace() {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_DELETE)

    // Check if user wants to undo immediate last autocorrection
    val undo = undoAutoCorrectState
    if (undo != null) {
      val before = ic.getTextBeforeCursor(undo.correctedWithTrailing.length + 4, 0)?.toString().orEmpty()
      if (before.endsWith(undo.correctedWithTrailing)) {
        ic.beginBatchEdit()
        ic.deleteSurroundingText(undo.correctedWithTrailing.length, 0)
        ic.commitText("${undo.originalWord} ", 1)
        ic.endBatchEdit()
        undoAutoCorrectState = null
        refreshIntelligenceState()
        return
      }
    }
    undoAutoCorrectState = null

    val selected = ic.getSelectedText(0)
    ic.beginBatchEdit()
    if (!selected.isNullOrEmpty()) {
      ic.commitText("", 1)
    } else {
      val before = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()
      if (before.isNotEmpty()) {
        // Delete full surrogate pair / grapheme cluster if last char is emoji
        val countToDelete = if (before.length >= 2 && Character.isLowSurrogate(before.last())) 2 else 1
        ic.deleteSurroundingText(countToDelete, 0)
      } else {
        ic.deleteSurroundingText(1, 0)
      }
    }
    ic.endBatchEdit()
    refreshIntelligenceState()
  }

  private fun handleBackspaceWordSwipe() {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_DELETE)
    undoAutoCorrectState = null
    val before = ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
    if (before.isEmpty()) return

    var idx = before.length - 1
    while (idx >= 0 && before[idx].isWhitespace()) {
      idx--
    }
    while (idx >= 0 && !before[idx].isWhitespace()) {
      idx--
    }
    val deleteCount = (before.length - 1 - idx).coerceAtLeast(1)
    ic.beginBatchEdit()
    ic.deleteSurroundingText(deleteCount, 0)
    ic.endBatchEdit()
    refreshIntelligenceState()
  }

  private fun handleCursorStep(deltaSteps: Int) {
    if (deltaSteps == 0 || !repository.settings.value.spaceCursorControlEnabled) return
    val ic = currentInputConnection ?: return
    undoAutoCorrectState = null
    hapticPulse()
    val keyCode = if (deltaSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
    repeat(abs(deltaSteps).coerceAtMost(8)) {
      ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
      ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
  }

  private fun syncCurrentClipboard() {
    if (!repository.settings.value.clipboardEnabled) return
    val cm = clipboardManager ?: return
    try {
      val clip = cm.primaryClip ?: return
      if (clip.itemCount <= 0) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val isSensitive = clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
        if (isSensitive) return
      }
      val text = clip.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
      if (text.isNotBlank()) {
        clipboardRepository.addClip(text)
      }
    } catch (_: Exception) {
    }
  }

  private fun handlePasteClipboardEntry(entry: ClipboardEntry) {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    undoAutoCorrectState = null
    ic.beginBatchEdit()
    ic.commitText(entry.text, 1)
    ic.endBatchEdit()
    refreshIntelligenceState()
  }

  private fun handleEnterTap() {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_RETURN)
    undoAutoCorrectState = null

    val info = lastEditorInfo
    val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
    val noEnterAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

    if (!noEnterAction && action in listOf(
        EditorInfo.IME_ACTION_SEND,
        EditorInfo.IME_ACTION_SEARCH,
        EditorInfo.IME_ACTION_GO,
        EditorInfo.IME_ACTION_NEXT,
        EditorInfo.IME_ACTION_DONE,
      )
    ) {
      ic.performEditorAction(action)
    } else {
      ic.beginBatchEdit()
      ic.commitText("\n", 1)
      ic.endBatchEdit()
    }
    refreshIntelligenceState()
  }

  private fun handleShiftTap() {
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    val next = when (uiState.value.shiftState) {
      ShiftState.LOWERCASE -> ShiftState.SHIFT_ONCE
      ShiftState.SHIFT_ONCE -> ShiftState.LOWERCASE
      ShiftState.CAPS_LOCK -> ShiftState.LOWERCASE
    }
    uiState.value = uiState.value.copy(shiftState = next)
  }

  private fun handleEmojiTap(emoji: String) {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    ic.beginBatchEdit()
    ic.commitText(emoji, 1)
    ic.endBatchEdit()
    repository.recordRecentEmoji(emoji)
    undoAutoCorrectState = null
    refreshIntelligenceState()
  }

  private fun handleSuggestionTap(item: SuggestionItem) {
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    val before = ic.getTextBeforeCursor(160, 0)?.toString().orEmpty()
    val currentWord = extractTrailingWord(before)

    ic.beginBatchEdit()
    if (currentWord.isNotEmpty()) {
      ic.deleteSurroundingText(currentWord.length, 0)
    }
    ic.commitText("${item.text} ", 1)
    ic.endBatchEdit()

    repository.learnWord(item.text)
    undoAutoCorrectState = null
    refreshIntelligenceState()
  }

  private fun handleApplyGrammar() {
    val ic = currentInputConnection ?: return
    val issue = uiState.value.grammarIssue ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)

    val before = ic.getTextBeforeCursor(160, 0)?.toString().orEmpty()
    val idx = before.lastIndexOf(issue.originalPhrase)
    if (idx >= 0) {
      val charsAfterPhrase = before.length - (idx + issue.originalPhrase.length)
      val trailing = before.takeLast(charsAfterPhrase)
      ic.beginBatchEdit()
      ic.deleteSurroundingText(issue.originalPhrase.length + charsAfterPhrase, 0)
      ic.commitText("${issue.replacementPhrase}$trailing", 1)
      ic.endBatchEdit()
    }
    dismissedGrammarOriginal = null
    refreshIntelligenceState()
  }

  private fun extractSegmentToProcess(ic: InputConnection): ExtractedSegment {
    val selected = ic.getSelectedText(0)?.toString().orEmpty()
    val wasSelection = selected.isNotBlank()

    return if (wasSelection) {
      ExtractedSegment(
        wasSelection = true,
        segmentToReplace = selected,
        textToAnalyze = selected.trim(),
      )
    } else {
      val before = ic.getTextBeforeCursor(500, 0)?.toString().orEmpty()
      val lastNewline = before.lastIndexOf('\n')
      val lineTail = if (lastNewline >= 0) before.substring(lastNewline + 1) else before
      val segment = lineTail.trimStart()
      ExtractedSegment(
        wasSelection = false,
        segmentToReplace = segment,
        textToAnalyze = segment.trim(),
      )
    }
  }

  private fun handleAiFixTap() {
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    val ic = currentInputConnection ?: return
    val extracted = extractSegmentToProcess(ic)
    val strings = stringsFor(repository.settings.value.appLanguage)

    if (extracted.textToAnalyze.isEmpty()) {
      uiState.value = uiState.value.copy(
        translationState = AiTranslationUiState.Idle,
        aiGrammarState = AiGrammarUiState.Error(strings.imeTypeFirstError),
      )
      return
    }

    val target = if (extracted.textToAnalyze.contains(' ')) AiGrammarTarget.FULL_TEXT else AiGrammarTarget.CURRENT_WORD

    aiTranslationJob?.cancel()
    aiToneJob?.cancel()
    aiCorrectionJob?.cancel()
    uiState.value = uiState.value.copy(
      translationState = AiTranslationUiState.Idle,
      aiToneState = AiToneUiState.Idle,
      aiGrammarState = AiGrammarUiState.Loading,
    )

    aiCorrectionJob = lifecycleScope.launch {
      when (val result = aiGrammarAssistant.correctPortuguese(extracted.textToAnalyze, target)) {
        is AiCorrectionResult.Success -> {
          val trailing = if (!extracted.wasSelection && extracted.segmentToReplace.endsWith(" ")) " " else ""
          uiState.value = uiState.value.copy(
            aiGrammarState = AiGrammarUiState.Ready(
              originalText = extracted.segmentToReplace,
              correctedText = result.correctedText + trailing,
              explanation = result.explanation,
              hasChanges = result.hasChanges,
              targetCharCountBeforeCursor = if (extracted.wasSelection) 0 else extracted.segmentToReplace.length,
              wasSelection = extracted.wasSelection,
            )
          )
        }
        is AiCorrectionResult.Error -> {
          uiState.value = uiState.value.copy(
            aiGrammarState = AiGrammarUiState.Error(result.message)
          )
        }
      }
    }
  }

  private fun handleApplyAiCorrection() {
    val ready = uiState.value.aiGrammarState as? AiGrammarUiState.Ready ?: return
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)

    ic.beginBatchEdit()
    if (ready.wasSelection) {
      ic.commitText(ready.correctedText, 1)
    } else {
      val before = ic.getTextBeforeCursor(ready.targetCharCountBeforeCursor + 4, 0)?.toString().orEmpty()
      if (before.endsWith(ready.originalText)) {
        ic.deleteSurroundingText(ready.originalText.length, 0)
        ic.commitText(ready.correctedText, 1)
      } else {
        ic.deleteSurroundingText(ready.targetCharCountBeforeCursor, 0)
        ic.commitText(ready.correctedText, 1)
      }
    }
    ic.endBatchEdit()

    undoAutoCorrectState = AutoCorrectUndo(
      originalWord = ready.originalText.trimEnd(),
      correctedWithTrailing = ready.correctedText,
    )
    uiState.value = uiState.value.copy(aiGrammarState = AiGrammarUiState.Idle)
    refreshIntelligenceState()
  }

  private fun handleToneTap() {
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    if (uiState.value.aiToneState !is AiToneUiState.Idle) {
      aiToneJob?.cancel()
      uiState.value = uiState.value.copy(aiToneState = AiToneUiState.Idle)
      return
    }
    aiCorrectionJob?.cancel()
    aiTranslationJob?.cancel()
    uiState.value = uiState.value.copy(
      aiGrammarState = AiGrammarUiState.Idle,
      translationState = AiTranslationUiState.Idle,
      aiToneState = AiToneUiState.SelectingTone,
    )
  }

  private fun handleSelectToneStyle(style: AiToneStyle) {
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    val ic = currentInputConnection ?: return
    val extracted = extractSegmentToProcess(ic)
    val strings = stringsFor(repository.settings.value.appLanguage)

    aiCorrectionJob?.cancel()
    aiTranslationJob?.cancel()
    aiToneJob?.cancel()

    if (extracted.textToAnalyze.isEmpty()) {
      uiState.value = uiState.value.copy(
        aiGrammarState = AiGrammarUiState.Idle,
        translationState = AiTranslationUiState.Idle,
        aiToneState = AiToneUiState.Error(strings.imeTypeFirstError, style),
      )
      return
    }

    uiState.value = uiState.value.copy(
      aiGrammarState = AiGrammarUiState.Idle,
      translationState = AiTranslationUiState.Idle,
      aiToneState = AiToneUiState.Loading(style),
    )

    aiToneJob = lifecycleScope.launch {
      when (val result = aiGrammarAssistant.rewriteTone(extracted.textToAnalyze, style)) {
        is AiToneResult.Success -> {
          val trailing = if (!extracted.wasSelection && extracted.segmentToReplace.endsWith(" ")) " " else ""
          uiState.value = uiState.value.copy(
            aiToneState = AiToneUiState.Ready(
              originalText = extracted.segmentToReplace,
              rewrittenText = result.rewrittenText + trailing,
              style = style,
              targetCharCountBeforeCursor = if (extracted.wasSelection) 0 else extracted.segmentToReplace.length,
              wasSelection = extracted.wasSelection,
            )
          )
        }
        is AiToneResult.Error -> {
          uiState.value = uiState.value.copy(
            aiToneState = AiToneUiState.Error(result.message, style)
          )
        }
      }
    }
  }

  private fun handleApplyToneRewrite() {
    val ready = uiState.value.aiToneState as? AiToneUiState.Ready ?: return
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)

    ic.beginBatchEdit()
    if (ready.wasSelection) {
      ic.commitText(ready.rewrittenText, 1)
    } else {
      val before = ic.getTextBeforeCursor(ready.targetCharCountBeforeCursor + 4, 0)?.toString().orEmpty()
      if (before.endsWith(ready.originalText)) {
        ic.deleteSurroundingText(ready.originalText.length, 0)
        ic.commitText(ready.rewrittenText, 1)
      } else {
        ic.deleteSurroundingText(ready.targetCharCountBeforeCursor, 0)
        ic.commitText(ready.rewrittenText, 1)
      }
    }
    ic.endBatchEdit()

    undoAutoCorrectState = AutoCorrectUndo(
      originalWord = ready.originalText.trimEnd(),
      correctedWithTrailing = ready.rewrittenText,
    )
    uiState.value = uiState.value.copy(aiToneState = AiToneUiState.Idle)
    refreshIntelligenceState()
  }

  private fun handleTranslateTap() {
    if (uiState.value.translationState !is AiTranslationUiState.Idle) {
      keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
      aiTranslationJob?.cancel()
      uiState.value = uiState.value.copy(translationState = AiTranslationUiState.Idle)
      return
    }
    handleSelectTranslationTarget(repository.settings.value.translationTargetLanguage)
  }

  private fun handleSelectTranslationTarget(language: AppLanguage) {
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
    repository.setTranslationTargetLanguage(language)
    val ic = currentInputConnection ?: return
    val extracted = extractSegmentToProcess(ic)
    val strings = stringsFor(repository.settings.value.appLanguage)

    aiCorrectionJob?.cancel()
    aiToneJob?.cancel()
    aiTranslationJob?.cancel()

    if (extracted.textToAnalyze.isEmpty()) {
      uiState.value = uiState.value.copy(
        aiGrammarState = AiGrammarUiState.Idle,
        aiToneState = AiToneUiState.Idle,
        translationState = AiTranslationUiState.Error(strings.imeTypeFirstError, language),
      )
      return
    }

    uiState.value = uiState.value.copy(
      aiGrammarState = AiGrammarUiState.Idle,
      aiToneState = AiToneUiState.Idle,
      translationState = AiTranslationUiState.Loading(language),
    )

    aiTranslationJob = lifecycleScope.launch {
      when (val result = aiGrammarAssistant.translateText(extracted.textToAnalyze, language)) {
        is AiTranslationResult.Success -> {
          val trailing = if (!extracted.wasSelection && extracted.segmentToReplace.endsWith(" ")) " " else ""
          uiState.value = uiState.value.copy(
            translationState = AiTranslationUiState.Ready(
              originalText = extracted.segmentToReplace,
              translatedText = result.translatedText + trailing,
              targetLanguage = language,
              detectedSourceLanguage = result.detectedSourceLanguage,
              targetCharCountBeforeCursor = if (extracted.wasSelection) 0 else extracted.segmentToReplace.length,
              wasSelection = extracted.wasSelection,
            )
          )
        }
        is AiTranslationResult.Error -> {
          uiState.value = uiState.value.copy(
            translationState = AiTranslationUiState.Error(result.message, language)
          )
        }
      }
    }
  }

  private fun handleApplyTranslation() {
    val ready = uiState.value.translationState as? AiTranslationUiState.Ready ?: return
    val ic = currentInputConnection ?: return
    keyFeedback(AudioManager.FX_KEYPRESS_STANDARD)

    ic.beginBatchEdit()
    if (ready.wasSelection) {
      ic.commitText(ready.translatedText, 1)
    } else {
      val before = ic.getTextBeforeCursor(ready.targetCharCountBeforeCursor + 4, 0)?.toString().orEmpty()
      if (before.endsWith(ready.originalText)) {
        ic.deleteSurroundingText(ready.originalText.length, 0)
        ic.commitText(ready.translatedText, 1)
      } else {
        ic.deleteSurroundingText(ready.targetCharCountBeforeCursor, 0)
        ic.commitText(ready.translatedText, 1)
      }
    }
    ic.endBatchEdit()

    undoAutoCorrectState = AutoCorrectUndo(
      originalWord = ready.originalText.trimEnd(),
      correctedWithTrailing = ready.translatedText,
    )
    uiState.value = uiState.value.copy(translationState = AiTranslationUiState.Idle)
    refreshIntelligenceState()
  }

  private fun commitVoiceTranscript(transcript: String) {
    val ic = currentInputConnection ?: return
    val before = ic.getTextBeforeCursor(16, 0)?.toString().orEmpty()
    val needsLeadingSpace = before.isNotEmpty() && !before.last().isWhitespace()
    ic.beginBatchEdit()
    ic.commitText(if (needsLeadingSpace) " $transcript " else "$transcript ", 1)
    ic.endBatchEdit()
    refreshIntelligenceState()
  }

  private fun refreshIntelligenceState() {
    val ic = currentInputConnection
    val before = ic?.getTextBeforeCursor(160, 0)?.toString().orEmpty()
    val settings = repository.settings.value

    val currentWord = extractTrailingWord(before)
    val prevWord = extractPreviousWord(before, currentWord)

    // Auto-capitalization check (preserving CAPS_LOCK)
    val nextShift = if (uiState.value.shiftState == ShiftState.CAPS_LOCK) {
      ShiftState.CAPS_LOCK
    } else if (settings.autoCapitalize && shouldAutoCapitalize(before)) {
      ShiftState.SHIFT_ONCE
    } else if (currentWord.isNotEmpty() && uiState.value.shiftState == ShiftState.SHIFT_ONCE) {
      ShiftState.LOWERCASE
    } else {
      uiState.value.shiftState
    }

    val suggestions = if (settings.wordSuggestions && uiState.value.allowSuggestionsInField) {
      spellChecker.suggest(
        currentWord = currentWord,
        previousWord = prevWord,
        learnedWords = settings.learnedWords,
        allowSpellCorrection = settings.autoSpellCheck,
      )
    } else emptyList()

    val grammarIssue = if (settings.autoGrammarCheck && uiState.value.allowSuggestionsInField) {
      grammarEngine.analyzeTail(before)?.takeIf { it.originalPhrase != dismissedGrammarOriginal }
    } else null

    uiState.value = uiState.value.copy(
      shiftState = nextShift,
      suggestions = suggestions,
      grammarIssue = grammarIssue,
      canUndoAutoCorrect = undoAutoCorrectState != null,
    )
  }

  private fun shouldAutoCapitalize(textBeforeCursor: String): Boolean {
    if (textBeforeCursor.isEmpty()) return true
    val trimmed = textBeforeCursor.trimEnd()
    if (trimmed.isEmpty()) return true
    val last = trimmed.last()
    val endsSentence = last in charArrayOf('.', '!', '?') && textBeforeCursor.last().isWhitespace()
    val endsNewline = textBeforeCursor.last() == '\n'
    return endsSentence || endsNewline
  }

  private fun extractTrailingWord(textBeforeCursor: String): String {
    if (textBeforeCursor.isEmpty()) return ""
    var idx = textBeforeCursor.length - 1
    while (idx >= 0 && (textBeforeCursor[idx].isLetter() || textBeforeCursor[idx] == '\'')) {
      idx--
    }
    return textBeforeCursor.substring(idx + 1)
  }

  private fun extractPreviousWord(textBeforeCursor: String, currentWord: String): String? {
    val withoutCurrent = textBeforeCursor.dropLast(currentWord.length).trimEnd()
    if (withoutCurrent.isEmpty()) return null
    val tokens = withoutCurrent.split(Regex("\\s+"))
    return tokens.lastOrNull()?.takeIf { it.isNotBlank() }
  }

  private fun performUndoAutoCorrect() {
    val undo = undoAutoCorrectState ?: return
    val ic = currentInputConnection ?: return
    hapticPulse()
    val before = ic.getTextBeforeCursor(undo.correctedWithTrailing.length + 4, 0)?.toString().orEmpty()
    if (before.endsWith(undo.correctedWithTrailing)) {
      ic.beginBatchEdit()
      ic.deleteSurroundingText(undo.correctedWithTrailing.length, 0)
      val trailing = if (undo.correctedWithTrailing.endsWith(" ")) " " else ""
      ic.commitText("${undo.originalWord}$trailing", 1)
      ic.endBatchEdit()
    }
    undoAutoCorrectState = null
    refreshIntelligenceState()
  }

  private fun switchKeyboard() {
    hapticPulse()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val switched = switchToNextInputMethod(false)
      if (!switched) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
      }
    } else {
      val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
      imm.showInputMethodPicker()
    }
  }

  private fun openCompanionApp() {
    hapticPulse()
    val intent = Intent(this, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
  }

  private fun launchMicPermissionPrompt() {
    voiceController.clearErrorOrPrompt()
    val intent = Intent(this, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      putExtra(MainActivity.EXTRA_REQUEST_MIC, true)
    }
    startActivity(intent)
  }

  private fun keyFeedback(soundEffect: Int) {
    playKeySound(soundEffect)
    hapticPulse()
  }

  private fun playKeySound(soundEffect: Int) {
    val settings = repository.settings.value
    if (!settings.soundFeedback) return
    try {
      val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
      val effectId = when (settings.soundStyle) {
        KeyboardSoundStyle.CLASSIC -> AudioManager.FX_KEYPRESS_STANDARD
        KeyboardSoundStyle.MECHANICAL -> AudioManager.FX_KEYPRESS_SPACEBAR
        KeyboardSoundStyle.MODERN -> AudioManager.FX_KEYPRESS_DELETE
        KeyboardSoundStyle.WOOD -> AudioManager.FX_KEYPRESS_RETURN
        KeyboardSoundStyle.BUBBLE -> AudioManager.FX_KEY_CLICK
      }
      audioManager?.playSoundEffect(effectId)
    } catch (_: Exception) {
    }
  }

  @Suppress("DEPRECATION")
  private fun hapticPulse() {
    if (!repository.settings.value.hapticFeedback) return
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator?.vibrate(
          VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        )
      } else {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator?.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
          vibrator?.vibrate(12L)
        }
      }
    } catch (_: Exception) {
    }
  }
}
