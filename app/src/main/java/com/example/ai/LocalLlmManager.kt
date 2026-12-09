package com.example.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val TAG = "LocalLlmManager"
private const val MODELS_DIR = "local_llm"
private const val CACHE_DIR = "litert_cache"

sealed interface ModelDownloadState {
  data object NotDownloaded : ModelDownloadState
  data class Downloading(
    val bytesRead: Long,
    val totalBytes: Long,
  ) : ModelDownloadState {
    val progress: Float
      get() = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
  }
  data class Downloaded(
    val filePath: String,
    val sizeBytes: Long,
  ) : ModelDownloadState
  data class Error(
    val message: String,
    val needsHfToken: Boolean = false,
  ) : ModelDownloadState
}

data class CustomImportedModelInfo(
  val displayName: String,
  val filePath: String,
  val sizeBytes: Long,
)

data class LocalLlmRuntimeState(
  val modelStates: Map<String, ModelDownloadState> = emptyMap(),
  val customModel: CustomImportedModelInfo? = null,
  val loadedModelPath: String? = null,
  val isEngineLoading: Boolean = false,
  val lastEngineError: String? = null,
)

/**
 * Application-scoped manager handling Qwen & Gemma .litertlm model downloads, local file imports,
 * and single-threaded LiteRT-LM on-device inference shared cleanly across companion UI and IME.
 */
class LocalLlmManager private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val modelsDir = File(appContext.filesDir, MODELS_DIR).apply { mkdirs() }
  private val cacheDir = File(appContext.cacheDir, CACHE_DIR).apply { mkdirs() }

  private val engineExecutor = Executors.newSingleThreadExecutor()
  private val engineDispatcher = engineExecutor.asCoroutineDispatcher()
  private val engineMutex = Mutex()
  private var engine: Engine? = null
  private var loadedPath: String? = null
  private var loadedBackend: LocalInferenceBackend? = null

  private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val downloadJobs = ConcurrentHashMap<String, Job>()
  private val activeCalls = ConcurrentHashMap<String, Call>()

  private val httpClient = OkHttpClient.Builder()
    .followRedirects(true)
    .followSslRedirects(true)
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .build()

  private val _state = MutableStateFlow(scanDiskState())
  val state: StateFlow<LocalLlmRuntimeState> = _state.asStateFlow()

  private fun scanDiskState(): LocalLlmRuntimeState {
    val states = LocalLlmCatalog.models.associate { spec ->
      val file = File(modelsDir, spec.fileName)
      val state = if (file.exists() && file.length() >= LocalLlmCatalog.MIN_VALID_MODEL_BYTES) {
        ModelDownloadState.Downloaded(file.absolutePath, file.length())
      } else {
        ModelDownloadState.NotDownloaded
      }
      spec.id to state
    }

    val customFile = modelsDir.listFiles()
      ?.firstOrNull { it.name.startsWith("custom_") && it.name.endsWith(".litertlm") && it.length() >= LocalLlmCatalog.MIN_VALID_MODEL_BYTES }

    val customInfo = customFile?.let {
      CustomImportedModelInfo(
        displayName = it.name.removePrefix("custom_").removeSuffix(".litertlm"),
        filePath = it.absolutePath,
        sizeBytes = it.length(),
      )
    }

    return LocalLlmRuntimeState(
      modelStates = states,
      customModel = customInfo,
      loadedModelPath = loadedPath,
    )
  }

  fun refreshDiskState() {
    val scanned = scanDiskState()
    _state.update { current ->
      val mergedStates = scanned.modelStates.mapValues { (id, diskState) ->
        val existing = current.modelStates[id]
        if (existing is ModelDownloadState.Downloading) existing else diskState
      }
      current.copy(
        modelStates = mergedStates,
        customModel = scanned.customModel,
        loadedModelPath = loadedPath,
      )
    }
  }

  fun resolveModelPath(modelId: String?): String? {
    if (modelId == LocalLlmCatalog.CUSTOM_IMPORTED_ID) {
      return _state.value.customModel?.filePath?.takeIf { File(it).exists() }
    }
    val spec = LocalLlmCatalog.findById(modelId) ?: return null
    val state = _state.value.modelStates[spec.id]
    if (state is ModelDownloadState.Downloaded && File(state.filePath).exists()) {
      return state.filePath
    }
    val file = File(modelsDir, spec.fileName)
    return file.absolutePath.takeIf { file.exists() && file.length() >= LocalLlmCatalog.MIN_VALID_MODEL_BYTES }
  }

  fun anyDownloadedModelId(): String? {
    val current = _state.value
    LocalLlmCatalog.models.firstOrNull { current.modelStates[it.id] is ModelDownloadState.Downloaded }?.let {
      return it.id
    }
    if (current.customModel != null) return LocalLlmCatalog.CUSTOM_IMPORTED_ID
    return null
  }

  fun startDownload(spec: LocalLlmSpec, hfToken: String) {
    if (downloadJobs[spec.id]?.isActive == true) return

    val job = managerScope.launch {
      val targetFile = File(modelsDir, spec.fileName)
      val tmpFile = File(modelsDir, "${spec.fileName}.tmp")
      tmpFile.delete()

      _state.update { current ->
        current.copy(
          modelStates = current.modelStates + (spec.id to ModelDownloadState.Downloading(0L, spec.approxSizeMb * 1024L * 1024L))
        )
      }

      try {
        val requestBuilder = Request.Builder()
          .url(spec.downloadUrl)
          .header("User-Agent", "TecladoInteligente-Android/1.0")
        val cleanToken = hfToken.trim()
        if (cleanToken.isNotEmpty()) {
          requestBuilder.header("Authorization", "Bearer $cleanToken")
        }

        val call = httpClient.newCall(requestBuilder.build())
        activeCalls[spec.id] = call

        call.execute().use { response ->
          if (!response.isSuccessful) {
            val code = response.code
            val needsAuth = code == 401 || code == 403
            val msg = when {
              needsAuth && spec.family == LocalModelFamily.GEMMA ->
                "Acesso protegido ($code). Aceite a licença Gemma no HuggingFace e cole seu token de leitura, ou importe o arquivo .litertlm."
              needsAuth -> "Acesso negado ($code). Verifique seu token de leitura."
              else -> "Falha no download (HTTP $code)."
            }
            _state.update {
              it.copy(modelStates = it.modelStates + (spec.id to ModelDownloadState.Error(msg, needsAuth)))
            }
            tmpFile.delete()
            return@launch
          }

          val body = response.body ?: run {
            _state.update {
              it.copy(modelStates = it.modelStates + (spec.id to ModelDownloadState.Error("Resposta vazia do servidor.")))
            }
            return@launch
          }

          val contentLength = body.contentLength()
          val expectedTotal = if (contentLength > 0L) contentLength else spec.approxSizeMb * 1024L * 1024L
          var bytesReadTotal = 0L
          var lastUiUpdateMs = 0L

          body.byteStream().use { input ->
            FileOutputStream(tmpFile).use { output ->
              val buffer = ByteArray(64 * 1024)
              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                bytesReadTotal += read
                val now = System.currentTimeMillis()
                if (now - lastUiUpdateMs >= 180L) {
                  lastUiUpdateMs = now
                  _state.update {
                    it.copy(
                      modelStates = it.modelStates + (spec.id to ModelDownloadState.Downloading(bytesReadTotal, expectedTotal))
                    )
                  }
                }
              }
              output.flush()
            }
          }

          if (contentLength > 0L && bytesReadTotal < contentLength) {
            tmpFile.delete()
            _state.update {
              it.copy(modelStates = it.modelStates + (spec.id to ModelDownloadState.Error("Download incompleto. Tente novamente.")))
            }
            return@launch
          }

          if (tmpFile.length() < LocalLlmCatalog.MIN_VALID_MODEL_BYTES) {
            tmpFile.delete()
            _state.update {
              it.copy(modelStates = it.modelStates + (spec.id to ModelDownloadState.Error("Arquivo inválido ou muito pequeno.")))
            }
            return@launch
          }

          if (targetFile.exists()) targetFile.delete()
          if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
          }

          _state.update {
            it.copy(
              modelStates = it.modelStates + (spec.id to ModelDownloadState.Downloaded(targetFile.absolutePath, targetFile.length()))
            )
          }
        }
      } catch (e: CancellationException) {
        tmpFile.delete()
        _state.update {
          it.copy(modelStates = it.modelStates + (spec.id to ModelDownloadState.NotDownloaded))
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error downloading ${spec.id}", e)
        tmpFile.delete()
        _state.update {
          it.copy(
            modelStates = it.modelStates + (
              spec.id to ModelDownloadState.Error(e.localizedMessage ?: "Erro de conexão durante o download.")
            )
          )
        }
      } finally {
        activeCalls.remove(spec.id)
        downloadJobs.remove(spec.id)
      }
    }

    downloadJobs[spec.id] = job
  }

  fun cancelDownload(modelId: String) {
    activeCalls[modelId]?.cancel()
    downloadJobs[modelId]?.cancel()
    LocalLlmCatalog.findById(modelId)?.let { spec ->
      File(modelsDir, "${spec.fileName}.tmp").delete()
    }
    _state.update {
      it.copy(modelStates = it.modelStates + (modelId to ModelDownloadState.NotDownloaded))
    }
  }

  suspend fun deleteModel(modelId: String) {
    cancelDownload(modelId)
    val pathToDelete = resolveModelPath(modelId)
    if (pathToDelete != null) {
      engineMutex.withLock {
        if (loadedPath == pathToDelete) {
          releaseEngineLocked()
        }
      }
      withContext(Dispatchers.IO) {
        if (modelId == LocalLlmCatalog.CUSTOM_IMPORTED_ID) {
          modelsDir.listFiles()?.filter { it.name.startsWith("custom_") }?.forEach { it.delete() }
        } else {
          File(pathToDelete).delete()
        }
      }
    }
    refreshDiskState()
  }

  suspend fun importModelFromUri(uri: Uri): Result<CustomImportedModelInfo> = withContext(Dispatchers.IO) {
    try {
      val displayName = resolveUriDisplayName(uri)
        ?.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        ?.takeIf { it.isNotBlank() }
        ?: "modelo_ia.litertlm"

      if (!displayName.lowercase().endsWith(".litertlm") && !displayName.lowercase().endsWith(".task")) {
        return@withContext Result.failure(IllegalArgumentException("Selecione um arquivo .litertlm válido (Qwen ou Gemma)."))
      }

      val cleanBaseName = displayName.removeSuffix(".litertlm").removeSuffix(".task")
      val outFile = File(modelsDir, "custom_${cleanBaseName}.litertlm")
      val tmpFile = File(modelsDir, "custom_import.tmp")
      tmpFile.delete()

      appContext.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(tmpFile).use { output ->
          val buffer = ByteArray(64 * 1024)
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
          }
          output.flush()
        }
      } ?: return@withContext Result.failure(IllegalStateException("Não foi possível abrir o arquivo selecionado."))

      if (tmpFile.length() < LocalLlmCatalog.MIN_VALID_MODEL_BYTES) {
        tmpFile.delete()
        return@withContext Result.failure(IllegalArgumentException("Arquivo muito pequeno para ser um modelo de IA."))
      }

      // Remove previous custom imports to save storage
      engineMutex.withLock {
        if (loadedPath?.contains("custom_") == true) {
          releaseEngineLocked()
        }
      }
      modelsDir.listFiles()?.filter { it.name.startsWith("custom_") }?.forEach { it.delete() }

      if (!tmpFile.renameTo(outFile)) {
        tmpFile.copyTo(outFile, overwrite = true)
        tmpFile.delete()
      }

      val info = CustomImportedModelInfo(
        displayName = cleanBaseName,
        filePath = outFile.absolutePath,
        sizeBytes = outFile.length(),
      )
      refreshDiskState()
      Result.success(info)
    } catch (e: Exception) {
      Log.e(TAG, "Failed to import local model file", e)
      Result.failure(e)
    }
  }

  private fun resolveUriDisplayName(uri: Uri): String? {
    appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) return cursor.getString(idx)
      }
    }
    return uri.lastPathSegment
  }

  suspend fun preloadModel(
    modelPath: String,
    preferredBackend: LocalInferenceBackend,
  ): Result<Unit> = withContext(engineDispatcher) {
    engineMutex.withLock {
      try {
        ensureEngineInitializedLocked(modelPath, preferredBackend)
        Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Failed to preload LiteRT-LM model", e)
        _state.update { it.copy(isEngineLoading = false, lastEngineError = e.localizedMessage) }
        Result.failure(e)
      }
    }
  }

  suspend fun generateSingleTurn(
    modelPath: String,
    preferredBackend: LocalInferenceBackend,
    systemInstruction: String,
    userPrompt: String,
  ): String = withContext(engineDispatcher) {
    engineMutex.withLock {
      ensureEngineInitializedLocked(modelPath, preferredBackend)
      val activeEngine = checkNotNull(engine)
      var conversation: Conversation? = null
      try {
        conversation = activeEngine.createConversation(
          ConversationConfig(
            systemInstruction = Contents.of(systemInstruction),
            samplerConfig = SamplerConfig(topK = 16, topP = 0.9, temperature = 0.25),
          )
        )
        val buffer = StringBuilder()
        conversation.sendMessageAsync(userPrompt).collect { chunk ->
          buffer.append(chunk.toString())
        }
        buffer.toString().trim()
      } finally {
        try {
          conversation?.close()
        } catch (e: Exception) {
          Log.w(TAG, "Error closing LiteRT-LM conversation", e)
        }
      }
    }
  }

  private fun ensureEngineInitializedLocked(
    modelPath: String,
    preferredBackend: LocalInferenceBackend,
  ) {
    val file = File(modelPath)
    require(file.exists() && file.length() >= LocalLlmCatalog.MIN_VALID_MODEL_BYTES) {
      "Arquivo do modelo não encontrado ou inválido."
    }

    if (engine != null && loadedPath == modelPath && loadedBackend == preferredBackend) {
      return
    }

    releaseEngineLocked()
    _state.update { it.copy(isEngineLoading = true, lastEngineError = null) }

    val tryBackend = if (preferredBackend == LocalInferenceBackend.GPU) Backend.GPU() else Backend.CPU()
    try {
      val config = EngineConfig(
        modelPath = modelPath,
        backend = tryBackend,
        cacheDir = cacheDir.absolutePath,
      )
      val created = Engine(config)
      created.initialize()
      engine = created
      loadedPath = modelPath
      loadedBackend = preferredBackend
      _state.update { it.copy(loadedModelPath = modelPath, isEngineLoading = false, lastEngineError = null) }
    } catch (e: Exception) {
      if (preferredBackend == LocalInferenceBackend.GPU) {
        Log.w(TAG, "GPU backend failed; retrying LiteRT-LM on CPU", e)
        val cpuConfig = EngineConfig(
          modelPath = modelPath,
          backend = Backend.CPU(),
          cacheDir = cacheDir.absolutePath,
        )
        val cpuEngine = Engine(cpuConfig)
        cpuEngine.initialize()
        engine = cpuEngine
        loadedPath = modelPath
        loadedBackend = LocalInferenceBackend.CPU
        _state.update { it.copy(loadedModelPath = modelPath, isEngineLoading = false, lastEngineError = null) }
      } else {
        _state.update { it.copy(isEngineLoading = false, lastEngineError = e.localizedMessage) }
        throw e
      }
    }
  }

  private fun releaseEngineLocked() {
    try {
      engine?.close()
    } catch (e: Exception) {
      Log.w(TAG, "Error closing LiteRT-LM engine", e)
    } finally {
      engine = null
      loadedPath = null
      loadedBackend = null
      _state.update { it.copy(loadedModelPath = null) }
    }
  }

  companion object {
    @Volatile
    private var INSTANCE: LocalLlmManager? = null

    fun getInstance(context: Context): LocalLlmManager {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: LocalLlmManager(context).also { INSTANCE = it }
      }
    }
  }
}
