package com.example.domain.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseAiProvider"

class FirebaseAiLogicProvider : AiProvider {

    // 1. Food-Fit Assessment JSON Schema
    private val foodFitSchema = Schema.obj(
        properties = mapOf(
            "dishName" to Schema.string(description = "Standard name of the dish or food item"),
            "identifiedIngredients" to Schema.array(
                items = Schema.string(),
                description = "Key ingredients typically present in this dish"
            ),
            "unknownOrUncertainIngredients" to Schema.array(
                items = Schema.string(),
                description = "Ingredients that could not be determined with certainty or vary by preparation"
            ),
            "intendedCategory" to Schema.string(description = "Category: Breakfast, Main, Snack, Beverage, Dessert"),
            "ayurvedicDoshaTendency" to Schema.string(description = "Ayurvedic qualities (e.g. Vata-pacifying, Pitta-balancing, Kapha-increasing)"),
            "culinaryNotes" to Schema.string(description = "Cultural and preparation context of the dish"),
            "proposedAdjustments" to Schema.array(
                items = Schema.string(),
                description = "Mindful cooking adjustments or healthier modifications"
            )
        ),
        optionalProperties = listOf("unknownOrUncertainIngredients", "proposedAdjustments")
    )

    // 2. Recipe Generation JSON Schema
    private val ingredientItemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Standard culinary name of the ingredient"),
            "quantity" to Schema.double(description = "Numeric quantity of the ingredient"),
            "unit" to Schema.string(description = "Household or metric unit (e.g. g, cup, tbsp, tsp, piece, katori)")
        )
    )

    private val singleRecipeSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Authentic recipe title"),
            "description" to Schema.string(description = "Brief appetizing description of the dish"),
            "ingredients" to Schema.array(
                items = ingredientItemSchema,
                description = "List of ingredients required"
            ),
            "cookware" to Schema.array(
                items = Schema.string(),
                description = "Required cooking equipment (e.g., Kadhai, Pressure Cooker, Tawa, Pan)"
            ),
            "instructions" to Schema.array(
                items = Schema.string(),
                description = "Sequential step-by-step preparation and cooking instructions"
            ),
            "prepTimeMinutes" to Schema.integer(description = "Preparation time in minutes"),
            "cookTimeMinutes" to Schema.integer(description = "Cooking time in minutes"),
            "servings" to Schema.integer(description = "Number of servings produced"),
            "regionalCuisine" to Schema.string(description = "Regional Indian cuisine (e.g., North Indian, South Indian, Odia, Gujarati, Bengali, Maharashtrian)"),
            "spiceLevel" to Schema.string(description = "Spice level: Mild, Medium, or Spicy"),
            "suggestedSubstitutions" to Schema.array(
                items = Schema.string(),
                description = "Sensible culinary substitutions for missing pantry items"
            )
        ),
        optionalProperties = listOf("suggestedSubstitutions")
    )

    private val recipesListSchema = Schema.obj(
        properties = mapOf(
            "recipes" to Schema.array(
                items = singleRecipeSchema,
                description = "Up to 4 distinct authentic recipes"
            )
        )
    )

    // 3. Meal Nutrition Calculation JSON Schema
    private val mealNutritionSchema = Schema.obj(
        properties = mapOf(
            "mealName" to Schema.string(description = "Standard name of the meal or dish"),
            "category" to Schema.string(description = "Category: Grain, Dal/Pulse, Vegetable/Sabzi, Dairy, Breakfast, Snack, Beverage, Dessert, or Main"),
            "caloriesPer100g" to Schema.double(description = "Estimated calories (kcal) per 100g of prepared dish"),
            "proteinPer100g" to Schema.double(description = "Estimated protein (grams) per 100g of prepared dish"),
            "carbsPer100g" to Schema.double(description = "Estimated carbohydrates (grams) per 100g of prepared dish"),
            "fatPer100g" to Schema.double(description = "Estimated fat (grams) per 100g of prepared dish"),
            "fiberPer100g" to Schema.double(description = "Estimated dietary fiber (grams) per 100g of prepared dish"),
            "gramsPerDefaultUnit" to Schema.double(description = "Typical weight in grams of 1 standard serving/piece/katori of this item")
        )
    )

    // Supported default fast models (no Blaze billing required) + advanced fallbacks
    private val flashLiteModelName = "gemini-3.5-flash-lite"

    private fun buildStructuredModels(schema: Schema): List<Pair<String, suspend (String) -> String?>> {
        val cfg = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
        }
        return listOf(
            GeminiConfigService.FALLBACK_MODEL,           // gemini-3.8-flash (default)
            flashLiteModelName,                           // gemini-3.5-flash-lite (ultra fast)
            GeminiConfigService.PRIMARY_MODEL,            // gemini-4-argon
            GeminiConfigService.SECONDARY_FALLBACK_MODEL  // gemini-4-hydrogen
        ).distinct().map { modelName ->
            val call: suspend (String) -> String? = { prompt ->
                Firebase.ai.generativeModel(modelName = modelName, generationConfig = cfg)
                    .generateContent(prompt).text
            }
            modelName to call
        }
    }

    private val foodFitModels by lazy { buildStructuredModels(foodFitSchema) }
    private val recipeModels by lazy { buildStructuredModels(recipesListSchema) }
    private val mealNutritionModels by lazy { buildStructuredModels(mealNutritionSchema) }

    // Multimodal Audio Transcription Models
    private val transcriptionModelNames = listOf(
        GeminiConfigService.FALLBACK_MODEL,           // gemini-3.8-flash
        flashLiteModelName,                           // gemini-3.5-flash-lite
        GeminiConfigService.PRIMARY_MODEL,            // gemini-4-argon
        GeminiConfigService.SECONDARY_FALLBACK_MODEL  // gemini-4-hydrogen
    ).distinct()

    private val conversationalModelNames = listOf(
        GeminiConfigService.FALLBACK_MODEL,           // gemini-3.8-flash
        flashLiteModelName,                           // gemini-3.5-flash-lite
        GeminiConfigService.CONVERSATIONAL_MODEL,     // gemini-4-argon
        GeminiConfigService.SECONDARY_FALLBACK_MODEL  // gemini-4-hydrogen
    ).distinct()

    /**
     * Transcribes spoken WAV audio bytes captured by Mindful Voice using Firebase AI Logic multimodal input.
     * Strictly returns null if the audio is silent or contains no clear human speech.
     */
    suspend fun transcribeAudioWav(wavBytes: ByteArray, languageCode: String): String? {
        if (wavBytes.size <= 44) return null
        val langHint = if (languageCode.equals("hi", ignoreCase = true)) {
            "Hindi (Devanagari/Hinglish) or English"
        } else {
            "English or Hindi"
        }
        val promptText = "Listen carefully to this voice audio recording ($langHint). " +
            "Transcribe verbatim ONLY the words spoken by the human speaker as a natural sentence or question. " +
            "CRITICAL: Do NOT invent, guess, or substitute an unrelated question. " +
            "If there is only silence, background noise, or no recognizable speech, return ONLY the exact token: SILENT"

        val inputContent = content {
            inlineData(wavBytes, "audio/wav")
            text(promptText)
        }

        var lastError: Exception? = null
        for (modelName in transcriptionModelNames) {
            try {
                val rawText = withTimeout(30_000L) {
                    val model = Firebase.ai.generativeModel(
                        modelName = modelName,
                        generationConfig = generationConfig {
                            temperature = 0.0f
                        }
                    )
                    model.generateContent(inputContent).text
                }
                val cleaned = rawText?.trim()?.trim('"')?.trim().orEmpty()
                if (cleaned.isBlank() ||
                    cleaned.equals("SILENT", ignoreCase = true) ||
                    cleaned.contains("SILENT", ignoreCase = true)
                ) {
                    return null
                }
                return cleaned
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                Log.w(TAG, "Audio transcription timed out on $modelName", e)
                lastError = e
            } catch (e: Exception) {
                Log.w(TAG, "Audio transcription failed on $modelName: ${e.message}")
                lastError = e
            }
        }
        Log.e(TAG, "All Gemini models failed audio transcription", lastError)
        return null
    }

    override suspend fun proposeFoodFit(request: AiFoodFitRequest): Result<AiFoodFitProposal> {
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
            appendLine("Break down the dish into its standard constituents, flag uncertain or variable ingredients, identify Ayurvedic dosha affinity, and propose mindful adjustments.")
        }

        return try {
            val responseText = executeModelChain(foodFitModels, prompt, "FoodFit")
            AiJsonParsers.parseFoodFitJson(responseText ?: "", request.query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "All Gemini food-fit models failed", e)
            Result.failure(e)
        }
    }

    override suspend fun proposeRecipes(
        promptContext: String,
        count: Int
    ): Result<List<AiRecipeProposal>> {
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
        }

        return try {
            val responseText = executeModelChain(recipeModels, prompt, "RecipeGeneration")
            AiJsonParsers.parseRecipesJson(responseText ?: "", count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "All Gemini recipe models failed", e)
            Result.failure(e)
        }
    }

    override suspend fun sendConversationalMessage(
        history: List<ChatMessage>,
        prompt: String,
        context: String
    ): Result<String> {
        val systemText = buildString {
            appendLine("You are the NutriBites Chef & Ayurvedic Nutrition Guide.")
            appendLine("CRITICAL RULE: Directly and specifically answer the user's latest question according to what they asked.")
            appendLine("Do NOT give generic template replies or talk about an unrelated dish unless the user asked about that dish.")
            appendLine("Be accurate, practical, warm, and respectful of the user's dietary pattern, allergies, and language.")
            appendLine("Never make medical claims or diagnose conditions.")
            if (context.isNotBlank()) {
                appendLine()
                appendLine("User & Session Context:")
                appendLine(context.trim())
            }
        }

        // Ensure history never starts with a synthetic UI model greeting, never duplicates the current
        // user prompt at the end, and strictly alternates user -> model ending on a model turn.
        val cleanHistory = buildList<ChatMessage> {
            val trimmedHistory = history
                .dropLastWhile { it.isFromUser && it.text.trim() == prompt.trim() }
                .dropWhile { !it.isFromUser }
                .takeLast(10)
            for (msg in trimmedHistory) {
                val prevIsUser = lastOrNull()?.isFromUser
                if (prevIsUser == null || prevIsUser != msg.isFromUser) {
                    add(msg)
                }
            }
            if (lastOrNull()?.isFromUser == true) {
                removeAt(lastIndex)
            }
        }.map { msg ->
            val role = if (msg.isFromUser) "user" else "model"
            content(role) { text(msg.text) }
        }

        var lastError: Exception? = null
        for (modelName in conversationalModelNames) {
            try {
                val replyText = withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                    val model = Firebase.ai.generativeModel(
                        modelName = modelName,
                        generationConfig = generationConfig {
                            temperature = GeminiConfigService.CONVERSATIONAL_TEMPERATURE
                        },
                        systemInstruction = content { text(systemText) }
                    )
                    val chat = model.startChat(history = cleanHistory)
                    chat.sendMessage(prompt).text
                }
                if (!replyText.isNullOrBlank()) {
                    return Result.success(replyText.trim())
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                Log.w(TAG, "ConversationalGuidance timed out on $modelName", e)
                lastError = e
            } catch (e: Exception) {
                Log.w(TAG, "ConversationalGuidance failed on $modelName: ${e.message}")
                lastError = e
            }
        }

        val finalErr = lastError ?: Exception("Chef returned an empty response. Please try again.")
        Log.e(TAG, "Conversational guidance failed across all models", finalErr)
        return Result.failure(finalErr)
    }

    override suspend fun estimateMealNutrition(mealName: String): Result<AiMealNutritionEstimate> {
        val prompt = buildString {
            appendLine("You are a clinical nutritionist and ICMR-NIN Indian food composition specialist for NutriBites.")
            appendLine("Estimate accurate nutritional values per 100g of the following prepared meal or food item:")
            appendLine("Meal/Dish: \"$mealName\"")
            appendLine("Provide caloriesPer100g (kcal), proteinPer100g (g), carbsPer100g (g), fatPer100g (g), fiberPer100g (g), category, and gramsPerDefaultUnit.")
        }

        return try {
            val responseText = executeModelChain(mealNutritionModels, prompt, "MealNutritionEstimation")
            AiJsonParsers.parseMealNutritionJson(responseText ?: "", mealName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "All Gemini meal nutrition models failed", e)
            Result.failure(e)
        }
    }

    private suspend fun executeModelChain(
        models: List<Pair<String, suspend (String) -> String?>>,
        prompt: String,
        taskName: String
    ): String? {
        var lastError: Exception? = null
        for ((modelName, call) in models) {
            try {
                return withTimeout(30_000L) {
                    call(prompt)
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                Log.w(TAG, "$taskName timed out on $modelName", e)
                lastError = e
            } catch (e: Exception) {
                Log.w(TAG, "$taskName failed on $modelName: ${e.message}")
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("$taskName failed across all Gemini models.")
    }
}


