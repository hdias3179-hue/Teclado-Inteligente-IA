package com.example.ime.nlp

import kotlin.math.abs
import kotlin.math.min

/**
 * Offline Brazilian Portuguese spell checker & word predictor.
 * Uses:
 * 1) Exact dictionary & learned-word lookup
 * 2) Direct missing-accent / typo table
 * 3) Accent-stripped exact match
 * 4) Damerau-Levenshtein fuzzy match weighted by Portuguese word frequency
 */
class PortugueseSpellChecker {

  fun isKnownWord(word: String, learnedWords: Map<String, Int> = emptyMap()): Boolean {
    val lower = word.lowercase()
    return PortugueseDictionary.exactLowerSet.contains(lower) || learnedWords.containsKey(lower)
  }

  /**
   * Returns an autocorrection for [rawWord] if confident, or null if the word is already valid
   * or no confident match exists. Preserves initial capitalization or ALL CAPS.
   */
  fun autoCorrect(rawWord: String, learnedWords: Map<String, Int> = emptyMap()): String? {
    if (rawWord.length < 2) return null
    val lower = rawWord.lowercase()

    // Already a valid Portuguese word or learned word -> keep as-is
    if (PortugueseDictionary.exactLowerSet.contains(lower) || learnedWords.containsKey(lower)) {
      return null
    }

    // 1. Direct typo / missing-accent table (skip shorthand abbreviations <= 3 chars unless clearly typo)
    val direct = PortugueseDictionary.directCorrections[lower]
    if (direct != null && direct != lower && !isChatAbbreviation(lower)) {
      return matchCasing(rawWord, direct)
    }

    // 2. Accent-stripped exact match (e.g. "situacao" -> "situação")
    val norm = PortugueseDictionary.stripAccents(lower)
    val accentMatches = PortugueseDictionary.normalizedToWords[norm]
    if (!accentMatches.isNullOrEmpty()) {
      val best = accentMatches.maxByOrNull { it.weight }?.word
      if (best != null && best.lowercase() != lower) {
        return matchCasing(rawWord, best)
      }
    }

    // 3. Fuzzy edit-distance match for genuine misspellings (length >= 3)
    if (lower.length >= 3) {
      val maxDist = if (lower.length <= 5) 1 else 2
      var bestCandidate: String? = null
      var bestScore = Double.NEGATIVE_INFINITY

      for (entry in PortugueseDictionary.words) {
        if (abs(entry.normalized.length - norm.length) > maxDist) continue
        // First char heuristic when word is short
        if (lower.length <= 4 && entry.normalized.firstOrNull() != norm.firstOrNull()) continue

        val dist = damerauLevenshtein(norm, entry.normalized, maxDist)
        if (dist <= maxDist) {
          val score = entry.weight.toDouble() - dist * 420.0
          if (score > bestScore) {
            bestScore = score
            bestCandidate = entry.word
          }
        }
      }

      if (bestCandidate != null && bestCandidate.lowercase() != lower) {
        return matchCasing(rawWord, bestCandidate)
      }
    }

    return null
  }

  /**
   * Generates up to 3 suggestions for the top bar while typing [currentWord],
   * or next-word predictions based on [previousWord] when [currentWord] is empty.
   */
  fun suggest(
    currentWord: String,
    previousWord: String?,
    learnedWords: Map<String, Int> = emptyMap(),
    allowSpellCorrection: Boolean = true,
  ): List<SuggestionItem> {
    if (currentWord.isBlank()) {
      val prevLower = previousWord?.lowercase()?.trimEnd(',', '.', '!', '?', ':', ';')
      val bigramList = if (prevLower != null) PortugueseDictionary.bigrams[prevLower] else null
      val defaults = bigramList ?: listOf("Olá", "Tudo bem", "Obrigado")
      return defaults.take(3).map { SuggestionItem(text = it, isCorrection = false) }
    }

    val lower = currentWord.lowercase()
    val norm = PortugueseDictionary.stripAccents(lower)
    val results = LinkedHashMap<String, SuggestionItem>()

    // 1. Check direct correction / shorthand expansion (show in bar even for vc/pq/tb!)
    if (allowSpellCorrection) {
      val direct = PortugueseDictionary.directCorrections[lower]
      if (direct != null && direct != lower) {
        val cased = matchCasing(currentWord, direct)
        results[cased.lowercase()] = SuggestionItem(text = cased, isCorrection = true)
      }
    }

    // 2. If user typed exact word, offer it first so they can confirm easily
    if (PortugueseDictionary.exactLowerSet.contains(lower) || learnedWords.containsKey(lower)) {
      results.putIfAbsent(lower, SuggestionItem(text = currentWord, isCorrection = false))
    }

    // 3. Learned user words matching prefix
    learnedWords.entries
      .filter { PortugueseDictionary.stripAccents(it.key).startsWith(norm) }
      .sortedByDescending { it.value }
      .take(2)
      .forEach { (word, _) ->
        val cased = matchCasing(currentWord, word)
        results.putIfAbsent(cased.lowercase(), SuggestionItem(text = cased, isCorrection = false))
      }

    // 4. Dictionary prefix completions
    PortugueseDictionary.words
      .asSequence()
      .filter { it.normalized.startsWith(norm) }
      .sortedByDescending { it.weight }
      .take(6)
      .forEach { entry ->
        val cased = matchCasing(currentWord, entry.word)
        results.putIfAbsent(
          cased.lowercase(),
          SuggestionItem(
            text = cased,
            isCorrection = allowSpellCorrection &&
              entry.normalized == norm &&
              entry.word.lowercase() != lower,
          )
        )
      }

    // 5. Fuzzy correction fallback if still fewer than 3 suggestions
    if (allowSpellCorrection && results.size < 3 && lower.length >= 3) {
      val correction = autoCorrect(currentWord, learnedWords)
      if (correction != null) {
        results.putIfAbsent(
          correction.lowercase(),
          SuggestionItem(text = correction, isCorrection = true)
        )
      }
    }

    return results.values.take(3)
  }

  private fun isChatAbbreviation(lower: String): Boolean =
    lower in setOf("vc", "vcs", "tb", "tbm", "pq", "cmg", "ctg", "obg", "blz", "vlw", "abs", "bjs", "msg", "hj", "fds")

  fun matchCasing(source: String, target: String): String {
    if (source.isEmpty() || target.isEmpty()) return target
    if (source.length > 1 && source.all { !it.isLetter() || it.isUpperCase() }) {
      return target.uppercase()
    }
    if (source.first().isUpperCase()) {
      return target.replaceFirstChar { it.uppercaseChar() }
    }
    return target
  }

  private fun damerauLevenshtein(a: String, b: String, maxAllowed: Int): Int {
    val n = a.length
    val m = b.length
    if (abs(n - m) > maxAllowed) return maxAllowed + 1

    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in 0..n) dp[i][0] = i
    for (j in 0..m) dp[0][j] = j

    for (i in 1..n) {
      var rowMin = Int.MAX_VALUE
      for (j in 1..m) {
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        var v = min(
          min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
          dp[i - 1][j - 1] + cost
        )
        if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
          v = min(v, dp[i - 2][j - 2] + cost)
        }
        dp[i][j] = v
        if (v < rowMin) rowMin = v
      }
      if (rowMin > maxAllowed) return maxAllowed + 1
    }
    return dp[n][m]
  }
}

data class SuggestionItem(
  val text: String,
  val isCorrection: Boolean,
)
