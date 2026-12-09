package com.example.ai

import android.content.Context
import android.util.Log
import com.example.data.AppLanguage
import com.example.data.KeyboardPreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiGrammarAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val LOCAL_TIMEOUT_MS = 45_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val THINK_BLOCK_REGEX = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)
private val CODE_FENCE_REGEX = Regex("```(?:json)?|```", RegexOption.IGNORE_CASE)
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

enum class AiGrammarTarget {
  CURRENT_WORD,
  FULL_TEXT,
}

sealed interface AiCorrectionResult {
  data class Success(
    val originalText: String,
    val correctedText: String,
    val explanation: String,
    val hasChanges: Boolean,
  ) : AiCorrectionResult

  data class Error(val message: String) : AiCorrectionResult
}

sealed interface AiTranslationResult {
  data class Success(
    val originalText: String,
    val translatedText: String,
    val targetLanguage: AppLanguage,
    val detectedSourceLanguage: String,
  ) : AiTranslationResult

  data class Error(val message: String) : AiTranslationResult
}

enum class AiToneStyle(val storageKey: String) {
  FORMAL("formal"),
  FRIENDLY("friendly"),
  CONCISE("concise"),
  EXPANDED("expanded");

  companion object {
    fun fromKey(key: String?): AiToneStyle =
      entries.firstOrNull { it.storageKey == key } ?: FRIENDLY
  }
}

sealed interface AiToneResult {
  data class Success(
    val originalText: String,
    val rewrittenText: String,
    val style: AiToneStyle,
  ) : AiToneResult

  data class Error(val message: String) : AiToneResult
}

/**
 * Dual-engine AI grammar corrector & translator:
 * - Cloud mode: Gemini via Firebase AI Logic (gemini-4-hydrogen with failover to gemini-3.5-flash-lite).
 * - Offline mode: Downloaded Qwen / Gemma .litertlm models running locally on-device via LiteRT-LM.
 */
class AiGrammarAssistant(private val context: Context? = null) {

  private val correctionSchema = Schema.obj(
    properties = mapOf(
      "correctedText" to Schema.string(
        description = "Texto em português brasileiro com ortografia, acentuação, pontuação e gramática corrigidas, preservando emojis e o sentido original."
      ),
      "explanation" to Schema.string(
        description = "Explicação curta em português (máximo 12 palavras) sobre o ajuste feito, ou 'Texto já está correto.' se não houve alteração."
      ),
      "hasChanges" to Schema.boolean(
        description = "Verdadeiro se alguma correção foi aplicada."
      ),
    )
  )

  private val sharedSystemInstruction = content {
    text(
      "Você é um corretor especialista em português brasileiro para um teclado de celular. " +
        "Corrija erros de ortografia, acentuação, pontuação e gramática mantendo o tom natural do usuário e preservando emojis, links e nomes próprios. " +
        "Se o texto contiver apenas uma palavra errada, retorne apenas a palavra corrigida em correctedText. " +
        "Nunca adicione comentários extras fora do JSON."
    )
  }

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = correctionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = sharedSystemInstruction,
    )

  private val translationSchema = Schema.obj(
    properties = mapOf(
      "translatedText" to Schema.string(
        description = "Natural, accurate translation into the requested target language, preserving emojis, names, and line breaks."
      ),
      "detectedSourceLanguage" to Schema.string(
        description = "Short name of the detected input language."
      ),
    )
  )

  private val translationSystemInstruction = content {
    text(
      "You are an expert mobile keyboard translator. Translate the user's message accurately and naturally into the requested target language, preserving emojis, formatting, and tone. Return only the requested JSON schema."
    )
  }

  private fun createTranslationModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = translationSystemInstruction,
    )

  private val primaryTranslationModel by lazy {
    createTranslationModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackTranslationModel by lazy {
    createTranslationModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  private val toneSchema = Schema.obj(
    properties = mapOf(
      "rewrittenText" to Schema.string(
        description = "Rewritten version of the message matching the requested tone, preserving emojis, names, links, and the user's language."
      ),
    )
  )

  private val toneSystemInstruction = content {
    text(
      "You are an expert mobile keyboard writing assistant. Rewrite the user's message in the requested tone " +
        "(formal/professional, friendly/warm, concise/shorter, or expanded/more detailed) while keeping the exact same language, emojis, and core meaning. " +
        "Return only the requested JSON schema."
    )
  }

  private fun createToneModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = toneSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = toneSystemInstruction,
    )

  private val primaryToneModel by lazy {
    createToneModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackToneModel by lazy {
    createToneModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  private val primaryModel by lazy {
    createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackModel by lazy {
    createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  suspend fun correctPortuguese(
    inputText: String,
    target: AiGrammarTarget = AiGrammarTarget.FULL_TEXT,
  ): AiCorrectionResult {
    val trimmed = inputText.trim()
    if (trimmed.isEmpty()) {
      return AiCorrectionResult.Error("Digite alguma palavra ou frase para corrigir com IA.")
    }

    val appContext = context?.applicationContext
    val settings = appContext?.let { KeyboardPreferencesRepository.getInstance(it).settings.value }
    if (appContext != null && settings?.aiProviderMode == AiProviderMode.LOCAL_OFFLINE) {
      return correctWithLocalModel(appContext, trimmed, target, settings.activeLocalModelId, settings.localInferenceBackend)
    }

    val prompt = when (target) {
      AiGrammarTarget.CURRENT_WORD ->
        "Corrija a ortografia e acentuação em português brasileiro desta palavra mantendo a capitalização adequada:\n$trimmed"
      AiGrammarTarget.FULL_TEXT ->
        "Corrija a ortografia, pontuação e gramática em português brasileiro do texto abaixo:\n$trimmed"
    }

    return try {
      val jsonString = runWithFallback { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }

      parseCorrectionResponse(raw = jsonString, original = trimmed)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI grammar correction timed out after fallback", e)
      AiCorrectionResult.Error("Tempo esgotado na correção com IA. Verifique sua conexão.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI grammar correction failed", e)
      AiCorrectionResult.Error(e.localizedMessage ?: "Falha ao corrigir com IA.")
    }
  }

  private suspend fun correctWithLocalModel(
    appContext: Context,
    trimmed: String,
    target: AiGrammarTarget,
    activeModelId: String,
    backend: LocalInferenceBackend,
  ): AiCorrectionResult {
    val manager = LocalLlmManager.getInstance(appContext)
    val modelPath = manager.resolveModelPath(activeModelId)
      ?: manager.anyDownloadedModelId()?.let { manager.resolveModelPath(it) }
      ?: return AiCorrectionResult.Error("Nenhum modelo Qwen ou Gemma baixado. Baixe um na aba IA.")

    val systemPrompt = "Você é um corretor de português brasileiro em teclado de celular. " +
      "Responda apenas JSON válido sem explicações extras: " +
      "{\"correctedText\":\"...\",\"explanation\":\"...\",\"hasChanges\":true}"

    val userPrompt = when (target) {
      AiGrammarTarget.CURRENT_WORD ->
        "/no_think\nCorrija ortografia e acentos da palavra e retorne apenas JSON:\n$trimmed"
      AiGrammarTarget.FULL_TEXT ->
        "/no_think\nCorrija ortografia e gramática do texto e retorne apenas JSON:\n$trimmed"
    }

    return try {
      val raw = withTimeout(LOCAL_TIMEOUT_MS) {
        manager.generateSingleTurn(
          modelPath = modelPath,
          preferredBackend = backend,
          systemInstruction = systemPrompt,
          userPrompt = userPrompt,
        )
      }
      parseCorrectionResponse(raw = raw, original = trimmed)
    } catch (e: TimeoutCancellationException) {
      AiCorrectionResult.Error("Modelo local demorou demais para responder.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Local LLM correction failed", e)
      AiCorrectionResult.Error(e.localizedMessage ?: "Falha no modelo local (Qwen/Gemma).")
    }
  }

  suspend fun translateText(
    inputText: String,
    targetLanguage: AppLanguage,
  ): AiTranslationResult {
    val trimmed = inputText.trim()
    if (trimmed.isEmpty()) {
      return AiTranslationResult.Error("Digite algo antes de traduzir.")
    }

    val appContext = context?.applicationContext
    val settings = appContext?.let { KeyboardPreferencesRepository.getInstance(it).settings.value }
    if (appContext != null && settings?.aiProviderMode == AiProviderMode.LOCAL_OFFLINE) {
      return translateWithLocalModel(appContext, trimmed, targetLanguage, settings.activeLocalModelId, settings.localInferenceBackend)
    }

    val prompt =
      "Translate the following text into ${targetLanguage.nativeName} (${targetLanguage.portugueseName}, code ${targetLanguage.code}):\n$trimmed"

    return try {
      val jsonString = runWithFallback(
        primary = primaryTranslationModel,
        fallback = fallbackTranslationModel,
      ) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }

      parseTranslationResponse(raw = jsonString, original = trimmed, targetLanguage = targetLanguage)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI translation timed out after fallback", e)
      AiTranslationResult.Error("Tempo esgotado na tradução. Tente novamente.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI translation failed", e)
      AiTranslationResult.Error(e.localizedMessage ?: "Falha ao traduzir com IA.")
    }
  }

  private suspend fun translateWithLocalModel(
    appContext: Context,
    trimmed: String,
    targetLanguage: AppLanguage,
    activeModelId: String,
    backend: LocalInferenceBackend,
  ): AiTranslationResult {
    val manager = LocalLlmManager.getInstance(appContext)
    val modelPath = manager.resolveModelPath(activeModelId)
      ?: manager.anyDownloadedModelId()?.let { manager.resolveModelPath(it) }
      ?: return AiTranslationResult.Error("Nenhum modelo Qwen ou Gemma baixado. Baixe um na aba IA.")

    val systemPrompt = "You are a mobile keyboard translator. Return only valid JSON: " +
      "{\"translatedText\":\"...\",\"detectedSourceLanguage\":\"...\"}"
    val userPrompt =
      "/no_think\nTranslate accurately into ${targetLanguage.nativeName} (${targetLanguage.code}) and return only JSON:\n$trimmed"

    return try {
      val raw = withTimeout(LOCAL_TIMEOUT_MS) {
        manager.generateSingleTurn(
          modelPath = modelPath,
          preferredBackend = backend,
          systemInstruction = systemPrompt,
          userPrompt = userPrompt,
        )
      }
      parseTranslationResponse(raw = raw, original = trimmed, targetLanguage = targetLanguage)
    } catch (e: TimeoutCancellationException) {
      AiTranslationResult.Error("Modelo local demorou demais para traduzir.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Local LLM translation failed", e)
      AiTranslationResult.Error(e.localizedMessage ?: "Falha na tradução offline.")
    }
  }

  suspend fun rewriteTone(
    inputText: String,
    style: AiToneStyle,
  ): AiToneResult {
    val trimmed = inputText.trim()
    if (trimmed.isEmpty()) {
      return AiToneResult.Error("Digite algo antes de reescrever o tom.")
    }

    val appContext = context?.applicationContext
    val settings = appContext?.let { KeyboardPreferencesRepository.getInstance(it).settings.value }
    if (appContext != null && settings?.aiProviderMode == AiProviderMode.LOCAL_OFFLINE) {
      return rewriteToneWithLocalModel(appContext, trimmed, style, settings.activeLocalModelId, settings.localInferenceBackend)
    }

    val stylePrompt = when (style) {
      AiToneStyle.FORMAL -> "formal, educado e profissional (ideal para trabalho ou clientes)"
      AiToneStyle.FRIENDLY -> "amigável, acolhedor e natural"
      AiToneStyle.CONCISE -> "curto, direto ao ponto e objetivo, resumindo sem perder o sentido"
      AiToneStyle.EXPANDED -> "mais detalhado, claro e completo, mantendo o mesmo idioma"
    }
    val prompt = "Reescreva a mensagem abaixo com tom $stylePrompt mantendo o mesmo idioma original:\n$trimmed"

    return try {
      val jsonString = runWithFallback(
        primary = primaryToneModel,
        fallback = fallbackToneModel,
      ) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }
      parseToneResponse(raw = jsonString, original = trimmed, style = style)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI tone rewrite timed out after fallback", e)
      AiToneResult.Error("Tempo esgotado ao reescrever o tom. Tente novamente.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI tone rewrite failed", e)
      AiToneResult.Error(e.localizedMessage ?: "Falha ao reescrever o tom com IA.")
    }
  }

  private suspend fun rewriteToneWithLocalModel(
    appContext: Context,
    trimmed: String,
    style: AiToneStyle,
    activeModelId: String,
    backend: LocalInferenceBackend,
  ): AiToneResult {
    val manager = LocalLlmManager.getInstance(appContext)
    val modelPath = manager.resolveModelPath(activeModelId)
      ?: manager.anyDownloadedModelId()?.let { manager.resolveModelPath(it) }
      ?: return AiToneResult.Error("Nenhum modelo Qwen ou Gemma baixado. Baixe um na aba IA.")

    val systemPrompt = "You are a mobile keyboard writing assistant. Return only valid JSON: " +
      "{\"rewrittenText\":\"...\"}"
    val styleInstruction = when (style) {
      AiToneStyle.FORMAL -> "formal and professional"
      AiToneStyle.FRIENDLY -> "warm, friendly, and natural"
      AiToneStyle.CONCISE -> "short, concise, and direct"
      AiToneStyle.EXPANDED -> "clearer and slightly more detailed"
    }
    val userPrompt =
      "/no_think\nRewrite this message in a $styleInstruction tone in the exact same language and return only JSON:\n$trimmed"

    return try {
      val raw = withTimeout(LOCAL_TIMEOUT_MS) {
        manager.generateSingleTurn(
          modelPath = modelPath,
          preferredBackend = backend,
          systemInstruction = systemPrompt,
          userPrompt = userPrompt,
        )
      }
      parseToneResponse(raw = raw, original = trimmed, style = style)
    } catch (e: TimeoutCancellationException) {
      AiToneResult.Error("Modelo local demorou demais para reescrever.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Local LLM tone rewrite failed", e)
      AiToneResult.Error(e.localizedMessage ?: "Falha ao reescrever offline.")
    }
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel = primaryModel,
    fallback: GenerativeModel = fallbackModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  companion object {
    internal fun sanitizeModelOutput(raw: String): String {
      return raw
        .replace(THINK_BLOCK_REGEX, "")
        .replace(CODE_FENCE_REGEX, "")
        .trim()
    }

    internal fun extractJsonObject(cleaned: String): JSONObject? {
      val start = cleaned.indexOf('{')
      val end = cleaned.lastIndexOf('}')
      if (start < 0 || end <= start) return null
      return try {
        JSONObject(cleaned.substring(start, end + 1))
      } catch (_: Exception) {
        null
      }
    }

    fun parseCorrectionResponse(raw: String, original: String): AiCorrectionResult {
      val cleaned = sanitizeModelOutput(raw)
      if (cleaned.isBlank()) {
        return AiCorrectionResult.Error("A IA retornou uma resposta vazia. Tente novamente.")
      }

      val json = extractJsonObject(cleaned)
      return if (json != null) {
        val corrected = json.optString("correctedText", "").trim()
        val explanation = json.optString("explanation", "Correção concluída.").trim()
        val hasChanges = json.optBoolean("hasChanges", corrected != original)
        if (corrected.isEmpty()) {
          AiCorrectionResult.Error("Não foi possível interpretar a sugestão da IA.")
        } else {
          AiCorrectionResult.Success(
            originalText = original,
            correctedText = corrected,
            explanation = explanation.ifBlank { "Correção concluída." },
            hasChanges = hasChanges && corrected != original,
          )
        }
      } else {
        // Fallback when lightweight offline model answers in plain text instead of JSON
        val plain = cleaned.trim().trim('"')
        if (plain.isEmpty()) {
          AiCorrectionResult.Error("Não foi possível interpretar a sugestão da IA.")
        } else {
          AiCorrectionResult.Success(
            originalText = original,
            correctedText = plain,
            explanation = if (plain != original) "Corrigido offline no aparelho." else "Texto já está correto.",
            hasChanges = plain != original,
          )
        }
      }
    }

    fun parseTranslationResponse(
      raw: String,
      original: String,
      targetLanguage: AppLanguage,
    ): AiTranslationResult {
      val cleaned = sanitizeModelOutput(raw)
      if (cleaned.isBlank()) {
        return AiTranslationResult.Error("A IA retornou uma tradução vazia.")
      }

      val json = extractJsonObject(cleaned)
      return if (json != null) {
        val translated = json.optString("translatedText", "").trim()
        val detected = json.optString("detectedSourceLanguage", "").trim()
        if (translated.isEmpty()) {
          AiTranslationResult.Error("Não foi possível obter a tradução.")
        } else {
          AiTranslationResult.Success(
            originalText = original,
            translatedText = translated,
            targetLanguage = targetLanguage,
            detectedSourceLanguage = detected,
          )
        }
      } else {
        val plain = cleaned.trim().trim('"')
        if (plain.isEmpty()) {
          AiTranslationResult.Error("Não foi possível obter a tradução.")
        } else {
          AiTranslationResult.Success(
            originalText = original,
            translatedText = plain,
            targetLanguage = targetLanguage,
            detectedSourceLanguage = "",
          )
        }
      }
    }

    fun parseToneResponse(
      raw: String,
      original: String,
      style: AiToneStyle,
    ): AiToneResult {
      val cleaned = sanitizeModelOutput(raw)
      if (cleaned.isBlank()) {
        return AiToneResult.Error("A IA retornou uma resposta vazia. Tente novamente.")
      }

      val json = extractJsonObject(cleaned)
      return if (json != null) {
        val rewritten = json.optString("rewrittenText", "").trim()
        if (rewritten.isEmpty()) {
          AiToneResult.Error("Não foi possível reescrever o tom.")
        } else {
          AiToneResult.Success(
            originalText = original,
            rewrittenText = rewritten,
            style = style,
          )
        }
      } else {
        val plain = cleaned.trim().trim('"')
        if (plain.isEmpty()) {
          AiToneResult.Error("Não foi possível reescrever o tom.")
        } else {
          AiToneResult.Success(
            originalText = original,
            rewrittenText = plain,
            style = style,
          )
        }
      }
    }
  }
}
