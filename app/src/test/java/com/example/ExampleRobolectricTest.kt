package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import com.example.ai.AiCorrectionResult
import com.example.ai.AiGrammarAssistant
import com.example.ai.AiProviderMode
import com.example.ai.AiToneResult
import com.example.ai.AiToneStyle
import com.example.ai.AiTranslationResult
import com.example.ai.LocalInferenceBackend
import com.example.data.AppLanguage
import com.example.data.ClipboardHistoryRepository
import com.example.data.KeyboardBackgroundType
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSoundStyle
import com.example.data.KeyboardThemeId
import com.example.data.OneHandedMode
import com.example.ime.SmartKeyboardService
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.robolectric.Robolectric

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Teclado Inteligente", appName)
  }

  @Test
  fun `smartKeyboardService always evaluates input view shown and creates view`() {
    val service = Robolectric.buildService(SmartKeyboardService::class.java).create().get()
    assertTrue(service.onEvaluateInputViewShown())
    assertNotNull(service.onCreateInputView())
  }

  @Test
  fun `repository persists app language and translation settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = KeyboardPreferencesRepository.getInstance(context)

    repo.setAppLanguage(AppLanguage.TH)
    repo.setTranslationTargetLanguage(AppLanguage.JA)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_TRANSLATION_ENABLED, false)

    assertEquals(AppLanguage.TH, repo.settings.value.appLanguage)
    assertEquals(AppLanguage.JA, repo.settings.value.translationTargetLanguage)
    assertFalse(repo.settings.value.translationEnabled)

    // Restore defaults for clean state
    repo.setAppLanguage(AppLanguage.PT_BR)
    repo.setTranslationTargetLanguage(AppLanguage.EN)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_TRANSLATION_ENABLED, true)
  }

  @Test
  fun `repository persists themes and custom background settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = KeyboardPreferencesRepository.getInstance(context)

    repo.setTheme(KeyboardThemeId.MIDNIGHT_COBALT)
    repo.setBackgroundMedia(KeyboardBackgroundType.IMAGE, "/tmp/test_bg.jpg")
    repo.setBackgroundDimAlpha(0.65f)

    assertEquals(KeyboardThemeId.MIDNIGHT_COBALT, repo.settings.value.themeId)
    assertEquals(KeyboardBackgroundType.IMAGE, repo.settings.value.backgroundType)
    assertEquals("/tmp/test_bg.jpg", repo.settings.value.backgroundMediaPath)
    assertEquals(0.65f, repo.settings.value.backgroundDimAlpha, 0.01f)

    repo.clearBackgroundMedia()
    assertEquals(KeyboardBackgroundType.NONE, repo.settings.value.backgroundType)
    assertNull(repo.settings.value.backgroundMediaPath)

    repo.setTheme(KeyboardThemeId.CARBON_PRO)
    repo.setBackgroundDimAlpha(0.45f)
  }

  @Test
  fun `repository persists offline ai provider and local model preferences`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = KeyboardPreferencesRepository.getInstance(context)

    repo.setAiProviderMode(AiProviderMode.LOCAL_OFFLINE)
    repo.setActiveLocalModelId("gemma3_1b_it")
    repo.setLocalInferenceBackend(LocalInferenceBackend.GPU)
    repo.setHfAccessToken("hf_test_token")

    assertEquals(AiProviderMode.LOCAL_OFFLINE, repo.settings.value.aiProviderMode)
    assertEquals("gemma3_1b_it", repo.settings.value.activeLocalModelId)
    assertEquals(LocalInferenceBackend.GPU, repo.settings.value.localInferenceBackend)
    assertEquals("hf_test_token", repo.settings.value.hfAccessToken)

    repo.setAiProviderMode(AiProviderMode.GEMINI_CLOUD)
    repo.setActiveLocalModelId("qwen3_0_6b")
    repo.setLocalInferenceBackend(LocalInferenceBackend.CPU)
    repo.setHfAccessToken("")
  }

  @Test
  fun `offline llm parser strips think tags and code fences`() {
    val rawCorrection = """
      <think>Analyzing Portuguese spelling</think>
      ```json
      {"correctedText": "Você já chegou?", "explanation": "Acentuação corrigida.", "hasChanges": true}
      ```
    """.trimIndent()
    val res = AiGrammarAssistant.parseCorrectionResponse(rawCorrection, "Voce ja chegou?")
    assertTrue(res is AiCorrectionResult.Success)
    val ok = res as AiCorrectionResult.Success
    assertEquals("Você já chegou?", ok.correctedText)
    assertTrue(ok.hasChanges)

    val plainTranslation = AiGrammarAssistant.parseTranslationResponse(
      raw = "<think>ok</think>\nGood morning!",
      original = "Bom dia!",
      targetLanguage = AppLanguage.EN,
    )
    assertTrue(plainTranslation is AiTranslationResult.Success)
    assertEquals("Good morning!", (plainTranslation as AiTranslationResult.Success).translatedText)
    assertFalse(AiGrammarAssistant.parseCorrectionResponse("   ", "oi") is AiCorrectionResult.Success)

    val toneJson = """
      <think>Rewriting tone</think>
      {"rewrittenText": "Prezados, poderiam confirmar o horário da reunião?"}
    """.trimIndent()
    val toneResult = AiGrammarAssistant.parseToneResponse(toneJson, "ei confirma a hora", AiToneStyle.FORMAL)
    assertTrue(toneResult is AiToneResult.Success)
    assertEquals(
      "Prezados, poderiam confirmar o horário da reunião?",
      (toneResult as AiToneResult.Success).rewrittenText,
    )
  }

  @Test
  fun `clipboard history persists, deduplicates, pins, and clears unpinned`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val clipboardRepo = ClipboardHistoryRepository.getInstance(context)
    clipboardRepo.clearAll()

    clipboardRepo.addClip("Chave PIX: teste@exemplo.com", timestampMillis = 100L)
    clipboardRepo.addClip("Segunda frase copiada", timestampMillis = 200L)
    clipboardRepo.addClip("Chave PIX: teste@exemplo.com", timestampMillis = 300L) // dedupes & moves up

    val entries = clipboardRepo.entries.value
    assertEquals(2, entries.size)
    assertEquals("Chave PIX: teste@exemplo.com", entries.first().text)

    val pixId = entries.first().id
    clipboardRepo.togglePin(pixId)
    assertTrue(clipboardRepo.entries.value.first().isPinned)

    clipboardRepo.clearUnpinned()
    assertEquals(1, clipboardRepo.entries.value.size)
    assertEquals("Chave PIX: teste@exemplo.com", clipboardRepo.entries.value.first().text)

    clipboardRepo.clearAll()
    assertEquals(0, clipboardRepo.entries.value.size)
  }

  @Test
  fun `repository persists clipboard, space cursor, tone rewrite, sound style, and one handed settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = KeyboardPreferencesRepository.getInstance(context)

    repo.setOneHandedMode(OneHandedMode.RIGHT)
    repo.setSoundStyle(KeyboardSoundStyle.MECHANICAL)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_CLIPBOARD_ENABLED, false)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_SPACE_CURSOR_CONTROL, false)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_AI_TONE_REWRITE, false)

    assertEquals(OneHandedMode.RIGHT, repo.settings.value.oneHandedMode)
    assertEquals(KeyboardSoundStyle.MECHANICAL, repo.settings.value.soundStyle)
    assertFalse(repo.settings.value.clipboardEnabled)
    assertFalse(repo.settings.value.spaceCursorControlEnabled)
    assertFalse(repo.settings.value.aiToneRewriteEnabled)

    repo.setOneHandedMode(OneHandedMode.OFF)
    repo.setSoundStyle(KeyboardSoundStyle.CLASSIC)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_CLIPBOARD_ENABLED, true)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_SPACE_CURSOR_CONTROL, true)
    repo.updateBoolean(KeyboardPreferencesRepository.KEY_AI_TONE_REWRITE, true)
  }
}
