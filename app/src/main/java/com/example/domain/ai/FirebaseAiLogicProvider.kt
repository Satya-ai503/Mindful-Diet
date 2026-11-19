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

    companion object {
        @Volatile
        private var useLiveRuntimeDirectly = false
    }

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
                description = "Up to 3 distinct authentic recipes"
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

    // Primary Generative Models (Gemini 4 Argon)
    private val primaryFoodFitModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodFitSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val primaryRecipeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recipesListSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val primaryMealNutritionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealNutritionSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    // First Backup Generative Models (Gemini 3.8 Flash)
    private val fallbackFoodFitModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodFitSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val fallbackRecipeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recipesListSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val fallbackMealNutritionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealNutritionSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    // Second Backup Generative Models (Gemini 4 Hydrogen)
    private val secondaryFallbackFoodFitModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.SECONDARY_FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodFitSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val secondaryFallbackRecipeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.SECONDARY_FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recipesListSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val secondaryFallbackMealNutritionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.SECONDARY_FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealNutritionSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    // Conversational Guidance Models (Primary: Gemini 4 Argon -> Backup 1: Gemini 3.8 Flash -> Backup 2: Gemini 4 Hydrogen)
    private val conversationalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.CONVERSATIONAL_MODEL,
            generationConfig = generationConfig {
                temperature = GeminiConfigService.CONVERSATIONAL_TEMPERATURE
            }
        )
    }

    private val fallbackConversationalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = GeminiConfigService.CONVERSATIONAL_TEMPERATURE
            }
        )
    }

    private val secondaryFallbackConversationalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.SECONDARY_FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = GeminiConfigService.CONVERSATIONAL_TEMPERATURE
            }
        )
    }

    // Multimodal Audio Transcription Models (Primary: Gemini 4 Argon -> Backup 1: Gemini 3.8 Flash -> Backup 2: Gemini 4 Hydrogen -> Live Runtime)
    private val primaryTranscriptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.0f
            }
        )
    }

    private val fallbackTranscriptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.0f
            }
        )
    }

    private val secondaryFallbackTranscriptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiConfigService.SECONDARY_FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.0f
            }
        )
    }

    private val liveRuntimeTranscriptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-2.5-flash",
            generationConfig = generationConfig {
                temperature = 0.0f
            }
        )
    }

    private val liveRuntimeFoodFitModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-2.5-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodFitSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val liveRuntimeRecipeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-2.5-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recipesListSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    private val liveRuntimeConversationalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-2.5-flash",
            generationConfig = generationConfig {
                temperature = GeminiConfigService.CONVERSATIONAL_TEMPERATURE
            }
        )
    }

    private val liveRuntimeMealNutritionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-2.5-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealNutritionSchema
                temperature = GeminiConfigService.STRUCTURED_TEMPERATURE
            }
        )
    }

    /**
     * Transcribes spoken WAV audio bytes captured by Omni Voice using Firebase AI Logic multimodal input.
     * Strictly returns null if the audio is silent or contains no clear human speech.
     */
    suspend fun transcribeAudioWav(wavBytes: ByteArray, languageCode: String): String? {
        if (wavBytes.size <= 44) return null
        val langHint = if (languageCode.equals("hi", ignoreCase = true)) {
            "Hindi (हिन्दी) or English"
        } else {
            "English or Hindi"
        }
        val promptText = "Listen to this audio recording ($langHint). " +
            "Transcribe ONLY the exact words spoken by the human speaker. " +
            "CRITICAL RULE: Do NOT invent, guess, or generate example questions. " +
            "If there is silence, static, tone, or no clear human speech, return ONLY the exact word: SILENT"

        val inputContent = content {
            inlineData(wavBytes, "audio/wav")
            text(promptText)
        }

        return try {
            withTimeout(4_000L) {
                val res = if (useLiveRuntimeDirectly) {
                    liveRuntimeTranscriptionModel.generateContent(inputContent).text
                } else {
                    try {
                        primaryTranscriptionModel.generateContent(inputContent).text
                    } catch (_: Exception) {
                        useLiveRuntimeDirectly = true
                        liveRuntimeTranscriptionModel.generateContent(inputContent).text
                    }
                }
                val cleaned = res?.trim().orEmpty()
                if (
                    cleaned.isBlank() ||
                    cleaned.equals("SILENT", ignoreCase = true) ||
                    cleaned.contains("SILENT", ignoreCase = true)
                ) {
                    null
                } else {
                    cleaned
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Multimodal audio transcription failed: ${e.message}")
            null
        }
    }

    override suspend fun proposeFoodFit(request: AiFoodFitRequest): Result<AiFoodFitProposal> {
        val prompt = buildString {
            appendLine("You are the AI food-fit assessment specialist for Mindful Diet.")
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

        // Try primary model (Gemini 4 Argon) first, with automatic fallback to Gemini 3.8 Flash and Gemini 4 Hydrogen
        return try {
            val responseText = tryPrimaryOrFallback(
                primaryCall = { primaryFoodFitModel.generateContent(prompt).text },
                fallbackCall = { fallbackFoodFitModel.generateContent(prompt).text },
                secondaryFallbackCall = {
                    try {
                        secondaryFallbackFoodFitModel.generateContent(prompt).text
                    } catch (_: Exception) {
                        liveRuntimeFoodFitModel.generateContent(prompt).text
                    }
                },
                taskName = "FoodFit"
            )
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
            appendLine("You are an expert Indian culinary chef and nutritionist for Mindful Diet.")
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
            val responseText = tryPrimaryOrFallback(
                primaryCall = { primaryRecipeModel.generateContent(prompt).text },
                fallbackCall = { fallbackRecipeModel.generateContent(prompt).text },
                secondaryFallbackCall = {
                    try {
                        secondaryFallbackRecipeModel.generateContent(prompt).text
                    } catch (_: Exception) {
                        liveRuntimeRecipeModel.generateContent(prompt).text
                    }
                },
                taskName = "RecipeGeneration"
            )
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
        val chatPrompt = buildString {
            appendLine("System: You are the Mindful Diet Master Chef and Ayurvedic Nutritionist.")
            appendLine("Provide concise, grounded, practical advice tailored to the user profile below:")
            appendLine(context)
            appendLine("Rules: Never make medical claims; focus on authentic Indian cooking methods, Ayurvedic digestive properties (Vata/Pitta/Kapha), and compliant ingredient substitutions.")
            appendLine()
            appendLine("Recent Conversation:")
            history.takeLast(6).forEach { msg ->
                val speaker = if (msg.isFromUser) "User" else "Mindful Chef"
                appendLine("$speaker: ${msg.text}")
            }
            appendLine("User: $prompt")
            appendLine("Mindful Chef:")
        }

        return try {
            val responseText = tryPrimaryOrFallback(
                primaryCall = { conversationalModel.generateContent(chatPrompt).text },
                fallbackCall = { fallbackConversationalModel.generateContent(chatPrompt).text },
                secondaryFallbackCall = {
                    try {
                        secondaryFallbackConversationalModel.generateContent(chatPrompt).text
                    } catch (_: Exception) {
                        liveRuntimeConversationalModel.generateContent(chatPrompt).text
                    }
                },
                taskName = "ConversationalGuidance"
            )
            if (!responseText.isNullOrBlank()) {
                Result.success(responseText.trim())
            } else {
                Result.failure(Exception("Chef returned an empty response. Please try again."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Conversational guidance failed", e)
            Result.failure(e)
        }
    }

    override suspend fun estimateMealNutrition(mealName: String): Result<AiMealNutritionEstimate> {
        val prompt = buildString {
            appendLine("You are a clinical nutritionist and ICMR-NIN Indian food composition specialist for Mindful Diet.")
            appendLine("Estimate accurate nutritional values per 100g of the following prepared meal or food item:")
            appendLine("Meal/Dish: \"$mealName\"")
            appendLine("Provide caloriesPer100g (kcal), proteinPer100g (g), carbsPer100g (g), fatPer100g (g), fiberPer100g (g), category, and gramsPerDefaultUnit.")
        }

        return try {
            val responseText = tryPrimaryOrFallback(
                primaryCall = { primaryMealNutritionModel.generateContent(prompt).text },
                fallbackCall = { fallbackMealNutritionModel.generateContent(prompt).text },
                secondaryFallbackCall = {
                    try {
                        secondaryFallbackMealNutritionModel.generateContent(prompt).text
                    } catch (_: Exception) {
                        liveRuntimeMealNutritionModel.generateContent(prompt).text
                    }
                },
                taskName = "MealNutritionEstimation"
            )
            AiJsonParsers.parseMealNutritionJson(responseText ?: "", mealName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "All Gemini meal nutrition models failed", e)
            Result.failure(e)
        }
    }

    /**
     * Executes the primary Gemini 4 Argon call within timeout window; on failure, falls back to
     * Gemini 3.8 Flash and then Gemini 4 Hydrogen.
     */
    private suspend fun tryPrimaryOrFallback(
        primaryCall: suspend () -> String?,
        fallbackCall: suspend () -> String?,
        secondaryFallbackCall: suspend () -> String?,
        taskName: String
    ): String? {
        if (useLiveRuntimeDirectly) {
            return withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                secondaryFallbackCall()
            }
        }
        return try {
            withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                primaryCall()
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            useLiveRuntimeDirectly = true
            Log.w(TAG, "$taskName timed out on ${GeminiConfigService.PRIMARY_MODEL}. Triggering backup chain...")
            tryBackupChain(fallbackCall, secondaryFallbackCall, taskName)
        } catch (e: Exception) {
            useLiveRuntimeDirectly = true
            Log.w(TAG, "$taskName failed on ${GeminiConfigService.PRIMARY_MODEL}: ${e.message}. Triggering backup chain...")
            tryBackupChain(fallbackCall, secondaryFallbackCall, taskName)
        }
    }

    private suspend fun tryBackupChain(
        fallbackCall: suspend () -> String?,
        secondaryFallbackCall: suspend () -> String?,
        taskName: String
    ): String? {
        return try {
            withTimeout(4_000L) {
                secondaryFallbackCall()
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                fallbackCall()
            }
        } catch (e: Exception) {
            Log.w(TAG, "$taskName backup chain switching to fallbackCall: ${e.message}")
            withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                fallbackCall()
            }
        }
    }
}


