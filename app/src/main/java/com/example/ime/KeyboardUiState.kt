package com.example.ime

import android.view.inputmethod.EditorInfo
import com.example.ai.AiToneStyle
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.ime.nlp.PortugueseGrammarEngine
import com.example.ime.nlp.SuggestionItem

enum class KeyboardMode {
  LETTERS,
  SYMBOLS_PRIMARY,
  SYMBOLS_SECONDARY,
  EMOJI,
  CLIPBOARD,
}

enum class ShiftState {
  LOWERCASE,
  SHIFT_ONCE,
  CAPS_LOCK,
}

enum class EnterActionType {
  RETURN,
  SEND,
  SEARCH,
  NEXT,
  DONE,
  GO,
}

sealed interface AiGrammarUiState {
  data object Idle : AiGrammarUiState
  data object Loading : AiGrammarUiState
  data class Ready(
    val originalText: String,
    val correctedText: String,
    val explanation: String,
    val hasChanges: Boolean,
    val targetCharCountBeforeCursor: Int,
    val wasSelection: Boolean,
  ) : AiGrammarUiState
  data class Error(val message: String) : AiGrammarUiState
}

sealed interface AiTranslationUiState {
  data object Idle : AiTranslationUiState
  data object SelectingLanguage : AiTranslationUiState
  data class Loading(val targetLanguage: AppLanguage) : AiTranslationUiState
  data class Ready(
    val originalText: String,
    val translatedText: String,
    val targetLanguage: AppLanguage,
    val detectedSourceLanguage: String,
    val targetCharCountBeforeCursor: Int,
    val wasSelection: Boolean,
  ) : AiTranslationUiState
  data class Error(val message: String, val targetLanguage: AppLanguage) : AiTranslationUiState
}

sealed interface AiToneUiState {
  data object Idle : AiToneUiState
  data object SelectingTone : AiToneUiState
  data class Loading(val style: AiToneStyle) : AiToneUiState
  data class Ready(
    val originalText: String,
    val rewrittenText: String,
    val style: AiToneStyle,
    val targetCharCountBeforeCursor: Int,
    val wasSelection: Boolean,
  ) : AiToneUiState
  data class Error(val message: String, val style: AiToneStyle) : AiToneUiState
}

data class KeyboardUiState(
  val mode: KeyboardMode = KeyboardMode.LETTERS,
  val shiftState: ShiftState = ShiftState.SHIFT_ONCE,
  val suggestions: List<SuggestionItem> = emptyList(),
  val grammarIssue: PortugueseGrammarEngine.GrammarIssue? = null,
  val aiGrammarState: AiGrammarUiState = AiGrammarUiState.Idle,
  val translationState: AiTranslationUiState = AiTranslationUiState.Idle,
  val aiToneState: AiToneUiState = AiToneUiState.Idle,
  val clipboardEntries: List<ClipboardEntry> = emptyList(),
  val isCursorDragging: Boolean = false,
  val voiceState: VoiceState = VoiceState.Idle,
  val enterAction: EnterActionType = EnterActionType.RETURN,
  val allowSuggestionsInField: Boolean = true,
  val canUndoAutoCorrect: Boolean = false,
)

object KeyboardLayouts {

  val numberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

  val ptBrRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
  val ptBrRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ç")
  val ptBrRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

  val row1DigitHints = mapOf(
    "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
    "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0",
  )

  val accentsMap: Map<String, List<String>> = mapOf(
    "a" to listOf("á", "à", "â", "ã", "ä", "ª"),
    "e" to listOf("é", "ê", "è", "ë"),
    "i" to listOf("í", "ì", "î", "ï"),
    "o" to listOf("ó", "ô", "õ", "ò", "ö", "º"),
    "u" to listOf("ú", "ü", "ù", "û"),
    "c" to listOf("ç", "ć"),
    "n" to listOf("ñ"),
    "." to listOf(".", "?", "!", ",", ";", ":", "-", "/", "@"),
  )

  val symbolsPrimaryRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
  val symbolsPrimaryRow2 = listOf("@", "#", "R$", "_", "&", "-", "+", "(", ")", "/")
  val symbolsPrimaryRow3 = listOf("*", "\"", "'", ":", ";", "!", "?")

  val symbolsSecondaryRow1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "∆")
  val symbolsSecondaryRow2 = listOf("£", "€", "¥", "^", "°", "=", "{", "}", "\\", "$")
  val symbolsSecondaryRow3 = listOf("%", "©", "®", "™", "✓", "[", "]", "<", ">")

  fun enterActionFromEditorInfo(editorInfo: EditorInfo?): EnterActionType {
    if (editorInfo == null) return EnterActionType.RETURN
    val action = editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
    return when (action) {
      EditorInfo.IME_ACTION_SEND -> EnterActionType.SEND
      EditorInfo.IME_ACTION_SEARCH -> EnterActionType.SEARCH
      EditorInfo.IME_ACTION_NEXT -> EnterActionType.NEXT
      EditorInfo.IME_ACTION_DONE -> EnterActionType.DONE
      EditorInfo.IME_ACTION_GO -> EnterActionType.GO
      else -> EnterActionType.RETURN
    }
  }
}
