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

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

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

    internal fun destroyActiveRecognizer() {
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {}
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
    }

    internal fun extractTranscriptFromBundle(bundle: Bundle?): String {
        if (bundle == null) return ""
        val stableList = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?: bundle.getStringArrayList(RecognizerIntent.EXTRA_RESULTS)
        val unstableList = bundle.getStringArrayList("android.speech.extra.UNSTABLE_TEXT")
        val bestStable = stableList?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val bestUnstable = unstableList?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        return when {
            bestStable.isNotBlank() && bestUnstable.isNotBlank() && !bestStable.endsWith(bestUnstable, ignoreCase = true) ->
                "$bestStable $bestUnstable".trim()
            bestStable.isNotBlank() -> bestStable
            bestUnstable.isNotBlank() -> bestUnstable
            else -> ""
        }
    }

    fun buildSystemSpeechIntent(
        languageCode: String,
        useDeviceDefaultLocale: Boolean = false
    ): Intent {
        val isHindi = languageCode.equals("hi", ignoreCase = true)
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            if (!useDeviceDefaultLocale) {
                val localeTag = if (isHindi) {
                    "hi-IN"
                } else {
                    val defaultTag = Locale.getDefault().toLanguageTag()
                    if (defaultTag.startsWith("en", ignoreCase = true)) defaultTag else "en-IN"
                }
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            }
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isHindi) "माइंडफुल वॉइस एआई से अपना प्रश्न पूछें..." else "Speak your question for Mindful Voice AI..."
            )
        }
    }

    private fun hasCloudAudioTranscriptionCapability(): Boolean {
        val hasRestKey = GeminiApiKeyManager.getEffectiveApiKey(context).startsWith("AIza")
        val hasAppCheck = com.example.util.isAppCheckConfiguredForCloudAi(context)
        return hasRestKey || hasAppCheck
    }

    /**
     * Captures user speech when the user explicitly taps the microphone button.
     * 1. Uses Android SpeechRecognizer with Activity context, live UNSTABLE_TEXT + RESULTS_RECOGNITION
     *    extraction, and automatic default-locale retry.
     * 2. On physical devices where background RecognitionService binding fails and cloud App Check is
     *    unconfigured, seamlessly launches the native Android RecognizerIntent.ACTION_RECOGNIZE_SPEECH dialog.
     * 3. On emulators or cloud-configured devices, falls back to direct AudioRecord + Gemini multimodal WAV
     *    transcription (FirebaseAiLogicProvider + DirectGeminiApiProvider).
     */
    fun startOmniVoiceCapture(
        languageCode: String,
        scope: CoroutineScope,
        activityContext: Context? = null,
        onLaunchSystemRecognizer: ((Intent) -> Boolean)? = null,
        onFinalResult: (String) -> Unit
    ) {
        stopSpeaking()
        activeListenJob?.cancel()
        stopCaptureRequested = false
        _isTranscribing.value = false
        _voiceError.value = null
        _partialTranscript.value = ""
        onFinalTranscriptCallback = onFinalResult

        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPerm) {
            _isListening.value = false
            _audioLevel.value = 0f
            _voiceError.value = if (languageCode.equals("hi", ignoreCase = true)) {
                "माइक्रोफ़ोन अनुमति आवश्यक है।"
            } else {
                "Microphone permission is required."
            }
            return
        }

        startInAppSpeechRecognizer(
            languageCode = languageCode,
            scope = scope,
            activityContext = activityContext,
            useDeviceDefaultLocale = false,
            onLaunchSystemRecognizer = onLaunchSystemRecognizer,
            onFinalResult = onFinalResult
        )
    }

    internal fun startInAppSpeechRecognizer(
        languageCode: String,
        scope: CoroutineScope,
        activityContext: Context?,
        useDeviceDefaultLocale: Boolean,
        onLaunchSystemRecognizer: ((Intent) -> Boolean)?,
        onFinalResult: (String) -> Unit
    ) {
        mainHandler.post {
            destroyActiveRecognizer()
            val recognizerContext = activityContext ?: context.applicationContext ?: context
            if (!SpeechRecognizer.isRecognitionAvailable(recognizerContext)) {
                fallbackAfterSpeechRecognizerFailure(
                    error = SpeechRecognizer.ERROR_CLIENT,
                    elapsedMs = 0L,
                    languageCode = languageCode,
                    scope = scope,
                    onLaunchSystemRecognizer = onLaunchSystemRecognizer,
                    onFinalResult = onFinalResult
                )
                return@post
            }

            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(recognizerContext)
                speechRecognizer = recognizer
                if (recognizer == null) {
                    fallbackAfterSpeechRecognizerFailure(
                        error = SpeechRecognizer.ERROR_CLIENT,
                        elapsedMs = 0L,
                        languageCode = languageCode,
                        scope = scope,
                        onLaunchSystemRecognizer = onLaunchSystemRecognizer,
                        onFinalResult = onFinalResult
                    )
                    return@post
                }

                val listenStartedAtMs = System.currentTimeMillis()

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
                        if (currentPartial.isNotBlank()) {
                            destroyActiveRecognizer()
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                            onFinalTranscriptCallback?.invoke(currentPartial)
                            return
                        }

                        destroyActiveRecognizer()

                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _voiceError.value = if (languageCode.equals("hi", ignoreCase = true)) {
                                "माइक्रोफ़ोन अनुमति आवश्यक है।"
                            } else {
                                "Microphone permission is required."
                            }
                            return
                        }

                        if (stopCaptureRequested) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                            return
                        }

                        val elapsedMs = System.currentTimeMillis() - listenStartedAtMs
                        val isLocaleOrFastClientError = error == 12 || error == 13 ||
                            (error == SpeechRecognizer.ERROR_CLIENT && elapsedMs < 1000L)
                        if (!useDeviceDefaultLocale && isLocaleOrFastClientError) {
                            Log.w(TAG, "SpeechRecognizer error ($error) with explicit locale; retrying with device default locale.")
                            startInAppSpeechRecognizer(
                                languageCode = languageCode,
                                scope = scope,
                                activityContext = activityContext,
                                useDeviceDefaultLocale = true,
                                onLaunchSystemRecognizer = onLaunchSystemRecognizer,
                                onFinalResult = onFinalResult
                            )
                            return
                        }

                        fallbackAfterSpeechRecognizerFailure(
                            error = error,
                            elapsedMs = elapsedMs,
                            languageCode = languageCode,
                            scope = scope,
                            onLaunchSystemRecognizer = onLaunchSystemRecognizer,
                            onFinalResult = onFinalResult
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        val bestMatch = extractTranscriptFromBundle(results)
                        val currentPartial = _partialTranscript.value.trim()
                        val finalQuery = bestMatch.ifBlank { currentPartial }
                        destroyActiveRecognizer()

                        if (finalQuery.isNotBlank()) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                            onFinalTranscriptCallback?.invoke(finalQuery)
                        } else if (!stopCaptureRequested) {
                            fallbackAfterSpeechRecognizerFailure(
                                error = SpeechRecognizer.ERROR_NO_MATCH,
                                elapsedMs = System.currentTimeMillis() - listenStartedAtMs,
                                languageCode = languageCode,
                                scope = scope,
                                onLaunchSystemRecognizer = onLaunchSystemRecognizer,
                                onFinalResult = onFinalResult
                            )
                        } else {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val latest = extractTranscriptFromBundle(partialResults)
                        if (latest.isNotBlank()) {
                            _partialTranscript.value = latest
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = buildSystemSpeechIntent(
                    languageCode = languageCode,
                    useDeviceDefaultLocale = useDeviceDefaultLocale
                )
                _isListening.value = true
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.w(TAG, "SpeechRecognizer start failed (${e.message}), switching to fallback capture.")
                destroyActiveRecognizer()
                fallbackAfterSpeechRecognizerFailure(
                    error = SpeechRecognizer.ERROR_CLIENT,
                    elapsedMs = 0L,
                    languageCode = languageCode,
                    scope = scope,
                    onLaunchSystemRecognizer = onLaunchSystemRecognizer,
                    onFinalResult = onFinalResult
                )
            }
        }
    }

    internal fun fallbackAfterSpeechRecognizerFailure(
        error: Int,
        elapsedMs: Long,
        languageCode: String,
        scope: CoroutineScope,
        onLaunchSystemRecognizer: ((Intent) -> Boolean)?,
        onFinalResult: (String) -> Unit
    ) {
        val canUseCloudWav = hasCloudAudioTranscriptionCapability()

        // On standalone physical devices where App Check debug token is not injected and no custom
        // REST key is set, launch Android's native system speech recognizer sheet directly.
        if (!canUseCloudWav && onLaunchSystemRecognizer != null) {
            _isListening.value = false
            _audioLevel.value = 0f
            _partialTranscript.value = ""
            val launched = try {
                onLaunchSystemRecognizer(buildSystemSpeechIntent(languageCode, useDeviceDefaultLocale = true))
            } catch (_: Exception) {
                false
            }
            if (launched) {
                return
            }
        }

        if (!canUseCloudWav && elapsedMs > 1800L &&
            (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
        ) {
            _isListening.value = false
            _audioLevel.value = 0f
            _partialTranscript.value = ""
            _voiceError.value = if (languageCode.equals("hi", ignoreCase = true)) {
                "आवाज़ स्पष्ट सुनाई नहीं दी। कृपया माइक दबाकर स्पष्ट बोलें या नीचे अपना प्रश्न टाइप करें।"
            } else {
                "Could not hear or interpret speech clearly. Please tap the mic and speak clearly, or type your question below."
            }
            return
        }

        Log.w(TAG, "SpeechRecognizer error ($error); switching to direct AudioRecord + Gemini transcription.")
        launchDirectOmniVoiceCapture(languageCode, scope, onLaunchSystemRecognizer, onFinalResult)
    }

    internal fun launchDirectOmniVoiceCapture(
        languageCode: String,
        scope: CoroutineScope,
        onLaunchSystemRecognizer: ((Intent) -> Boolean)? = null,
        onFinalResult: (String) -> Unit
    ) {
        activeListenJob?.cancel()
        stopCaptureRequested = false
        activeListenJob = scope.launch {
            _isListening.value = true
            _isTranscribing.value = false
            _voiceError.value = null
            _partialTranscript.value = ""

            val recordedWav = recordMicrophoneWavWithWaveform()

            _isListening.value = false
            _audioLevel.value = 0f
            _partialTranscript.value = ""

            var transcribed: String? = null
            if (recordedWav != null) {
                _isTranscribing.value = true
                try {
                    transcribed = try {
                        kotlinx.coroutines.withTimeoutOrNull(25_000L) {
                            FirebaseAiLogicProvider().transcribeAudioWav(recordedWav, languageCode)
                                ?: DirectGeminiApiProvider(context).transcribeAudioWav(recordedWav, languageCode)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Gemini audio transcription failed: ${e.message}")
                        try {
                            DirectGeminiApiProvider(context).transcribeAudioWav(recordedWav, languageCode)
                        } catch (_: Exception) {
                            null
                        }
                    }
                } finally {
                    _isTranscribing.value = false
                }
            }

            val cleanTranscript = transcribed?.trim().orEmpty()
            if (cleanTranscript.isNotBlank()) {
                onFinalResult(cleanTranscript)
            } else {
                // Final fallback to native Android system voice popup if available
                val launchedSystemDialog = if (onLaunchSystemRecognizer != null && !stopCaptureRequested) {
                    try {
                        onLaunchSystemRecognizer(buildSystemSpeechIntent(languageCode, useDeviceDefaultLocale = true))
                    } catch (_: Exception) {
                        false
                    }
                } else {
                    false
                }
                if (!launchedSystemDialog) {
                    _voiceError.value = if (languageCode.equals("hi", ignoreCase = true)) {
                        "आवाज़ स्पष्ट सुनाई नहीं दी। कृपया माइक दबाकर स्पष्ट बोलें या नीचे अपना प्रश्न टाइप करें।"
                    } else {
                        "Could not hear or interpret speech clearly. Please tap the mic and speak clearly, or type your question below."
                    }
                }
            }
        }
    }

    private suspend fun recordMicrophoneWavWithWaveform(): ByteArray? = withContext(Dispatchers.IO) {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPerm) return@withContext null

        val pcmOutput = ByteArrayOutputStream()
        var maxAmplitude = 0
        var audioRecord: AudioRecord? = null

        try {
            val minBuf = AudioRecord.getMinBufferSize(
                RECORD_SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf > 0) {
                val rec = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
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
                    val fallbackRec = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        RECORD_SAMPLE_RATE_HZ,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf * 2
                    )
                    if (fallbackRec.state == AudioRecord.STATE_INITIALIZED) {
                        audioRecord = fallbackRec
                        fallbackRec.startRecording()
                    } else {
                        fallbackRec.release()
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "AudioRecord permission check: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "AudioRecord init fallback: ${e.message}")
        }

        val rec = audioRecord ?: return@withContext null

        try {
            val startTime = System.currentTimeMillis()
            val maxDurationMs = 8_500L
            val buffer = ShortArray(1024)
            var speechStartedAt = 0L
            var lastSpeechAt = 0L
            var step = 0
            var baselineNoiseFloor = 220.0

            while (isScopeActive && !stopCaptureRequested && (System.currentTimeMillis() - startTime) < maxDurationMs) {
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
                    val elapsed = now - startTime

                    // Calibrate ambient noise floor during the first 260ms while ignoring hardware mic-open pop
                    if (elapsed < 260L) {
                        baselineNoiseFloor = (baselineNoiseFloor * 0.7 + rms.coerceIn(120.0, 1100.0) * 0.3)
                    } else {
                        val speechThreshold = (baselineNoiseFloor * 1.75).coerceIn(320.0, 1600.0)
                        if (rms > speechThreshold) {
                            if (speechStartedAt == 0L) speechStartedAt = now
                            lastSpeechAt = now
                        } else if (speechStartedAt > 0L &&
                            (now - speechStartedAt) > 550L &&
                            (now - lastSpeechAt) > 1_250L
                        ) {
                            break
                        }
                    }
                    val liveLevel = (rms / 2500.0).toFloat().coerceIn(0.14f, 0.96f)
                    val pulse = 0.2f * abs(sin(step * 0.55f))
                    _audioLevel.value = (liveLevel + pulse).coerceIn(0.16f, 0.96f)
                } else {
                    _audioLevel.value = (0.2f + 0.35f * abs(sin(step * 0.55f))).coerceIn(0.16f, 0.75f)
                    delay(50)
                }
                step++
            }
        } finally {
            try {
                rec.stop()
            } catch (_: Exception) {}
            try {
                rec.release()
            } catch (_: Exception) {}
        }

        val rawPcm = pcmOutput.toByteArray()
        return@withContext if (rawPcm.isNotEmpty() && maxAmplitude > 35) {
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
            val capturedSoFar = _partialTranscript.value.trim()
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {}
            if (activeListenJob == null || activeListenJob?.isActive != true) {
                if (capturedSoFar.isNotBlank()) {
                    mainHandler.postDelayed({
                        val remainingPartial = _partialTranscript.value.trim()
                        if (remainingPartial.isNotBlank()) {
                            destroyActiveRecognizer()
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _partialTranscript.value = ""
                            onFinalTranscriptCallback?.invoke(remainingPartial)
                        } else {
                            _isListening.value = false
                            _audioLevel.value = 0f
                        }
                    }, 450L)
                } else {
                    _isListening.value = false
                    _audioLevel.value = 0f
                }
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

