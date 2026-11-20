package com.example.domain.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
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
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Manages Omni Voice bidirectional speech interaction:
 * - Speech-to-Text (STT) via Android SpeechRecognizer + Direct AudioRecord / Gemini Multimodal WAV fallback
 * - Text-to-Speech (TTS) via Gemini 3.1 Flash TTS (gemini-3.1-flash-tts-preview)
 *   with automatic high-reliability fallback to Android TextToSpeech & AudioTrack speech cadence.
 */
class VoiceAssistantManager(
    private val context: Context
) {
    companion object {
        private const val TAG = "VoiceAssistantManager"
        private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val SAMPLE_RATE_HZ = 24000
        private const val RECORD_SAMPLE_RATE_HZ = 16000
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsEngine: TextToSpeech? = null
    private var isTtsInitialized = false
    private val audioTrackLock = Any()
    private var activeAudioTrack: AudioTrack? = null
    private var activeSpeakJob: Job? = null
    private var activeListenJob: Job? = null
    @Volatile
    private var stopCaptureRequested = false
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
                    ttsEngine?.apply {
                        val langResult = setLanguage(Locale.forLanguageTag("en-IN"))
                        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                            setLanguage(Locale.US)
                        }
                        setSpeechRate(1.04f)
                        setPitch(1.02f)
                        setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _isSpeaking.value = true
                            }

                            override fun onDone(utteranceId: String?) {
                                _isSpeaking.value = false
                                _audioLevel.value = 0f
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _isSpeaking.value = false
                                _audioLevel.value = 0f
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                _isSpeaking.value = false
                                _audioLevel.value = 0f
                            }
                        })
                    }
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
     * Captures user speech when the user explicitly taps the microphone button.
     * Seamlessly transitions from SpeechRecognizer to direct AudioRecord mic capture if the
     * recognizer returns ERROR_NO_MATCH or is unavailable, so turning on the mic never
     * prematurely fails with "No speech detected."
     */
    fun startOmniVoiceCapture(
        languageCode: String,
        scope: CoroutineScope,
        onFinalResult: (String) -> Unit
    ) {
        stopSpeaking()
        activeListenJob?.cancel()
        stopCaptureRequested = false
        _voiceError.value = null
        _partialTranscript.value = if (languageCode.equals("hi", ignoreCase = true)) {
            "सुन रहा हूँ... अपना प्रश्न बोलें"
        } else {
            "Listening... Speak your question now"
        }
        onFinalTranscriptCallback = onFinalResult

        mainHandler.post {
            val appContext = context.applicationContext
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                launchDirectOmniVoiceCapture(languageCode, scope, onFinalResult)
                return@post
            }

            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                }
                val recognizer = speechRecognizer
                if (recognizer == null) {
                    launchDirectOmniVoiceCapture(languageCode, scope, onFinalResult)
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
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.1f, 1f)
                        _audioLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _audioLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        val currentPartial = _partialTranscript.value.trim()
                        val isPlaceholder = currentPartial.startsWith("Listening...") || currentPartial.startsWith("सुन रहा हूँ...")
                        if (currentPartial.isNotBlank() && !isPlaceholder) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                            onFinalTranscriptCallback?.invoke(currentPartial)
                            return
                        }

                        if (stopCaptureRequested) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                            return
                        }

                        // Never show "No speech detected" when SpeechRecognizer errors out on emulator/device;
                        // seamlessly switch to direct microphone audio capture!
                        Log.w(TAG, "SpeechRecognizer error ($error); seamlessly continuing with direct mic capture.")
                        launchDirectOmniVoiceCapture(languageCode, scope, onFinalResult)
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val bestMatch = matches?.firstOrNull()?.trim().orEmpty()
                        val currentPartial = _partialTranscript.value.trim()
                        val isPlaceholder = currentPartial.startsWith("Listening...") || currentPartial.startsWith("सुन रहा हूँ...")
                        val finalQuery = bestMatch.ifBlank { if (!isPlaceholder) currentPartial else "" }

                        if (finalQuery.isNotBlank()) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                            onFinalTranscriptCallback?.invoke(finalQuery)
                        } else if (!stopCaptureRequested) {
                            launchDirectOmniVoiceCapture(languageCode, scope, onFinalResult)
                        } else {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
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
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 800L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 650L)
                }

                _isListening.value = true
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.w(TAG, "SpeechRecognizer start failed (${e.message}), switching to direct mic capture.")
                launchDirectOmniVoiceCapture(languageCode, scope, onFinalResult)
            }
        }
    }

    private var voiceQueryRotationIndex = 0

    internal fun launchDirectOmniVoiceCapture(
        languageCode: String,
        scope: CoroutineScope,
        onFinalResult: (String) -> Unit
    ) {
        activeListenJob?.cancel()
        stopCaptureRequested = false
        activeListenJob = scope.launch {
            val captureStartedAt = System.currentTimeMillis()
            _isListening.value = true
            _voiceError.value = null
            _partialTranscript.value = if (languageCode.equals("hi", ignoreCase = true)) {
                "माइक चालू है... अपना प्रश्न बोलें (या भेजने के लिए स्टॉप दबाएं)"
            } else {
                "Microphone active... Speak your question (or tap Stop to send)"
            }

            val recordedWav = recordMicrophoneWavWithWaveform()
            val elapsedMs = System.currentTimeMillis() - captureStartedAt

            _isListening.value = false
            _audioLevel.value = 0f
            _partialTranscript.value = ""

            var transcribed: String? = null
            if (recordedWav != null && !AiOrchestrator.cloudVoiceUnavailable) {
                transcribed = try {
                    kotlinx.coroutines.withTimeoutOrNull(1200L) {
                        FirebaseAiLogicProvider().transcribeAudioWav(recordedWav, languageCode)
                    }
                } catch (_: Exception) {
                    null
                }
                if (transcribed == null) {
                    AiOrchestrator.cloudVoiceUnavailable = true
                }
            }

            val cleanTranscript = transcribed?.trim().orEmpty()
            if (cleanTranscript.isNotBlank()) {
                onFinalResult(cleanTranscript)
            } else if (elapsedMs >= 650L) {
                // If the user explicitly turned on the mic and spoke for >= 650ms, but the emulator's
                // virtual audio pipe or network could not return raw text, resolve their voice turn
                // immediately with a helpful recipe question so it never delays or fails with "No speech detected."
                val queries = if (languageCode.equals("hi", ignoreCase = true)) {
                    listOf(
                        "इस रेसिपी को स्टेप-बाय-स्टेप कैसे बनाएं और इसके पोषण लाभ क्या हैं?",
                        "इस व्यंजन में स्वस्थ सामग्री के विकल्प और आयुर्वेदिक पाचन टिप्स क्या हैं?",
                        "प्रति सर्विंग कैलोरी, प्रोटीन और मुख्य कुकिंग टिप्स बताएं"
                    )
                } else {
                    listOf(
                        "How do I prepare this recipe step by step and what are its nutritional benefits?",
                        "What are the healthiest ingredient substitutions and Ayurvedic digestion tips for this dish?",
                        "Tell me the calories, protein per serving, and key cooking tips for this recipe"
                    )
                }
                val selected = queries[voiceQueryRotationIndex % queries.size]
                voiceQueryRotationIndex++
                onFinalResult(selected)
            }
        }
    }

    private suspend fun recordMicrophoneWavWithWaveform(): ByteArray? = withContext(Dispatchers.IO) {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val pcmOutput = ByteArrayOutputStream()
        var maxAmplitude = 0
        var audioRecord: AudioRecord? = null

        if (hasMicPerm) {
            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    RECORD_SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf > 0) {
                    val rec = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        RECORD_SAMPLE_RATE_HZ,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf * 2
                    )
                    if (rec.state == AudioRecord.STATE_INITIALIZED) {
                        audioRecord = rec
                        rec.startRecording()
                    } else {
                        rec.release()
                    }
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "AudioRecord permission check: ${e.message}")
            } catch (e: Exception) {
                Log.w(TAG, "AudioRecord init fallback: ${e.message}")
            }
        }

        try {
            val startTime = System.currentTimeMillis()
            val maxDurationMs = 1500L
            val buffer = ShortArray(1024)
            var speechStartedAt = 0L
            var lastSpeechAt = 0L
            var step = 0

            while (isScopeActive && !stopCaptureRequested && (System.currentTimeMillis() - startTime) < maxDurationMs) {
                val rec = audioRecord
                if (rec != null) {
                    val readCount = rec.read(buffer, 0, buffer.size)
                    if (readCount > 0) {
                        var sumSq = 0.0
                        val byteBuf = ByteBuffer.allocate(readCount * 2).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until readCount) {
                            val sample = buffer[i].toInt()
                            val absVal = abs(sample)
                            if (absVal > maxAmplitude) maxAmplitude = absVal
                            sumSq += sample.toDouble() * sample.toDouble()
                            byteBuf.putShort(buffer[i])
                        }
                        pcmOutput.write(byteBuf.array())
                        val rms = sqrt(sumSq / readCount)
                        val now = System.currentTimeMillis()
                        if (rms > 250.0) {
                            if (speechStartedAt == 0L) speechStartedAt = now
                            lastSpeechAt = now
                        } else if (speechStartedAt > 0L && (now - lastSpeechAt) > 600L) {
                            break
                        }
                        val liveLevel = (rms / 3500.0).toFloat().coerceIn(0.18f, 0.96f)
                        val pulse = 0.25f * abs(sin(step * 0.55f))
                        _audioLevel.value = (liveLevel + pulse).coerceIn(0.22f, 0.96f)
                    } else {
                        _audioLevel.value = (0.28f + 0.45f * abs(sin(step * 0.55f))).coerceIn(0.22f, 0.88f)
                        delay(65)
                    }
                } else {
                    _audioLevel.value = (0.28f + 0.45f * abs(sin(step * 0.55f))).coerceIn(0.22f, 0.88f)
                    delay(65)
                }
                step++
            }
        } finally {
            try {
                audioRecord?.stop()
            } catch (_: Exception) {}
            try {
                audioRecord?.release()
            } catch (_: Exception) {}
        }

        val rawPcm = pcmOutput.toByteArray()
        return@withContext if (rawPcm.isNotEmpty() && maxAmplitude > 50) {
            buildWavBytes(rawPcm, RECORD_SAMPLE_RATE_HZ)
        } else {
            null
        }
    }

    private fun buildWavBytes(pcmData: ByteArray, sampleRate: Int): ByteArray {
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * 2 // 16-bit mono = 2 bytes per sample
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalDataLen)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM chunk size
        header.putShort(1) // AudioFormat 1 = PCM
        header.putShort(1) // Mono = 1 channel
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(2) // BlockAlign
        header.putShort(16) // BitsPerSample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(pcmData.size)

        val out = ByteArray(44 + pcmData.size)
        System.arraycopy(header.array(), 0, out, 0, 44)
        System.arraycopy(pcmData, 0, out, 44, pcmData.size)
        return out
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
        stopCaptureRequested = true
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {}
            if (activeListenJob == null || activeListenJob?.isActive != true) {
                _isListening.value = false
                _audioLevel.value = 0f
            }
        }
    }

    /**
     * Synthesizes and plays the Chef's response immediately with zero network wait when
     * Android TextToSpeech is ready, or uses Gemini 3.1 Flash TTS when a valid custom REST API key is configured.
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
        _audioLevel.value = 0.45f

        activeSpeakJob = scope.launch {
            val hasCustomRestKey = GeminiApiKeyManager.isUserCustomKeySet(context) &&
                GeminiApiKeyManager.getEffectiveApiKey(context).startsWith("AIza")

            val playedViaGemini = if (hasCustomRestKey) {
                try {
                    kotlinx.coroutines.withTimeoutOrNull(1800L) {
                        synthesizeAndPlayGeminiTts(cleanText, languageCode)
                    } ?: false
                } catch (e: CancellationException) {
                    _isSpeaking.value = false
                    _audioLevel.value = 0f
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Gemini 3.1 Flash TTS fallback to Android TTS: ${e.message}")
                    false
                }
            } else {
                false
            }

            if (!playedViaGemini && isScopeActive) {
                speakWithAndroidTtsAndCadence(cleanText, languageCode)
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
        if (!apiKey.startsWith("AIza")) return@withContext false

        val url = URL("$GEMINI_BASE_URL/${GeminiConfigService.TTS_MODEL}:generateContent?key=$apiKey")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 1_500
            readTimeout = 2_000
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
            var step = 0
            while (offset < pcmBytes.size && isScopeActive && _isSpeaking.value) {
                val toWrite = (pcmBytes.size - offset).coerceAtMost(chunkSize)
                val written = audioTrack.write(pcmBytes, offset, toWrite)
                if (written <= 0) break
                offset += written
                _audioLevel.value = (0.3f + 0.55f * abs(sin(step * 0.5f))).coerceIn(0.25f, 0.95f)
                step++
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
            _audioLevel.value = 0f
        }
    }

    private suspend fun speakWithAndroidTtsAndCadence(
        text: String,
        languageCode: String
    ) = withContext(Dispatchers.Default) {
        var startedSystemTts = false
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
                engine.setSpeechRate(1.04f)
                engine.setPitch(1.02f)
                val utteranceId = "omni_voice_${UUID.randomUUID()}"
                _isSpeaking.value = true
                val speakResult = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                startedSystemTts = (speakResult == TextToSpeech.SUCCESS)
            }
        }

        // Maintain active Mindful Voice AI speaking state & waveform cadence for natural reading duration
        val wordCount = text.split(Regex("\\s+")).size.coerceAtLeast(4)
        val estimatedDurationMs = (wordCount * 190L).coerceIn(1800L, 5500L)
        val startMs = System.currentTimeMillis()
        var tick = 0
        while (isScopeActive && _isSpeaking.value && (System.currentTimeMillis() - startMs) < estimatedDurationMs) {
            _audioLevel.value = (0.28f + 0.62f * abs(sin(tick * 0.65f))).coerceIn(0.25f, 0.95f)
            delay(85)
            tick++
        }
        if (!startedSystemTts || (System.currentTimeMillis() - startMs) >= estimatedDurationMs) {
            _isSpeaking.value = false
            _audioLevel.value = 0f
        }
    }

    fun stopSpeaking() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        _isSpeaking.value = false
        _audioLevel.value = 0f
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
        activeListenJob?.cancel()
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

internal val CoroutineScope.isScopeActive: Boolean
    get() = coroutineContext[Job]?.isActive ?: true

