package com.example.ime.nlp

/**
 * Contextual Brazilian Portuguese grammar analyzer.
 * Detects agreement, pronoun usage, impersonal verbs, spacing/orthography,
 * homophone confusion (mas/mais, mal/mau, há/a), and duplicated words.
 */
class PortugueseGrammarEngine {

  data class GrammarIssue(
    val originalPhrase: String,
    val replacementPhrase: String,
    val reason: String,
    val autoApplyOnSpace: Boolean,
  )

  private data class GrammarRule(
    val regex: Regex,
    val reason: String,
    val autoApplyOnSpace: Boolean,
    val transform: (MatchResult) -> String,
  )

  private val rules: List<GrammarRule> = listOf(
    // "a gente vamos/fomos/somos/estamos/queremos/podemos/temos" -> singular 3rd person
    GrammarRule(
      regex = Regex("\\b(a\\s+gente)\\s+(vamos|fomos|somos|estamos|queremos|podemos|temos|fazemos|sabemos)\\b", RegexOption.IGNORE_CASE),
      reason = "Concordância: \"a gente\" usa verbo no singular",
      autoApplyOnSpace = true,
    ) { m ->
      val subj = m.groupValues[1]
      val verb = when (m.groupValues[2].lowercase()) {
        "vamos" -> "vai"
        "fomos" -> "foi"
        "somos" -> "é"
        "estamos" -> "está"
        "queremos" -> "quer"
        "podemos" -> "pode"
        "temos" -> "tem"
        "fazemos" -> "faz"
        "sabemos" -> "sabe"
        else -> m.groupValues[2]
      }
      "$subj $verb"
    },

    // "agente vai/foi/está/pode/quer/tem" -> "a gente ..."
    GrammarRule(
      regex = Regex("\\bagente\\s+(vai|foi|está|esta|pode|quer|tem|faz|precisa|consegue|combina)\\b", RegexOption.IGNORE_CASE),
      reason = "Uso de \"a gente\" (locução pronominal)",
      autoApplyOnSpace = true,
    ) { m ->
      val prefix = if (m.value.first().isUpperCase()) "A gente" else "a gente"
      "$prefix ${m.groupValues[1]}"
    },

    // "para mim fazer/ver/ir/comer/falar/ajudar/mandar/saber/entender/comprar/pagar" -> "para eu ..."
    GrammarRule(
      regex = Regex("\\b(para|pra)\\s+mim\\s+(fazer|ver|ir|vir|comer|beber|falar|dizer|ajudar|mandar|enviar|saber|entender|comprar|pagar|usar|sair|voltar|trabalhar|estudar|dormir)\\b", RegexOption.IGNORE_CASE),
      reason = "Regência: antes de verbo no infinitivo, use \"eu\"",
      autoApplyOnSpace = true,
    ) { m ->
      "${m.groupValues[1]} eu ${m.groupValues[2]}"
    },

    // "fazem dois dias / anos / meses / horas / semanas" -> "faz ..."
    GrammarRule(
      regex = Regex("\\bfazem\\s+((?:\\d+|um|uma|dois|duas|três|tres|quatro|cinco|seis|sete|oito|nove|dez|muitos|vários|varios|alguns)\\s+(?:dias?|anos?|meses|semanas?|horas?|minutos?)|muito\\s+tempo)\\b", RegexOption.IGNORE_CASE),
      reason = "Verbo impessoal: indicando tempo decorrido, use \"faz\"",
      autoApplyOnSpace = true,
    ) { m ->
      val faz = if (m.value.first().isUpperCase()) "Faz" else "faz"
      "$faz ${m.groupValues[1]}"
    },

    // "houveram muitos/vários/problemas" -> "houve"
    GrammarRule(
      regex = Regex("\\bhouveram\\b", RegexOption.IGNORE_CASE),
      reason = "Verbo \"haver\" no sentido de existir é impessoal: \"houve\"",
      autoApplyOnSpace = true,
    ) { m ->
      if (m.value.first().isUpperCase()) "Houve" else "houve"
    },

    // Pleonasms: "mais melhor / mais pior / mais maior / mais menor"
    GrammarRule(
      regex = Regex("\\bmais\\s+(melhor|pior|maior|menor)\\b", RegexOption.IGNORE_CASE),
      reason = "Evite redundância: use apenas \"${'$'}1\"",
      autoApplyOnSpace = true,
    ) { m -> m.groupValues[1] },

    // "menas" -> "menos"
    GrammarRule(
      regex = Regex("\\bmenas\\b", RegexOption.IGNORE_CASE),
      reason = "Palavra invariável: o correto é \"menos\"",
      autoApplyOnSpace = true,
    ) { m -> if (m.value.first().isUpperCase()) "Menos" else "menos" },

    // "seje / esteje" -> "seja / esteja"
    GrammarRule(
      regex = Regex("\\b(seje|esteje)\\b", RegexOption.IGNORE_CASE),
      reason = "Conjugação correta no subjuntivo",
      autoApplyOnSpace = true,
    ) { m ->
      val fixed = if (m.value.lowercase() == "seje") "seja" else "esteja"
      if (m.value.first().isUpperCase()) fixed.replaceFirstChar { it.uppercaseChar() } else fixed
    },

    // "nada haver" / "tem haver" -> "nada a ver" / "tem a ver"
    GrammarRule(
      regex = Regex("\\b(nada|tudo|tem|não\\s+tem|nao\\s+tem)\\s+haver\\b", RegexOption.IGNORE_CASE),
      reason = "Expressão correta: \"a ver\" (relação)",
      autoApplyOnSpace = true,
    ) { m -> "${m.groupValues[1]} a ver" },

    // "as vezes" -> "às vezes"
    GrammarRule(
      regex = Regex("\\bas\\s+vezes\\b", RegexOption.IGNORE_CASE),
      reason = "Crase obrigatória em \"às vezes\"",
      autoApplyOnSpace = true,
    ) { m -> if (m.value.first().isUpperCase()) "Às vezes" else "às vezes" },

    // "à partir" -> "a partir"
    GrammarRule(
      regex = Regex("\\bà\\s+partir\\b", RegexOption.IGNORE_CASE),
      reason = "Não ocorre crase antes de verbo: \"a partir\"",
      autoApplyOnSpace = true,
    ) { m -> if (m.value.first().isUpperCase()) "A partir" else "a partir" },

    // "comserteza / conserteza / derrepente / porisso / encima"
    GrammarRule(
      regex = Regex("\\b(comserteza|conserteza|derrepente|porisso|encima|em\\s+baixo|de\\s+baixo)\\b", RegexOption.IGNORE_CASE),
      reason = "Grafia correta",
      autoApplyOnSpace = true,
    ) { m ->
      val fixed = when (m.value.lowercase().replace(Regex("\\s+"), " ")) {
        "comserteza", "conserteza" -> "com certeza"
        "derrepente" -> "de repente"
        "porisso" -> "por isso"
        "encima" -> "em cima"
        "em baixo" -> "embaixo"
        "de baixo" -> "debaixo"
        else -> m.value
      }
      if (m.value.first().isUpperCase()) fixed.replaceFirstChar { it.uppercaseChar() } else fixed
    },

    // "mal humor / mal caráter" -> "mau humor / mau caráter"
    GrammarRule(
      regex = Regex("\\bmal\\s+(humor|caráter|carater|cheiro|exemplo|jeito)\\b", RegexOption.IGNORE_CASE),
      reason = "Use \"mau\" (oposto de bom) antes de substantivo",
      autoApplyOnSpace = true,
    ) { m ->
      val mau = if (m.value.first().isUpperCase()) "Mau" else "mau"
      "$mau ${m.groupValues[1]}"
    },

    // "passando mau / tudo mau / dormi mau / fui mau" -> "... mal"
    GrammarRule(
      regex = Regex("\\b(tudo|passando|dormi|dormiu|fui|foi|estou|está|esta|se\\s+sentindo)\\s+mau\\b", RegexOption.IGNORE_CASE),
      reason = "Use \"mal\" (oposto de bem)",
      autoApplyOnSpace = true,
    ) { m -> "${m.groupValues[1]} mal" },

    // "mais" used clearly as adversative conjunction ("mais não", "mais eu", "mais ele", "mais você", "mais sim")
    GrammarRule(
      regex = Regex(",\\s*mais\\s+(não|nao|eu|ele|ela|você|voce|hoje|agora|sim|ainda|infelizmente)\\b", RegexOption.IGNORE_CASE),
      reason = "Oposição de ideias: use \"mas\" em vez de \"mais\"",
      autoApplyOnSpace = false,
    ) { m -> ", mas ${m.groupValues[1]}" },

    // Time elapsed "a dois dias / a muito tempo / a anos" -> "há ..."
    GrammarRule(
      regex = Regex("\\ba\\s+((?:dois|duas|três|tres|quatro|cinco|muitos|vários|varios|\\d+)\\s+(?:dias|anos|meses|semanas|horas)|muito\\s+tempo)\\b", RegexOption.IGNORE_CASE),
      reason = "Tempo passado: use \"há\" (verbo haver)",
      autoApplyOnSpace = false,
    ) { m ->
      val ha = if (m.value.first().isUpperCase()) "Há" else "há"
      "$ha ${m.groupValues[1]}"
    },

    // Duplicate consecutive word ("que que", "de de", "eu eu", "para para", "o o")
    GrammarRule(
      regex = Regex("\\b([\\p{L}]{2,})\\s+\\1\\b", RegexOption.IGNORE_CASE),
      reason = "Palavra repetida detectada",
      autoApplyOnSpace = false,
    ) { m -> m.groupValues[1] },
  )

  /**
   * Inspects the trailing window of [textBeforeCursor] and returns a [GrammarIssue]
   * if the phrase right before the cursor matches a Portuguese grammar rule.
   */
  fun analyzeTail(textBeforeCursor: String): GrammarIssue? {
    if (textBeforeCursor.length < 4) return null
    val window = textBeforeCursor.takeLast(90)
    val trimmed = window.trimEnd()
    if (trimmed.isEmpty()) return null

    // Find the match closest to the end of the text
    var bestIssue: GrammarIssue? = null
    var bestEnd = -1

    for (rule in rules) {
      val matches = rule.regex.findAll(trimmed).toList()
      val lastMatch = matches.lastOrNull() ?: continue
      // Only surface issues near the current typing position (at or right before end)
      if (trimmed.length - lastMatch.range.last - 1 <= 2) {
        val replacement = rule.transform(lastMatch)
        if (!replacement.equals(lastMatch.value, ignoreCase = false) && lastMatch.range.last >= bestEnd) {
          bestEnd = lastMatch.range.last
          val reasonText = rule.reason.replace("\$1", replacement)
          bestIssue = GrammarIssue(
            originalPhrase = lastMatch.value,
            replacementPhrase = replacement,
            reason = reasonText,
            autoApplyOnSpace = rule.autoApplyOnSpace,
          )
        }
      }
    }
    return bestIssue
  }

  /**
   * Applies all safe grammar corrections across a full utterance (used for voice dictation).
   */
  fun applyAllSafeRules(text: String): String {
    var result = text
    for (rule in rules) {
      if (rule.autoApplyOnSpace) {
        result = rule.regex.replace(result) { match -> rule.transform(match) }
      }
    }
    return result
  }
}
