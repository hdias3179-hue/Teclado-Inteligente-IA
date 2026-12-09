package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.ai.AiProviderMode
import com.example.ai.LocalInferenceBackend
import com.example.ai.LocalLlmCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KeyboardThemeId(val storageKey: String, val displayName: String, val subtitle: String) {
  CARBON_PRO("carbon_pro", "Carbon Pro", "Grafite fosco com contraste preciso"),
  STUDIO_LIGHT("studio_light", "Studio Light", "Branco limpo e minimalista"),
  AMOLED_OBSIDIAN("amoled_obsidian", "AMOLED Preto", "Preto absoluto com destaque esmeralda"),
  MIDNIGHT_COBALT("midnight_cobalt", "Azul Noturno", "Azul cobalto elegante e profissional"),
  WARM_ESPRESSO("warm_espresso", "Espresso Âmbar", "Marrom escuro com detalhes dourados"),
  SOFT_ROSE("soft_rose", "Quartzo Suave", "Tons claros rosados modernos");

  companion object {
    fun fromKey(key: String?): KeyboardThemeId =
      entries.firstOrNull { it.storageKey == key } ?: CARBON_PRO
  }
}

enum class KeyboardBackgroundType(val storageKey: String) {
  NONE("none"),
  IMAGE("image"),
  VIDEO("video");

  companion object {
    fun fromKey(key: String?): KeyboardBackgroundType =
      entries.firstOrNull { it.storageKey == key } ?: NONE
  }
}

enum class KeyboardHeightMode(val storageKey: String, val displayName: String, val keyHeightDp: Int) {
  COMPACT("compact", "Compacto", 42),
  STANDARD("standard", "Padrão", 48),
  TALL("tall", "Confortável", 54);

  companion object {
    fun fromKey(key: String?): KeyboardHeightMode =
      entries.firstOrNull { it.storageKey == key } ?: STANDARD
  }
}

enum class OneHandedMode(val storageKey: String) {
  OFF("off"),
  LEFT("left"),
  RIGHT("right");

  companion object {
    fun fromKey(key: String?): OneHandedMode =
      entries.firstOrNull { it.storageKey == key } ?: OFF
  }
}

enum class KeyboardSoundStyle(val storageKey: String, val displayName: String) {
  CLASSIC("classic", "Clássico"),
  MECHANICAL("mechanical", "Mecânico"),
  MODERN("modern", "Moderno"),
  WOOD("wood", "Madeira"),
  BUBBLE("bubble", "Bolha");

  companion object {
    fun fromKey(key: String?): KeyboardSoundStyle =
      entries.firstOrNull { it.storageKey == key } ?: CLASSIC
  }
}

data class KeyboardSettings(
  val autoSpellCheck: Boolean = true,
  val autoGrammarCheck: Boolean = true,
  val aiGrammarEnabled: Boolean = true,
  val aiToneRewriteEnabled: Boolean = true,
  val translationEnabled: Boolean = true,
  val wordSuggestions: Boolean = true,
  val voiceTypingEnabled: Boolean = true,
  val clipboardEnabled: Boolean = true,
  val spaceCursorControlEnabled: Boolean = true,
  val autoCapitalize: Boolean = true,
  val showNumberRow: Boolean = false,
  val hapticFeedback: Boolean = true,
  val soundFeedback: Boolean = true,
  val soundStyle: KeyboardSoundStyle = KeyboardSoundStyle.CLASSIC,
  val showKeyBorders: Boolean = true,
  val learnTypedWords: Boolean = true,
  val themeId: KeyboardThemeId = KeyboardThemeId.CARBON_PRO,
  val heightMode: KeyboardHeightMode = KeyboardHeightMode.STANDARD,
  val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
  val backgroundType: KeyboardBackgroundType = KeyboardBackgroundType.NONE,
  val backgroundMediaPath: String? = null,
  val backgroundDimAlpha: Float = 0.45f,
  val appLanguage: AppLanguage = AppLanguage.PT_BR,
  val translationTargetLanguage: AppLanguage = AppLanguage.EN,
  val aiProviderMode: AiProviderMode = AiProviderMode.GEMINI_CLOUD,
  val activeLocalModelId: String = LocalLlmCatalog.models.first().id,
  val localInferenceBackend: LocalInferenceBackend = LocalInferenceBackend.CPU,
  val hfAccessToken: String = "",
  val recentEmojis: List<String> = DEFAULT_RECENT_EMOJIS,
  val learnedWords: Map<String, Int> = emptyMap(),
) {
  companion object {
    val DEFAULT_RECENT_EMOJIS = listOf(
      "😂", "❤️", "😍", "🙏", "👍", "🔥", "😭", "🥰", "👏", "😊", "🎉", "🤔"
    )
  }
}

class KeyboardPreferencesRepository private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val prefs: SharedPreferences =
    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(readFromPrefs())
  val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

  private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
    _settings.value = readFromPrefs()
  }

  init {
    prefs.registerOnSharedPreferenceChangeListener(listener)
  }

  private fun readFromPrefs(): KeyboardSettings {
    val recentRaw = prefs.getString(KEY_RECENT_EMOJIS, null)
    val recentList =
      if (recentRaw.isNullOrBlank()) KeyboardSettings.DEFAULT_RECENT_EMOJIS
      else recentRaw.split("|").filter { it.isNotBlank() }

    val learnedRaw = prefs.getString(KEY_LEARNED_WORDS, null)
    val learnedMap = buildMap {
      if (!learnedRaw.isNullOrBlank()) {
        learnedRaw.split(";").forEach { entry ->
          val parts = entry.split(":")
          if (parts.size == 2) {
            val word = parts[0].trim()
            val count = parts[1].toIntOrNull() ?: 1
            if (word.isNotBlank()) put(word, count)
          }
        }
      }
    }

    val rawBgType = KeyboardBackgroundType.fromKey(prefs.getString(KEY_BG_TYPE, null))
    val rawBgPath = prefs.getString(KEY_BG_PATH, null)
    val effectiveBgType = if (rawBgPath.isNullOrBlank()) KeyboardBackgroundType.NONE else rawBgType

    return KeyboardSettings(
      autoSpellCheck = prefs.getBoolean(KEY_AUTO_SPELL, true),
      autoGrammarCheck = prefs.getBoolean(KEY_AUTO_GRAMMAR, true),
      aiGrammarEnabled = prefs.getBoolean(KEY_AI_GRAMMAR, true),
      aiToneRewriteEnabled = prefs.getBoolean(KEY_AI_TONE_REWRITE, true),
      translationEnabled = prefs.getBoolean(KEY_TRANSLATION_ENABLED, true),
      wordSuggestions = prefs.getBoolean(KEY_WORD_SUGGESTIONS, true),
      voiceTypingEnabled = prefs.getBoolean(KEY_VOICE_TYPING, true),
      clipboardEnabled = prefs.getBoolean(KEY_CLIPBOARD_ENABLED, true),
      spaceCursorControlEnabled = prefs.getBoolean(KEY_SPACE_CURSOR_CONTROL, true),
      autoCapitalize = prefs.getBoolean(KEY_AUTO_CAPITALIZE, true),
      showNumberRow = prefs.getBoolean(KEY_SHOW_NUMBER_ROW, false),
      hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
      soundFeedback = prefs.getBoolean(KEY_SOUND, true),
      soundStyle = KeyboardSoundStyle.fromKey(prefs.getString(KEY_SOUND_STYLE, null)),
      showKeyBorders = prefs.getBoolean(KEY_KEY_BORDERS, true),
      learnTypedWords = prefs.getBoolean(KEY_LEARN_WORDS, true),
      themeId = KeyboardThemeId.fromKey(prefs.getString(KEY_THEME_ID, null)),
      heightMode = KeyboardHeightMode.fromKey(prefs.getString(KEY_HEIGHT_MODE, null)),
      oneHandedMode = OneHandedMode.fromKey(prefs.getString(KEY_ONE_HANDED_MODE, null)),
      backgroundType = effectiveBgType,
      backgroundMediaPath = if (effectiveBgType == KeyboardBackgroundType.NONE) null else rawBgPath,
      backgroundDimAlpha = prefs.getFloat(KEY_BG_DIM_ALPHA, 0.45f).coerceIn(0.15f, 0.85f),
      appLanguage = AppLanguage.fromCode(prefs.getString(KEY_APP_LANGUAGE, null)),
      translationTargetLanguage = AppLanguage.fromCode(prefs.getString(KEY_TRANSLATION_TARGET, AppLanguage.EN.code)),
      aiProviderMode = AiProviderMode.fromKey(prefs.getString(KEY_AI_PROVIDER, null)),
      activeLocalModelId = prefs.getString(KEY_ACTIVE_LOCAL_MODEL_ID, null)
        ?.takeIf { it.isNotBlank() } ?: LocalLlmCatalog.models.first().id,
      localInferenceBackend = LocalInferenceBackend.fromKey(prefs.getString(KEY_LOCAL_BACKEND, null)),
      hfAccessToken = prefs.getString(KEY_HF_ACCESS_TOKEN, null).orEmpty(),
      recentEmojis = recentList,
      learnedWords = learnedMap,
    )
  }

  fun updateBoolean(key: String, value: Boolean) {
    prefs.edit().putBoolean(key, value).apply()
    _settings.value = readFromPrefs()
  }

  fun setTheme(themeId: KeyboardThemeId) {
    prefs.edit().putString(KEY_THEME_ID, themeId.storageKey).apply()
    _settings.value = readFromPrefs()
  }

  fun setHeightMode(heightMode: KeyboardHeightMode) {
    prefs.edit().putString(KEY_HEIGHT_MODE, heightMode.storageKey).apply()
    _settings.value = readFromPrefs()
  }

  fun setOneHandedMode(mode: OneHandedMode) {
    prefs.edit().putString(KEY_ONE_HANDED_MODE, mode.storageKey).apply()
    _settings.value = readFromPrefs()
  }

  fun setSoundStyle(style: KeyboardSoundStyle) {
    prefs.edit().putString(KEY_SOUND_STYLE, style.storageKey).apply()
    _settings.value = readFromPrefs()
  }

  fun setBackgroundMedia(type: KeyboardBackgroundType, filePath: String?) {
    if (type == KeyboardBackgroundType.NONE || filePath.isNullOrBlank()) {
      clearBackgroundMedia()
      return
    }
    prefs.edit()
      .putString(KEY_BG_TYPE, type.storageKey)
      .putString(KEY_BG_PATH, filePath)
      .apply()
    _settings.value = readFromPrefs()
  }

  fun setBackgroundDimAlpha(alpha: Float) {
    prefs.edit().putFloat(KEY_BG_DIM_ALPHA, alpha.coerceIn(0.15f, 0.85f)).apply()
    _settings.value = readFromPrefs()
  }

  fun clearBackgroundMedia() {
    KeyboardMediaStorage.clearSavedBackgrounds(appContext)
    prefs.edit()
      .putString(KEY_BG_TYPE, KeyboardBackgroundType.NONE.storageKey)
      .remove(KEY_BG_PATH)
      .apply()
    _settings.value = readFromPrefs()
  }

  fun setAppLanguage(language: AppLanguage) {
    prefs.edit().putString(KEY_APP_LANGUAGE, language.code).apply()
    _settings.value = readFromPrefs()
  }

  fun setTranslationTargetLanguage(language: AppLanguage) {
    prefs.edit().putString(KEY_TRANSLATION_TARGET, language.code).apply()
    _settings.value = readFromPrefs()
  }

  fun setAiProviderMode(mode: AiProviderMode) {
    prefs.edit().putString(KEY_AI_PROVIDER, mode.storageKey).apply()
    _settings.value = readFromPrefs()
  }

  fun setActiveLocalModelId(modelId: String) {
    prefs.edit().putString(KEY_ACTIVE_LOCAL_MODEL_ID, modelId).apply()
    _settings.value = readFromPrefs()
  }

  fun setLocalInferenceBackend(backend: LocalInferenceBackend) {
    prefs.edit().putString(KEY_LOCAL_BACKEND, backend.storageKey).apply()
    _settings.value = readFromPrefs()
  }

  fun setHfAccessToken(token: String) {
    prefs.edit().putString(KEY_HF_ACCESS_TOKEN, token.trim()).apply()
    _settings.value = readFromPrefs()
  }

  fun recordRecentEmoji(emoji: String) {
    val current = _settings.value.recentEmojis.toMutableList()
    current.remove(emoji)
    current.add(0, emoji)
    val trimmed = current.take(18)
    prefs.edit().putString(KEY_RECENT_EMOJIS, trimmed.joinToString("|")).apply()
    _settings.value = readFromPrefs()
  }

  fun learnWord(word: String) {
    if (!_settings.value.learnTypedWords) return
    val cleaned = word.trim().lowercase()
    if (cleaned.length < 3 || cleaned.length > 28) return
    if (!cleaned.all { it.isLetter() || it == '-' }) return
    val map = _settings.value.learnedWords.toMutableMap()
    map[cleaned] = (map[cleaned] ?: 0) + 1
    // Keep up to 250 most-frequent learned words
    val compacted = map.entries
      .sortedByDescending { it.value }
      .take(250)
      .joinToString(";") { "${it.key}:${it.value}" }
    prefs.edit().putString(KEY_LEARNED_WORDS, compacted).apply()
    _settings.value = readFromPrefs()
  }

  fun clearLearnedWords() {
    prefs.edit().remove(KEY_LEARNED_WORDS).apply()
    _settings.value = readFromPrefs()
  }

  companion object {
    private const val PREFS_NAME = "teclado_inteligente_prefs"

    const val KEY_AUTO_SPELL = "auto_spell_check"
    const val KEY_AUTO_GRAMMAR = "auto_grammar_check"
    const val KEY_AI_GRAMMAR = "ai_grammar_enabled"
    const val KEY_AI_TONE_REWRITE = "ai_tone_rewrite_enabled"
    const val KEY_TRANSLATION_ENABLED = "translation_enabled"
    const val KEY_WORD_SUGGESTIONS = "word_suggestions"
    const val KEY_VOICE_TYPING = "voice_typing_enabled"
    const val KEY_CLIPBOARD_ENABLED = "clipboard_enabled"
    const val KEY_SPACE_CURSOR_CONTROL = "space_cursor_control"
    const val KEY_AUTO_CAPITALIZE = "auto_capitalize"
    const val KEY_SHOW_NUMBER_ROW = "show_number_row"
    const val KEY_HAPTIC = "haptic_feedback"
    const val KEY_SOUND = "sound_feedback"
    const val KEY_SOUND_STYLE = "sound_style"
    const val KEY_KEY_BORDERS = "show_key_borders"
    const val KEY_LEARN_WORDS = "learn_typed_words"
    const val KEY_THEME_ID = "theme_id"
    const val KEY_HEIGHT_MODE = "height_mode"
    const val KEY_ONE_HANDED_MODE = "one_handed_mode"
    const val KEY_BG_TYPE = "bg_type"
    const val KEY_BG_PATH = "bg_media_path"
    const val KEY_BG_DIM_ALPHA = "bg_dim_alpha"
    const val KEY_APP_LANGUAGE = "app_language"
    const val KEY_TRANSLATION_TARGET = "translation_target_language"
    const val KEY_AI_PROVIDER = "ai_provider_mode"
    const val KEY_ACTIVE_LOCAL_MODEL_ID = "active_local_model_id"
    const val KEY_LOCAL_BACKEND = "local_inference_backend"
    const val KEY_HF_ACCESS_TOKEN = "hf_access_token"
    const val KEY_RECENT_EMOJIS = "recent_emojis"
    const val KEY_LEARNED_WORDS = "learned_words"

    @Volatile
    private var INSTANCE: KeyboardPreferencesRepository? = null

    fun getInstance(context: Context): KeyboardPreferencesRepository {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: KeyboardPreferencesRepository(context).also { INSTANCE = it }
      }
    }
  }
}
