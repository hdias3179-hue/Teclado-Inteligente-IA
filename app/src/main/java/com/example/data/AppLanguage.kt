package com.example.data

enum class AppLanguage(
  val code: String,
  val nativeName: String,
  val portugueseName: String,
  val flag: String,
  val speechLocale: String,
) {
  PT_BR("pt-BR", "Português (Brasil)", "Português (Brasil)", "🇧🇷", "pt-BR"),
  EN("en", "English", "Inglês", "🇺🇸", "en-US"),
  ES("es", "Español", "Espanhol", "🇪🇸", "es-ES"),
  ZH("zh", "中文 (简体)", "Chinês", "🇨🇳", "zh-CN"),
  JA("ja", "日本語", "Japonês", "🇯🇵", "ja-JP"),
  KO("ko", "한국어", "Coreano", "🇰🇷", "ko-KR"),
  TR("tr", "Türkçe", "Turco", "🇹🇷", "tr-TR"),
  TH("th", "ไทย", "Tailandês", "🇹🇭", "th-TH"),
  FR("fr", "Français", "Francês", "🇫🇷", "fr-FR"),
  DE("de", "Deutsch", "Alemão", "🇩🇪", "de-DE"),
  IT("it", "Italiano", "Italiano", "🇮🇹", "it-IT"),
  AR("ar", "العربية", "Árabe", "🇸🇦", "ar-SA"),
  RU("ru", "Русский", "Russo", "🇷🇺", "ru-RU"),
  HI("hi", "हिन्दी", "Hindi", "🇮🇳", "hi-IN");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: PT_BR
  }
}
