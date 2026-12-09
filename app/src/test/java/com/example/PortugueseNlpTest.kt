package com.example

import com.example.ime.nlp.AutoPunctuationEngine
import com.example.ime.nlp.PortugueseGrammarEngine
import com.example.ime.nlp.PortugueseSpellChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortugueseNlpTest {

  private val spellChecker = PortugueseSpellChecker()
  private val grammarEngine = PortugueseGrammarEngine()
  private val punctuationEngine = AutoPunctuationEngine(grammarEngine)

  @Test
  fun `spellChecker restores Portuguese accents and preserves casing`() {
    assertEquals("você", spellChecker.autoCorrect("voce"))
    assertEquals("Você", spellChecker.autoCorrect("Voce"))
    assertEquals("não", spellChecker.autoCorrect("nao"))
    assertEquals("coração", spellChecker.autoCorrect("coracao"))
    assertEquals("obrigado", spellChecker.autoCorrect("obirgado"))
  }

  @Test
  fun `spellChecker provides next-word and prefix suggestions`() {
    val nextAfterBom = spellChecker.suggest(currentWord = "", previousWord = "bom")
    assertTrue(nextAfterBom.any { it.text == "dia" })

    val prefixVoc = spellChecker.suggest(currentWord = "voc", previousWord = null)
    assertTrue(prefixVoc.any { it.text == "você" })
  }

  @Test
  fun `grammarEngine detects Brazilian Portuguese grammar mistakes`() {
    val issueAgente = grammarEngine.analyzeTail("amanhã a gente vamos")
    assertNotNull(issueAgente)
    assertEquals("a gente vai", issueAgente?.replacementPhrase)

    val issueMim = grammarEngine.analyzeTail("manda para mim fazer")
    assertNotNull(issueMim)
    assertEquals("para eu fazer", issueMim?.replacementPhrase)

    val issueTempo = grammarEngine.analyzeTail("fazem dois dias")
    assertNotNull(issueTempo)
    assertEquals("faz dois dias", issueTempo?.replacementPhrase)
  }

  @Test
  fun `punctuationEngine detects questions, intro commas, and voice punctuation`() {
    assertEquals("?", punctuationEngine.suggestedSentenceEnding("Como você está"))
    assertEquals(".", punctuationEngine.suggestedSentenceEnding("Estou chegando agora"))
    assertTrue(punctuationEngine.shouldInsertCommaAfterPhrase("Bom dia"))

    val voiceQuestion = punctuationEngine.formatVoiceTranscription(
      rawText = "olá como você está",
      autoPunctuate = true,
      applyGrammar = true,
    )
    assertEquals("Olá, como você está?", voiceQuestion)

    val voiceCommands = punctuationEngine.formatVoiceTranscription(
      rawText = "bom dia vírgula a gente vamos sair hoje ponto",
      autoPunctuate = true,
      applyGrammar = true,
    )
    assertEquals("Bom dia, a gente vai sair hoje.", voiceCommands)
  }
}
