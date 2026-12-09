package com.example

import com.example.ai.AiCorrectionResult
import com.example.ai.AiGrammarAssistant
import com.example.ai.AiProviderMode
import com.example.ai.AiTranslationResult
import com.example.ai.AiToneStyle
import com.example.ai.LocalInferenceBackend
import com.example.ai.LocalLlmCatalog
import com.example.ai.LocalModelFamily
import com.example.data.AppLanguage
import com.example.data.KeyboardBackgroundType
import com.example.data.KeyboardSoundStyle
import com.example.data.KeyboardThemeId
import com.example.data.OneHandedMode
import com.example.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun allLanguagesHaveUniqueCodesAndValidStrings() {
    val codes = AppLanguage.entries.map { it.code }
    assertEquals(14, codes.size)
    assertEquals(codes.size, codes.toSet().size)

    val expectedCodes = setOf("pt-BR", "en", "es", "zh", "ja", "ko", "tr", "th", "fr", "de", "it", "ar", "ru", "hi")
    assertTrue(codes.toSet().containsAll(expectedCodes))

    AppLanguage.entries.forEach { lang ->
      assertEquals(lang, AppLanguage.fromCode(lang.code))
      val strings = stringsFor(lang)
      assertTrue(strings.appTitle.isNotBlank())
      assertTrue(strings.tabAiModels.isNotBlank())
      assertTrue(strings.aiDownloadBtn.isNotBlank())
      assertTrue(strings.translate.isNotBlank())
      assertTrue(strings.themesCatalogTitle.isNotBlank())
      assertTrue(strings.customBackgroundTitle.isNotBlank())
      assertTrue(strings.pickPhotoBtn.isNotBlank())
      assertTrue(strings.pickVideoBtn.isNotBlank())
      assertTrue(strings.imeTranslateBtn.isNotBlank())
      assertTrue(strings.imeApplyBtn.isNotBlank())
      assertTrue(strings.imeTranslatingTo(lang.nativeName).isNotBlank())
      assertTrue(strings.imeTranslatedTo(lang.nativeName).isNotBlank())
      assertTrue(strings.learnedWordsCount(5).contains("5"))
      assertTrue(strings.clipboardTitle.isNotBlank())
      assertTrue(strings.oneHandedTitle.isNotBlank())
      assertTrue(strings.toneFormal.isNotBlank())
      assertTrue(strings.toneFriendly.isNotBlank())
      assertTrue(strings.toneConcise.isNotBlank())
      assertTrue(strings.toneExpanded.isNotBlank())
      assertTrue(strings.imeToneBtn.isNotBlank())
    }
  }

  @Test
  fun multipleProfessionalThemesExistAndFallbackSafely() {
    assertEquals(6, KeyboardThemeId.entries.size)
    assertEquals(KeyboardThemeId.CARBON_PRO, KeyboardThemeId.fromKey("liquid_glass"))
    assertEquals(KeyboardThemeId.CARBON_PRO, KeyboardThemeId.fromKey("unknown_theme"))
    assertEquals(KeyboardThemeId.MIDNIGHT_COBALT, KeyboardThemeId.fromKey("midnight_cobalt"))
    assertEquals(KeyboardBackgroundType.IMAGE, KeyboardBackgroundType.fromKey("image"))
    assertEquals(KeyboardBackgroundType.VIDEO, KeyboardBackgroundType.fromKey("video"))
    assertEquals(KeyboardBackgroundType.NONE, KeyboardBackgroundType.fromKey("invalid"))
  }

  @Test
  fun localLlmCatalogContainsQwenAndGemmaWithValidUrls() {
    val models = LocalLlmCatalog.models
    assertEquals(4, models.size)
    assertEquals(models.size, models.map { it.id }.toSet().size)
    assertTrue(models.any { it.family == LocalModelFamily.QWEN })
    assertTrue(models.any { it.family == LocalModelFamily.GEMMA })
    models.forEach { spec ->
      assertTrue(spec.downloadUrl.startsWith("https://huggingface.co/litert-community/"))
      assertTrue(spec.fileName.endsWith(".litertlm"))
    }
    assertEquals(AiProviderMode.GEMINI_CLOUD, AiProviderMode.fromKey("invalid"))
    assertEquals(AiProviderMode.LOCAL_OFFLINE, AiProviderMode.fromKey("local_offline"))
    assertEquals(LocalInferenceBackend.GPU, LocalInferenceBackend.fromKey("gpu"))
    assertEquals(OneHandedMode.OFF, OneHandedMode.fromKey("invalid"))
    assertEquals(OneHandedMode.LEFT, OneHandedMode.fromKey("left"))
    assertEquals(OneHandedMode.RIGHT, OneHandedMode.fromKey("right"))
    assertEquals(4, AiToneStyle.entries.size)
    assertEquals(AiToneStyle.FORMAL, AiToneStyle.fromKey("formal"))
    assertEquals(AiToneStyle.FRIENDLY, AiToneStyle.fromKey("unknown"))
    assertEquals(5, KeyboardSoundStyle.entries.size)
    assertEquals(KeyboardSoundStyle.MECHANICAL, KeyboardSoundStyle.fromKey("mechanical"))
    assertEquals(KeyboardSoundStyle.CLASSIC, KeyboardSoundStyle.fromKey("invalid"))
  }
}
