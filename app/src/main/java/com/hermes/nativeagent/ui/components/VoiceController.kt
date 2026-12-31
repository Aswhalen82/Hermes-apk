package com.hermes.nativeagent.ui.components

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Lazy, fault-tolerant Voice controller.
 * Avoids initializing TextToSpeech synchronously on the first Compose frame and uses
 * applicationContext so missing/broken OEM speech engines cannot crash app launch.
 */
class VoiceController(context: Context) {

    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsInitializing = false
    @Volatile
    private var ttsReady = false
    private var pendingSpeakText: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var onSpeakDone: (() -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private fun ensureTts() {
        if (tts != null || ttsInitializing) return
        ttsInitializing = true
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                ttsInitializing = false
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    runCatching {
                        val idLocale = Locale("id", "ID")
                        val res = tts?.setLanguage(idLocale)
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts?.setLanguage(Locale.getDefault())
                        }
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _isSpeaking.value = true
                            }
                            override fun onDone(utteranceId: String?) {
                                _isSpeaking.value = false
                                val cb = onSpeakDone
                                onSpeakDone = null
                                if (cb != null) mainHandler.post { cb() }
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _isSpeaking.value = false
                                val cb = onSpeakDone
                                onSpeakDone = null
                                if (cb != null) mainHandler.post { cb() }
                            }
                        })
                    }
                    val queued = pendingSpeakText
                    pendingSpeakText = null
                    if (!queued.isNullOrBlank()) {
                        mainHandler.post { dispatchSpeak(queued) }
                    }
                } else {
                    val cb = onSpeakDone
                    onSpeakDone = null
                    pendingSpeakText = null
                    if (cb != null) mainHandler.post { cb() }
                }
            }
        }.onFailure {
            ttsInitializing = false
            ttsReady = false
            tts = null
            val cb = onSpeakDone
            onSpeakDone = null
            pendingSpeakText = null
            if (cb != null) mainHandler.post { cb() }
        }
    }

    fun startListening(onResult: (String) -> Unit, onError: (String) -> Unit) {
        val available = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)
        if (!available) {
            onError("Pengenalan suara tidak tersedia di perangkat ini.")
            return
        }
        stopListening()
        val created = runCatching {
            SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { _isListening.value = true }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { _isListening.value = false }
                    override fun onError(error: Int) {
                        _isListening.value = false
                        onError("Gagal menangkap suara (kode $error).")
                    }
                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        if (text.isNotBlank()) onResult(text)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }.getOrElse {
            _isListening.value = false
            onError("Layanan suara tidak dapat dimulai.")
            return
        }
        recognizer = created
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { created.startListening(intent) }.onFailure {
            _isListening.value = false
            onError("Gagal memulai mikrofon.")
        }
    }

    fun stopListening() {
        runCatching { recognizer?.stopListening() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        _isListening.value = false
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        val clean = text
            .replace(Regex("```[\\s\\S]*?```"), " blok kode ")
            .replace(Regex("[*`#>]"), "")
            .take(1500)
        if (clean.isBlank()) {
            onSpeakDone = null
            onDone?.invoke()
            return
        }
        onSpeakDone = onDone
        if (!ttsReady) {
            pendingSpeakText = clean
            ensureTts()
            if (!ttsInitializing && !ttsReady) {
                pendingSpeakText = null
                onSpeakDone = null
                onDone?.invoke()
            }
            return
        }
        dispatchSpeak(clean)
    }

    private fun dispatchSpeak(clean: String) {
        _isSpeaking.value = true
        val ok = runCatching {
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "hermes_tts_${System.currentTimeMillis()}")
        }.getOrNull()
        if (ok == null || ok == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            val cb = onSpeakDone
            onSpeakDone = null
            if (cb != null) mainHandler.post { cb() }
        }
    }

    fun stopSpeaking() {
        pendingSpeakText = null
        onSpeakDone = null
        _isSpeaking.value = false
        runCatching { tts?.stop() }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
        ttsInitializing = false
    }
}
