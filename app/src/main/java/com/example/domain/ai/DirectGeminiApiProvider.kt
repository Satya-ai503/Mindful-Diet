package com.example.domain.ai

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Direct Google Gemini API Provider using Gemini API Key.
 * Serves as the high-availability fallback whenever Firebase AI Logic / App Check
 * attestation fails or is unconfigured.
 */
class DirectGeminiApiProvider(
    private val context: Context? = null
) : AiProvider {

    companion object {
        private const val TAG = "DirectGeminiApi"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    }

    override suspend fun proposeFoodFit(request: AiFoodFitRequest): Result<AiFoodFitProposal> {
        val apiKey = GeminiApiKeyManager.getEffectiveApiKey(context)
        if (apiKey.isBlank()) {
            return Result.failure(
                IllegalStateException("Gemini API key is not configured.")
            )
        }

        val prompt = buildString {
            appendLine("You are the AI food-fit assessment specialist for NutriBites.")
            appendLine("Analyze the following query submitted by the user:")
            appendLine("Food query: \"${request.query}\"")
            if (request.mealContext != null) {
                appendLine("Meal context: ${request.mealContext}")
            }
            request.profile?.let { p ->
                appendLine("User Profile Context:")
                appendLine("- Dietary Pattern: ${p.dietaryPattern}")
                appendLine("- Regional Preferences: ${p.regionalPreferences}")
                appendLine("- Declared Allergies: ${p.allergies}")
                appendLine("- Hard Exclusions: ${p.exclusions}")
                appendLine("- Goals: ${p.goals}")
            }
            appendLine("Return a single JSON object with the following fields:")
            appendLine("dishName (string), identifiedIngredients (array of strings), unknownOrUncertainIngredients (array of strings), intendedCategory (string: Breakfast, Main, Snack, Beverage, Dessert), ayurvedicDoshaTendency (string), culinaryNotes (string), proposedAdjustments (array of strings).")
        }

        return try {
            val responseText = executeWithFallback(prompt = prompt, isJson = true, apiKey = apiKey)
            AiJsonParsers.parseFoodFitJson(responseText, request.query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Direct Gemini Food-Fit call failed", e)
            Result.failure(e)
        }
    }

    override suspend fun proposeRecipes(
        promptContext: String,
        count: Int
    ): Result<List<AiRecipeProposal>> {
        val apiKey = GeminiApiKeyManager.getEffectiveApiKey(context)
        if (apiKey.isBlank()) {
            return Result.failure(
                IllegalStateException("Gemini API key is not configured.")
            )
        }

        val prompt = buildString {
            appendLine("You are an expert Indian culinary chef and nutritionist for NutriBites.")
            appendLine("Generate EXACTLY $count distinct, authentic Indian recipes matching EVERY user constraint below.")
            appendLine("Non-negotiable strict constraints:")
            appendLine("- Return EXACTLY $count different recipes in the \"recipes\" array.")
            appendLine("- STRICT DIETARY COMPLIANCE: Strictly obey the User Diet. For Vegetarian, Vegan, or Jain diets, NEVER include meat, chicken, mutton, lamb, fish, prawns, seafood, or eggs in any recipe name, description, or ingredient.")
            appendLine("- NEVER introduce declared allergens or forbidden ingredients.")
            appendLine("- Respect confirmed pantry ingredients and prefer confirmed cookware equipment, offering substitutions for any non-stocked items.")
            appendLine("- If previously shown recipes are listed to avoid, propose completely NEW and DIFFERENT recipes.")
            appendLine()
            appendLine(promptContext)
            appendLine()
            appendLine("Return a JSON object with a \"recipes\" array of $count items, where each recipe contains:")
            appendLine("name (string), description (string), prepTimeMinutes (int), cookTimeMinutes (int), servings (int), regionalCuisine (string), spiceLevel (string), cookware (array of strings), instructions (array of strings), suggestedSubstitutions (array of strings), ingredients (array of objects with name (string), quantity (number), unit (string)).")
        }

        return try {
            val responseText = executeWithFallback(prompt = prompt, isJson = true, apiKey = apiKey)
            AiJsonParsers.parseRecipesJson(responseText, count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Direct Gemini Recipe call failed", e)
            Result.failure(e)
        }
    }

    override suspend fun sendConversationalMessage(
        history: List<ChatMessage>,
        prompt: String,
        context: String
    ): Result<String> {
        val apiKey = GeminiApiKeyManager.getEffectiveApiKey(context = this.context)
        if (apiKey.isBlank()) {
            return Result.failure(
                IllegalStateException("Gemini API key is not configured.")
            )
        }

        val cleanedHistory = history
            .dropLastWhile { it.isFromUser && it.text.trim() == prompt.trim() }
            .takeLast(8)

        val chatPrompt = buildString {
            appendLine("System: You are the NutriBites Chef and Ayurvedic Nutritionist.")
            appendLine("CRITICAL RULE: Directly and specifically answer the User's latest question below.")
            appendLine("Provide concise, grounded, practical advice tailored to the user profile below:")
            appendLine(context)
            appendLine("Rules: Never make medical claims; focus on authentic Indian cooking methods, Ayurvedic digestive properties (Vata/Pitta/Kapha), nutrition balance, and compliant ingredient substitutions.")
            appendLine()
            appendLine("Recent Conversation:")
            cleanedHistory.forEach { msg ->
                val speaker = if (msg.isFromUser) "User" else "Mindful Chef"
                appendLine("$speaker: ${msg.text}")
            }
            appendLine("User: $prompt")
            appendLine("Mindful Chef:")
        }

        return try {
            val responseText = executeWithFallback(prompt = chatPrompt, isJson = false, apiKey = apiKey)
            if (responseText.isNotBlank()) {
                Result.success(responseText.trim())
            } else {
                Result.failure(Exception("Chef returned an empty response. Please try again."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Direct Gemini Chat call failed", e)
            Result.failure(e)
        }
    }

    override suspend fun estimateMealNutrition(mealName: String): Result<AiMealNutritionEstimate> {
        val apiKey = GeminiApiKeyManager.getEffectiveApiKey(context = this.context)
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Gemini API key is not configured."))
        }

        val prompt = buildString {
            appendLine("You are a clinical nutritionist and ICMR-NIN Indian food composition specialist for NutriBites.")
            appendLine("Estimate accurate nutritional values per 100g of the following prepared meal or food item:")
            appendLine("Meal/Dish: \"$mealName\"")
            appendLine("Return a single JSON object with:")
            appendLine("mealName (string), category (string: Grain, Dal/Pulse, Vegetable/Sabzi, Dairy, Breakfast, Snack, Beverage, Dessert, or Main), caloriesPer100g (number), proteinPer100g (number), carbsPer100g (number), fatPer100g (number), fiberPer100g (number), gramsPerDefaultUnit (number).")
        }

        return try {
            val responseText = executeWithFallback(prompt = prompt, isJson = true, apiKey = apiKey)
            AiJsonParsers.parseMealNutritionJson(responseText, mealName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Direct Gemini Meal Nutrition call failed", e)
            Result.failure(e)
        }
    }

    private suspend fun executeWithFallback(
        prompt: String,
        isJson: Boolean,
        apiKey: String
    ): String {
        val modelsToTry = listOf(
            GeminiConfigService.FALLBACK_MODEL,           // gemini-3.8-flash (fast default)
            "gemini-3.5-flash-lite",                      // gemini-3.5-flash-lite
            GeminiConfigService.PRIMARY_MODEL,            // gemini-4-argon
            GeminiConfigService.SECONDARY_FALLBACK_MODEL  // gemini-4-hydrogen
        )

        var lastException: Exception? = null
        for (model in modelsToTry) {
            try {
                if (com.example.BuildConfig.DEBUG) {
                    Log.d(TAG, "Attempting Direct Gemini call with model: $model")
                }
                return postGenerateContent(model = model, prompt = prompt, isJson = isJson, apiKey = apiKey)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Direct Gemini model $model failed: ${e.message}. Trying next fallback...")
                lastException = e
            }
        }
        throw lastException ?: Exception("All Gemini models failed.")
    }

    private suspend fun postGenerateContent(
        model: String,
        prompt: String,
        isJson: Boolean,
        apiKey: String
    ): String = withContext(Dispatchers.IO) {
        val urlString = "$BASE_URL/$model:generateContent?key=$apiKey"
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        try {
            val requestJson = JSONObject().apply {
                val contentsArray = JSONArray().apply {
                    val partsArray = JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    }
                    put(JSONObject().apply { put("parts", partsArray) })
                }
                put("contents", contentsArray)

                val genConfig = JSONObject().apply {
                    put("temperature", if (isJson) GeminiConfigService.STRUCTURED_TEMPERATURE.toDouble() else GeminiConfigService.CONVERSATIONAL_TEMPERATURE.toDouble())
                    if (isJson) {
                        put("responseMimeType", "application/json")
                    }
                }
                put("generationConfig", genConfig)
            }

            val requestBytes = requestJson.toString().toByteArray(Charsets.UTF_8)
            conn.outputStream.use { os ->
                os.write(requestBytes)
                os.flush()
            }

            val responseCode = conn.responseCode
            return@withContext if (responseCode in 200..299) {
                val responseBody = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                extractCandidateText(responseBody)
            } else {
                val errorBody = conn.errorStream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
                } ?: ""
                Log.e(TAG, "Direct Gemini API Error ($responseCode): $errorBody")
                val parsedMsg = try {
                    val errObj = JSONObject(errorBody).getJSONObject("error")
                    val msg = errObj.getString("message")
                    if (msg.contains("experiencing high demand", ignoreCase = true) || msg.contains("UNAVAILABLE", ignoreCase = true)) {
                        "The AI service is experiencing high demand. Please retry in a few moments."
                    } else {
                        msg
                    }
                } catch (_: Exception) {
                    "HTTP $responseCode: $errorBody"
                }
                throw Exception("Gemini API Error ($responseCode): $parsedMsg")
            }
        } finally {
            try {
                conn.disconnect()
            } catch (_: Exception) {}
        }
    }

    private fun extractCandidateText(jsonResponse: String): String {
        val json = JSONObject(jsonResponse)
        val candidates = json.optJSONArray("candidates")
            ?: throw Exception("No candidates returned from Gemini API.")
        if (candidates.length() == 0) {
            throw Exception("Gemini candidates list is empty.")
        }
        val first = candidates.getJSONObject(0)
        val content = first.optJSONObject("content")
            ?: throw Exception("Missing content in Gemini candidate.")
        val parts = content.optJSONArray("parts")
            ?: throw Exception("Missing parts in Gemini content.")
        if (parts.length() == 0) {
            throw Exception("Gemini content parts list is empty.")
        }
        return parts.getJSONObject(0).optString("text", "")
    }

    /**
     * Transcribes spoken WAV audio bytes using the direct Gemini REST API when a valid
     * REST API key (starting with "AIza") is configured.
     */
    suspend fun transcribeAudioWav(wavBytes: ByteArray, languageCode: String): String? = withContext(Dispatchers.IO) {
        if (wavBytes.size <= 44) return@withContext null
        val apiKey = GeminiApiKeyManager.getEffectiveApiKey(context)
        if (!apiKey.startsWith("AIza")) return@withContext null

        val langHint = if (languageCode.equals("hi", ignoreCase = true)) {
            "Hindi (Devanagari/Hinglish) or English"
        } else {
            "English or Hindi"
        }
        val promptText = "Listen carefully to this voice audio recording ($langHint). " +
            "Transcribe verbatim ONLY the words spoken by the human speaker as a natural sentence or question. " +
            "CRITICAL: Do NOT invent, guess, or substitute an unrelated question. " +
            "If there is only silence, background noise, or no recognizable speech, return ONLY the exact token: SILENT"

        val base64Audio = android.util.Base64.encodeToString(wavBytes, android.util.Base64.NO_WRAP)
        val modelsToTry = listOf(
            GeminiConfigService.FALLBACK_MODEL,
            "gemini-3.5-flash-lite",
            GeminiConfigService.PRIMARY_MODEL
        ).distinct()

        for (model in modelsToTry) {
            val url = URL("$BASE_URL/$model:generateContent?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val requestJson = JSONObject().apply {
                    val partsArray = JSONArray().apply {
                        put(
                            JSONObject().put(
                                "inlineData",
                                JSONObject()
                                    .put("mimeType", "audio/wav")
                                    .put("data", base64Audio)
                            )
                        )
                        put(JSONObject().put("text", promptText))
                    }
                    put("contents", JSONArray().put(JSONObject().put("parts", partsArray)))
                    put("generationConfig", JSONObject().put("temperature", 0.0))
                }

                conn.outputStream.use { os ->
                    os.write(requestJson.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                if (conn.responseCode in 200..299) {
                    val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                    val rawText = extractCandidateText(body).trim().trim('"').trim()
                    if (rawText.isBlank() ||
                        rawText.equals("SILENT", ignoreCase = true) ||
                        rawText.contains("SILENT", ignoreCase = true)
                    ) {
                        return@withContext null
                    }
                    return@withContext rawText
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Direct Gemini audio transcription failed on $model: ${e.message}")
            } finally {
                try {
                    conn.disconnect()
                } catch (_: Exception) {}
            }
        }
        null
    }
}
