package com.example.domain.ai

/**
 * Centralized configuration service for Google Gemini models used in Mindful Diet.
 * Ensures consistent model selection, fallback routing, and inference parameters.
 */
object GeminiConfigService {
    // Primary model for comprehensive food understanding and recipe generation
    const val PRIMARY_MODEL = "gemini-3.8-flash"

    // Ultra-fast responsive fallback model when primary experiences latency or throttling
    const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

    // Model for conversational culinary and Ayurvedic Q&A guidance
    const val CONVERSATIONAL_MODEL = "gemini-3.8-flash"

    // Model for Gemini Flash Text-to-Speech (TTS) audio synthesis
    const val TTS_MODEL = "gemini-3.1-flash-tts-preview"

    // Coroutine inference timeout window in milliseconds (30-60s per Firebase AI Logic contract)
    const val TIMEOUT_MILLIS = 60_000L

    // Structured output temperature (low for deterministic consistency)
    const val STRUCTURED_TEMPERATURE = 0.2f

    // Conversational temperature (balanced for helpful and engaging guidance)
    const val CONVERSATIONAL_TEMPERATURE = 0.7f
}
