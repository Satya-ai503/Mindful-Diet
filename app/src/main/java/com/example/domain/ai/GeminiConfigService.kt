package com.example.domain.ai

/**
 * Centralized configuration service for Google Gemini models used in Mindful Diet.
 * Ensures consistent model selection, fallback routing, and inference parameters.
 */
object GeminiConfigService {
    // Primary model: Gemini 4 Argon
    const val PRIMARY_MODEL = "gemini-4-argon"

    // Primary backup model: Gemini 3.8 Flash
    const val FALLBACK_MODEL = "gemini-3.8-flash"

    // Secondary backup model: Gemini 4 Hydrogen
    const val SECONDARY_FALLBACK_MODEL = "gemini-4-hydrogen"

    // Ordered backup model chain
    val BACKUP_MODELS: List<String> = listOf(FALLBACK_MODEL, SECONDARY_FALLBACK_MODEL)

    // Complete ordered model chain (Primary -> Backup 1 -> Backup 2)
    val MODEL_CHAIN: List<String> = listOf(PRIMARY_MODEL, FALLBACK_MODEL, SECONDARY_FALLBACK_MODEL)

    // Model for conversational culinary and Ayurvedic Q&A guidance
    const val CONVERSATIONAL_MODEL = "gemini-4-argon"

    // Model for Gemini Flash Text-to-Speech (TTS) audio synthesis
    const val TTS_MODEL = "gemini-3.1-flash-tts-preview"

    // Coroutine inference timeout window in milliseconds (30-60s per Firebase AI Logic contract)
    const val TIMEOUT_MILLIS = 60_000L

    // Structured output temperature (low for deterministic consistency)
    const val STRUCTURED_TEMPERATURE = 0.2f

    // Conversational temperature (balanced for helpful and engaging guidance)
    const val CONVERSATIONAL_TEMPERATURE = 0.7f
}

