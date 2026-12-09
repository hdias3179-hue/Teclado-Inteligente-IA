package com.example.ime.nlp

/**
 * Handles Portuguese auto-punctuation:
 * - Double-space to period (or question mark when sentence is interrogative)
 * - Smart comma suggestions/insertions after introductory words & vocatives
 * - Automatic question mark detection for Portuguese interrogatives
 * - Voice dictation punctuation & capitalization post-processing
 */
class AutoPunctuationEngine(
  private val grammarEngine: PortugueseGrammarEngine = PortugueseGrammarEngine(),
) {

  private val interrogativeStarters = listOf(
    "quem ", "o que ", "o quê ", "qual ", "quais ", "quando ", "onde ", "aonde ",
    "como ", "por que ", "por quê ", "quanto ", "quanta ", "quantos ", "quantas ",
    "cadê ", "será que ", "sera que ", "que horas ", "você sabe ", "voce sabe ",
    "você pode ", "voce pode ", "você quer ", "voce quer ", "você tem ", "voce tem ",
    "tudo bem", "como vai", "posso ", "podemos ", "tem como ", "dá pra ", "da pra "
  )

  private val commaIntroStarters = setOf(
    "oi", "olá", "bom dia", "boa tarde", "boa noite", "por favor",
    "obrigado", "obrigada", "então", "aliás", "porém", "contudo",
    "todavia", "entretanto", "infelizmente", "felizmente", "inclusive",
    "desculpa", "desculpe", "na verdade", "com certeza", "além disso", "ou seja"
  )

  fun isInterrogative(sentence: String): Boolean {
    val clean = sentence.trim().lowercase()
    if (clean.isEmpty()) return false
    if (clean.endsWith("?")) return true
    val afterComma = if (clean.contains(",")) clean.substringAfter(",").trim() else ""
    val clauses = if (afterComma.isNotEmpty()) listOf(clean, afterComma) else listOf(clean)
    if (clauses.any { c -> interrogativeStarters.any { c.startsWith(it) || c == it.trim() } }) return true
    if (clean.endsWith(" né") || clean.endsWith(" ne") || clean.endsWith(" certo") || clean.endsWith(" por quê") || clean.endsWith(" por que")) {
      return true
    }
    return false
  }

  /**
   * Determines the best terminal punctuation (`.` or `?`) for the current sentence before cursor.
   */
  fun suggestedSentenceEnding(textBeforeCursor: String): String {
    val currentSentence = extractCurrentSentence(textBeforeCursor)
    return if (isInterrogative(currentSentence)) "?" else "."
  }

  /**
   * Checks if the phrase right at the start of the current sentence is a PT-BR discourse
   * marker that should receive a comma (e.g. "Bom dia " -> "Bom dia, ").
   */
  fun shouldInsertCommaAfterPhrase(textBeforeCursor: String): Boolean {
    val sentence = extractCurrentSentence(textBeforeCursor)
    val clean = sentence.trim().lowercase()
    return commaIntroStarters.contains(clean) && !sentence.trimEnd().endsWith(",")
  }

  /**
   * Post-processes raw speech recognition text into properly punctuated, capitalized
   * Brazilian Portuguese text.
   */
  fun formatVoiceTranscription(
    rawText: String,
    autoPunctuate: Boolean,
    applyGrammar: Boolean = true,
  ): String {
    var text = rawText.trim()
    if (text.isEmpty()) return ""

    if (autoPunctuate) {
      // Convert spoken Portuguese punctuation commands
      text = text
        .replace(Regex("\\s*\\bponto de interrogação\\b", RegexOption.IGNORE_CASE), "?")
        .replace(Regex("\\s*\\binterrogação\\b", RegexOption.IGNORE_CASE), "?")
        .replace(Regex("\\s*\\bponto de exclamação\\b", RegexOption.IGNORE_CASE), "!")
        .replace(Regex("\\s*\\bexclamação\\b", RegexOption.IGNORE_CASE), "!")
        .replace(Regex("\\s*\\bponto final\\b", RegexOption.IGNORE_CASE), ".")
        .replace(Regex("\\s*\\bponto\\b", RegexOption.IGNORE_CASE), ".")
        .replace(Regex("\\s*\\bvírgula\\b", RegexOption.IGNORE_CASE), ",")
        .replace(Regex("\\s*\\bdois pontos\\b", RegexOption.IGNORE_CASE), ":")
        .replace(Regex("\\s*\\bponto e vírgula\\b", RegexOption.IGNORE_CASE), ";")
        .replace(Regex("\\s*\\bnova linha\\b", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("\\s*\\bpróxima linha\\b", RegexOption.IGNORE_CASE), "\n")
    }

    if (applyGrammar) {
      text = grammarEngine.applyAllSafeRules(text)
    }

    // Normalize spaces around punctuation
    text = text
      .replace(Regex("\\s+([,.!?;:])"), "$1")
      .replace(Regex("([,.!?;:])([^\\s\\n])"), "$1 $2")
      .replace(Regex(" {2,}"), " ")
      .trim()

    if (autoPunctuate) {
      // Insert introductory comma after greetings/connectors at start if followed by more words
      for (starter in commaIntroStarters) {
        val pattern = Regex("^($starter)\\s+(?!,)(.+)$", RegexOption.IGNORE_CASE)
        val match = pattern.find(text)
        if (match != null) {
          text = "${match.groupValues[1]}, ${match.groupValues[2]}"
          break
        }
      }

      // Capitalize start and after terminal punctuation
      text = capitalizeSentences(text)

      // Add terminal punctuation if none present
      val lastChar = text.lastOrNull()
      if (lastChar != null && lastChar !in setOf('.', '!', '?', ':', ';')) {
        val ending = if (isInterrogative(extractCurrentSentence(text))) "?" else "."
        text += ending
      }
    } else {
      text = text.replaceFirstChar { it.uppercaseChar() }
    }

    return text
  }

  fun capitalizeSentences(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    var capNext = true
    for (ch in input) {
      if (capNext && ch.isLetter()) {
        sb.append(ch.uppercaseChar())
        capNext = false
      } else {
        sb.append(ch)
        if (ch in charArrayOf('.', '!', '?', '\n')) {
          capNext = true
        } else if (!ch.isWhitespace()) {
          capNext = false
        }
      }
    }
    return sb.toString()
  }

  fun extractCurrentSentence(textBeforeCursor: String): String {
    val lastBreak = textBeforeCursor.lastIndexOfAny(charArrayOf('.', '!', '?', '\n'))
    return if (lastBreak >= 0) textBeforeCursor.substring(lastBreak + 1) else textBeforeCursor
  }
}
