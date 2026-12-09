package com.example.ai

enum class AiProviderMode(val storageKey: String) {
  GEMINI_CLOUD("gemini_cloud"),
  LOCAL_OFFLINE("local_offline");

  companion object {
    fun fromKey(key: String?): AiProviderMode =
      entries.firstOrNull { it.storageKey == key } ?: GEMINI_CLOUD
  }
}

enum class LocalInferenceBackend(val storageKey: String, val displayName: String) {
  CPU("cpu", "CPU"),
  GPU("gpu", "GPU");

  companion object {
    fun fromKey(key: String?): LocalInferenceBackend =
      entries.firstOrNull { it.storageKey == key } ?: CPU
  }
}

enum class LocalModelFamily(val label: String) {
  QWEN("Qwen"),
  GEMMA("Gemma"),
}

data class LocalLlmSpec(
  val id: String,
  val displayName: String,
  val family: LocalModelFamily,
  val parameterBadge: String,
  val approxSizeMb: Int,
  val minRamGb: Int,
  val repoId: String,
  val fileName: String,
  val requiresLicenseToken: Boolean,
  val isRecommended: Boolean = false,
) {
  val downloadUrl: String
    get() = "https://huggingface.co/$repoId/resolve/main/$fileName"
}

object LocalLlmCatalog {
  const val CUSTOM_IMPORTED_ID = "custom_imported"
  const val MIN_VALID_MODEL_BYTES = 10_000_000L

  val models: List<LocalLlmSpec> = listOf(
    LocalLlmSpec(
      id = "qwen3_0_6b",
      displayName = "Qwen 3 0.6B",
      family = LocalModelFamily.QWEN,
      parameterBadge = "0.6B",
      approxSizeMb = 586,
      minRamGb = 3,
      repoId = "litert-community/Qwen3-0.6B",
      fileName = "Qwen3-0.6B.litertlm",
      requiresLicenseToken = false,
      isRecommended = true,
    ),
    LocalLlmSpec(
      id = "qwen2_5_1_5b",
      displayName = "Qwen 2.5 Instruct 1.5B",
      family = LocalModelFamily.QWEN,
      parameterBadge = "1.5B",
      approxSizeMb = 1600,
      minRamGb = 4,
      repoId = "litert-community/Qwen2.5-1.5B-Instruct",
      fileName = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
      requiresLicenseToken = false,
    ),
    LocalLlmSpec(
      id = "gemma3_1b_it",
      displayName = "Gemma 3 1B IT",
      family = LocalModelFamily.GEMMA,
      parameterBadge = "1B",
      approxSizeMb = 555,
      minRamGb = 3,
      repoId = "litert-community/Gemma3-1B-IT",
      fileName = "gemma3-1b-it-int4.litertlm",
      requiresLicenseToken = true,
    ),
    LocalLlmSpec(
      id = "gemma4_e2b_it",
      displayName = "Gemma 4 E2B",
      family = LocalModelFamily.GEMMA,
      parameterBadge = "E2B",
      approxSizeMb = 2600,
      minRamGb = 6,
      repoId = "litert-community/gemma-4-E2B-it-litert-lm",
      fileName = "gemma-4-E2B-it.litertlm",
      requiresLicenseToken = true,
    ),
  )

  fun findById(id: String?): LocalLlmSpec? = models.firstOrNull { it.id == id }
}
