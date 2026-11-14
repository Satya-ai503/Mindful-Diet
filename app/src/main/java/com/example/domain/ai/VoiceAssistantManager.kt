package com.example.domain.ai

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

/**
 * Manages Omni Voice bidirectional speech interaction:
 * - Speech-to-Text (STT) via Android SpeechRecognizer (supporting English & Hindi)
 * - Text-to-Speech (TTS) via Gemini 3.1 Flash TTS (gemini-3.1-flash-tts-preview)
 *   with automatic high-reliability fallback to Android TextToSpeech.
 */
class VoiceAssistantManager(
    private val context: Context
) {
    companion object {
        private const val TAG = "VoiceAssistantManager"
        private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val SAMPLE_RATE_HZ = 24000
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsEngine: TextToSpeech? = null
    private var isTtsInitialized = false
    private val audioTrackLock = Any()
    private var activeAudioTrack: AudioTrack? = null
    private var activeSpeakJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private var onFinalTranscriptCallback: ((String) -> Unit)? = null

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        try {
            ttsEngine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isTtsInitialized = true
                    ttsEngine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                } else {
                    Log.w(TAG, "Android TextToSpeech initialization status: $status")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to initialize Android TTS: ${e.message}")
        }
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun isOmniVoiceReady(): Boolean {
        return OmniVoiceApiKeyManager.isAssistantEnabled(context)
    }

    fun getOmniVoiceMaskedKey(): String {
        return OmniVoiceApiKeyManager.getDisplayMaskedKey(context)
    }

    /**
     * Starts listening for voice input in English ("en-IN") or Hindi ("hi-IN").
     */
    fun startListening(
        languageCode: String,
        onFinalResult: (String) -> Unit
    ) {
        stopSpeaking()
        _voiceError.value = null
        _partialTranscript.value = ""
        onFinalTranscriptCallback = onFinalResult

        mainHandler.post {
            try {
                val appContext = context.applicationContext
                if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                    _isListening.value = false
                    _voiceError.value = if (languageCode == "hi") {
                        "इस डिवाइस पर वॉइस पहचान उपलब्ध नहीं है। कृपया नीचे अपना प्रश्न टाइप करें या सुझाव चुनें।"
                    } else {
                        "Voice recognition service is unavailable on this device. Please use the quick voice chips or type below."
                    }
                    return@post
                }

                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                }

                val recognizer = speechRecognizer
                if (recognizer == null) {
                    _isListening.value = false
                    _voiceError.value = if (languageCode == "hi") {
                        "इस डिवाइस पर वॉइस पहचान उपलब्ध नहीं है। कृपया नीचे अपना प्रश्न टाइप करें या सुझाव चुनें।"
                    } else {
                        "Voice recognition service is unavailable on this device. Please use the quick voice chips or type below."
                    }
                    return@post
                }

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _voiceError.value = null
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                        _audioLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _audioLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _audioLevel.value = 0f
                        val currentPartial = _partialTranscript.value.trim()
                        if (currentPartial.isNotBlank() && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                            _partialTranscript.value = ""
                            onFinalTranscriptCallback?.invoke(currentPartial)
                            return
                        }

                        val errMsg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> if (languageCode == "hi") "ऑडियो रिकॉर्डिंग में समस्या आई।" else "Audio recording error."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> if (languageCode == "hi") "माइक्रोफ़ोन अनुमति आवश्यक है।" else "Microphone permission is required."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> if (languageCode == "hi") "वॉइस सेवा अभी व्यस्त है। कृपया एक क्षण बाद पुनः प्रयास करें।" else "Voice recognizer is busy. Please tap the mic again in a moment."
                            SpeechRecognizer.ERROR_NO_MATCH -> if (languageCode == "hi") "आवाज़ स्पष्ट नहीं सुनाई दी। कृपया पुनः बोलें या नीचे दिए गए विकल्प चुनें।" else "Could not catch that clearly. Please tap the mic to speak again or tap a prompt."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> if (languageCode == "hi") "कोई आवाज़ नहीं मिली। फिर से प्रयास करें।" else "No speech detected. Tap the mic to try again."
                            else -> if (languageCode == "hi") "वॉइस इनपुट उपलब्ध नहीं हो सका। आप नीचे दिए गए प्रॉम्प्ट या टेक्स्ट का उपयोग कर सकते हैं।" else "Voice input unavailable on emulator/device. You can tap a voice prompt or type below."
                        }
                        _voiceError.value = errMsg
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _audioLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val bestMatch = matches?.firstOrNull()?.trim().orEmpty()
                        val finalQuery = bestMatch.ifBlank { _partialTranscript.value.trim() }
                        _partialTranscript.value = ""
                        if (finalQuery.isNotBlank()) {
                            onFinalTranscriptCallback?.invoke(finalQuery)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partialList = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val latest = partialList?.firstOrNull()?.trim().orEmpty()
                        if (latest.isNotBlank()) {
                            _partialTranscript.value = latest
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val localeTag = if (languageCode.lowercase() == "hi") "hi-IN" else "en-IN"
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }

                _isListening.value = true
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _isListening.value = false
                _voiceError.value = if (languageCode == "hi") {
                    "माइक्रोफ़ोन शुरू नहीं हो सका: ${e.localizedMessage ?: ""}"
                } else {
                    "Could not start microphone: ${e.localizedMessage ?: ""}"
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {}
            _isListening.value = false
            _audioLevel.value = 0f
        }
    }

    /**
     * Synthesizes and plays the Chef's response using Gemini 3.1 Flash TTS
     * (`gemini-3.1-flash-tts-preview`), falling back to Android TextToSpeech if needed.
     */
    fun speak(
        text: String,
        languageCode: String,
        scope: CoroutineScope
    ) {
        val cleanText = text.replace(Regex("[*#_`~]+"), "").trim()
        if (cleanText.isBlank()) return

        stopSpeaking()
        _isSpeaking.value = true

        activeSpeakJob = scope.launch {
            val playedViaGemini = try {
                synthesizeAndPlayGeminiTts(cleanText, languageCode)
            } catch (e: CancellationException) {
                _isSpeaking.value = false
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini 3.1 Flash TTS fallback to Android TTS: ${e.message}")
                false
            }

            if (!playedViaGemini && isActive) {
                speakWithAndroidTts(cleanText, languageCode)
            }
        }
    }

    private suspend fun synthesizeAndPlayGeminiTts(
        text: String,
        languageCode: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (!OmniVoiceApiKeyManager.isAssistantEnabled(context)) return@withContext false
        val omniVoiceKey = OmniVoiceApiKeyManager.getEffectiveApiKey(context)
        val apiKey = GeminiApiKeyManager.getEffectiveApiKey(context)
        if (apiKey.isBlank()) return@withContext false

        val url = URL("$GEMINI_BASE_URL/${GeminiConfigService.TTS_MODEL}:generateContent?key=$apiKey")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (omniVoiceKey.isNotBlank()) {
                setRequestProperty("X-Omni-Voice-Key", omniVoiceKey)
            }
        }

        try {
            val voiceName = if (languageCode.lowercase() == "hi") "Aoede" else "Kore"
            val requestJson = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", text))
                        )
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("responseModalities", JSONArray().put("AUDIO"))
                        put(
                            "speechConfig",
                            JSONObject().put(
                                "voiceConfig",
                                JSONObject().put(
                                    "prebuiltVoiceConfig",
                                    JSONObject().put("voiceName", voiceName)
                                )
                            )
                        )
                    }
                )
            }

            conn.outputStream.use { os ->
                os.write(requestJson.toString().toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.let { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                }.orEmpty()
                Log.w(TAG, "Gemini TTS HTTP $code fallback triggered: $errBody")
                return@withContext false
            }

            val responseBody = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val json = JSONObject(responseBody)
            val candidates = json.optJSONArray("candidates") ?: return@withContext false
            if (candidates.length() == 0) return@withContext false
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return@withContext false
            if (parts.length() == 0) return@withContext false

            val inlineData = parts.getJSONObject(0).optJSONObject("inlineData") ?: return@withContext false
            val base64Audio = inlineData.optString("data", "")
            if (base64Audio.isBlank()) return@withContext false

            val pcmBytes = Base64.decode(base64Audio, Base64.DEFAULT)
            if (pcmBytes.isEmpty()) return@withContext false

            playPcmAudio(pcmBytes)
        } finally {
            try {
                conn.disconnect()
            } catch (_: Exception) {}
        }
    }

    private suspend fun playPcmAudio(pcmBytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val hwMinBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (hwMinBuffer <= 0) {
            Log.w(TAG, "AudioTrack.getMinBufferSize returned invalid value: $hwMinBuffer")
            return@withContext false
        }
        val bufferSize = hwMinBuffer.coerceAtLeast(pcmBytes.size.coerceAtMost(32768))

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE_HZ)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            try {
                audioTrack.release()
            } catch (_: Exception) {}
            return@withContext false
        }

        synchronized(audioTrackLock) {
            activeAudioTrack = audioTrack
        }
        try {
            _isSpeaking.value = true
            audioTrack.play()
            var offset = 0
            val chunkSize = 4096
            while (offset < pcmBytes.size && isActive && _isSpeaking.value) {
                val toWrite = (pcmBytes.size - offset).coerceAtMost(chunkSize)
                val written = audioTrack.write(pcmBytes, offset, toWrite)
                if (written <= 0) break
                offset += written
            }
            if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                audioTrack.stop()
            }
            true
        } finally {
            synchronized(audioTrackLock) {
                if (activeAudioTrack === audioTrack) {
                    activeAudioTrack = null
                }
            }
            try {
                audioTrack.release()
            } catch (_: Exception) {}
            _isSpeaking.value = false
        }
    }

    private fun speakWithAndroidTts(text: String, languageCode: String) {
        mainHandler.post {
            val engine = ttsEngine
            if (engine != null && isTtsInitialized) {
                val targetLocale = if (languageCode.lowercase() == "hi") {
                    Locale.forLanguageTag("hi-IN")
                } else {
                    Locale.forLanguageTag("en-IN")
                }
                val langResult = engine.setLanguage(targetLocale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
                engine.setSpeechRate(0.96f)
                engine.setPitch(1.02f)
                val utteranceId = "omni_voice_${UUID.randomUUID()}"
                _isSpeaking.value = true
                val speakResult = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                if (speakResult == TextToSpeech.ERROR) {
                    _isSpeaking.value = false
                }
            } else {
                _isSpeaking.value = false
            }
        }
    }

    fun stopSpeaking() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        _isSpeaking.value = false
        synchronized(audioTrackLock) {
            try {
                val track = activeAudioTrack
                if (track != null && track.state == AudioTrack.STATE_INITIALIZED) {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.pause()
                    }
                    track.flush()
                }
            } catch (_: Exception) {}
        }

        mainHandler.post {
            try {
                ttsEngine?.stop()
            } catch (_: Exception) {}
        }
    }

    fun shutdown() {
        stopListening()
        stopSpeaking()
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {}
            try {
                ttsEngine?.shutdown()
                ttsEngine = null
            } catch (_: Exception) {}
        }
    }
}
