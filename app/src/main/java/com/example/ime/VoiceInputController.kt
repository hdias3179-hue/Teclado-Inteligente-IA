package com.example.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.example.ime.nlp.AutoPunctuationEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface VoiceState {
  data object Idle : VoiceState
  data object NeedsPermission : VoiceState
  data class Listening(val partialText: String = "", val rmsLevel: Float = 0f) : VoiceState
  data class Error(val message: String) : VoiceState
}

/**
 * Manages real Android SpeechRecognizer voice dictation in Brazilian Portuguese (pt-BR),
 * applying automatic punctuation and grammar formatting on final transcription.
 */
class VoiceInputController(
  private val context: Context,
  private val punctuationEngine: AutoPunctuationEngine,
  private val onTranscriptReady: (String) -> Unit,
) {

  private val _voiceState = MutableStateFlow<VoiceState>(VoiceState.Idle)
  val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

  private var recognizer: SpeechRecognizer? = null
  private var autoPunctuateEnabled: Boolean = true
  private var applyGrammarEnabled: Boolean = true

  fun hasAudioPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED

  fun startListening(
    autoPunctuate: Boolean,
    applyGrammar: Boolean,
    languageTag: String = "pt-BR",
  ) {
    autoPunctuateEnabled = autoPunctuate
    applyGrammarEnabled = applyGrammar

    if (!hasAudioPermission()) {
      _voiceState.value = VoiceState.NeedsPermission
      return
    }

    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      _voiceState.value = VoiceState.Error("Reconhecimento de voz indisponível neste dispositivo.")
      return
    }

    stopAndDestroyRecognizer()

    val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
    recognizer = speechRecognizer

    speechRecognizer.setRecognitionListener(object : RecognitionListener {
      override fun onReadyForSpeech(params: Bundle?) {
        _voiceState.value = VoiceState.Listening(partialText = "", rmsLevel = 0.1f)
      }

      override fun onBeginningOfSpeech() {}

      override fun onRmsChanged(rmsdB: Float) {
        val current = _voiceState.value
        if (current is VoiceState.Listening) {
          val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
          _voiceState.value = current.copy(rmsLevel = normalized)
        }
      }

      override fun onBufferReceived(buffer: ByteArray?) {}

      override fun onEndOfSpeech() {}

      override fun onError(error: Int) {
        val msg = when (error) {
          SpeechRecognizer.ERROR_AUDIO -> "Erro ao capturar áudio."
          SpeechRecognizer.ERROR_NETWORK,
          SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sem conexão para reconhecimento de voz."
          SpeechRecognizer.ERROR_NO_MATCH -> "Não entendi. Tente falar novamente."
          SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Nenhuma fala detectada."
          SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissão de microfone necessária."
          else -> "Não foi possível reconhecer a fala."
        }
        _voiceState.value = if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
          VoiceState.NeedsPermission
        } else {
          VoiceState.Error(msg)
        }
        stopAndDestroyRecognizer()
      }

      override fun onResults(results: Bundle?) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val raw = matches?.firstOrNull().orEmpty()
        _voiceState.value = VoiceState.Idle
        stopAndDestroyRecognizer()
        if (raw.isNotBlank()) {
          val formatted = punctuationEngine.formatVoiceTranscription(
            rawText = raw,
            autoPunctuate = autoPunctuateEnabled,
            applyGrammar = applyGrammarEnabled,
          )
          onTranscriptReady(formatted)
        }
      }

      override fun onPartialResults(partialResults: Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val partial = matches?.firstOrNull().orEmpty()
        val current = _voiceState.value
        if (current is VoiceState.Listening && partial.isNotBlank()) {
          _voiceState.value = current.copy(partialText = partial)
        }
      }

      override fun onEvent(eventType: Int, params: Bundle?) {}
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
      putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, languageTag)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }

    _voiceState.value = VoiceState.Listening()
    speechRecognizer.startListening(intent)
  }

  fun stopListening() {
    recognizer?.stopListening()
  }

  fun cancelListening() {
    stopAndDestroyRecognizer()
    _voiceState.value = VoiceState.Idle
  }

  fun clearErrorOrPrompt() {
    _voiceState.value = VoiceState.Idle
  }

  fun destroy() {
    stopAndDestroyRecognizer()
  }

  private fun stopAndDestroyRecognizer() {
    try {
      recognizer?.cancel()
      recognizer?.destroy()
    } catch (_: Exception) {
    } finally {
      recognizer = null
    }
  }
}
