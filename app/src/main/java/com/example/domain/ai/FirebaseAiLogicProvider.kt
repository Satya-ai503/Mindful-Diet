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
import org.json.JSONObject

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
                description = "Up to 3 distinct authentic recipes"
            )
        )
    )

    // Primary Generative Models (Gemini 3.8 Flash)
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

    // Fallback Generative Models (Gemini 3.5 Flash-Lite)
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

    // Conversational Guidance Models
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

        // Try primary model first, with automatic fallback to Gemini 3.5 Flash-Lite
        return try {
            val responseText = tryPrimaryOrFallback(
                primaryCall = { primaryFoodFitModel.generateContent(prompt).text },
                fallbackCall = { fallbackFoodFitModel.generateContent(prompt).text },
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
            appendLine("Generate up to $count distinct authentic Indian recipes matching the user constraints below.")
            appendLine("Strict constraints:")
            appendLine("- NEVER introduce declared allergens or forbidden ingredients.")
            appendLine("- Respect confirmed pantry ingredients strictly, offering substitutions for any non-stocked items.")
            appendLine("- Use only confirmed cookware equipment.")
            appendLine("- Do not generate filler recipes; quality and authenticity take precedence.")
            appendLine()
            appendLine(promptContext)
        }

        return try {
            val responseText = tryPrimaryOrFallback(
                primaryCall = { primaryRecipeModel.generateContent(prompt).text },
                fallbackCall = { fallbackRecipeModel.generateContent(prompt).text },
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

    /**
     * Executes the primary Gemini call within timeout window; on failure, falls back to Gemini 3.5 Flash-Lite.
     */
    private suspend fun tryPrimaryOrFallback(
        primaryCall: suspend () -> String?,
        fallbackCall: suspend () -> String?,
        taskName: String
    ): String? {
        return try {
            withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                primaryCall()
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "$taskName timed out on ${GeminiConfigService.PRIMARY_MODEL}. Triggering fallback ${GeminiConfigService.FALLBACK_MODEL}...")
            withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                fallbackCall()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "$taskName failed on ${GeminiConfigService.PRIMARY_MODEL}: ${e.message}. Triggering fallback ${GeminiConfigService.FALLBACK_MODEL}...")
            withTimeout(GeminiConfigService.TIMEOUT_MILLIS) {
                fallbackCall()
            }
        }
    }

    private fun sanitizeJson(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```json", ignoreCase = true)) {
            text = text.substring(7)
        } else if (text.startsWith("```")) {
            text = text.substring(3)
        }
        if (text.endsWith("```")) {
            text = text.substring(0, text.length - 3)
        }
        return text.trim()
    }

    private fun parseFoodFitJson(jsonText: String, query: String): Result<AiFoodFitProposal> {
        return try {
            val sanitized = sanitizeJson(jsonText)
            val json = JSONObject(sanitized)
            val dishName = json.optString("dishName", query)

            val identifiedArray = json.optJSONArray("identifiedIngredients")
            val identifiedList = mutableListOf<String>()
            if (identifiedArray != null) {
                for (i in 0 until identifiedArray.length()) {
                    identifiedList.add(identifiedArray.getString(i))
                }
            }

            val uncertainArray = json.optJSONArray("unknownOrUncertainIngredients")
            val uncertainList = mutableListOf<String>()
            if (uncertainArray != null) {
                for (i in 0 until uncertainArray.length()) {
                    uncertainList.add(uncertainArray.getString(i))
                }
            }

            val adjustmentsArray = json.optJSONArray("proposedAdjustments")
            val adjustmentsList = mutableListOf<String>()
            if (adjustmentsArray != null) {
                for (i in 0 until adjustmentsArray.length()) {
                    adjustmentsList.add(adjustmentsArray.getString(i))
                }
            }

            Result.success(
                AiFoodFitProposal(
                    dishName = dishName,
                    identifiedIngredients = identifiedList,
                    unknownOrUncertainIngredients = uncertainList,
                    intendedCategory = json.optString("intendedCategory", "Main"),
                    ayurvedicDoshaTendency = json.optString("ayurvedicDoshaTendency", "Tridoshic"),
                    culinaryNotes = json.optString("culinaryNotes", "Traditional Indian preparation."),
                    proposedAdjustments = adjustmentsList
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing food-fit JSON: $jsonText", e)
            Result.failure(Exception("Malformed AI food-fit schema response: ${e.message}"))
        }
    }

    private fun parseRecipesJson(jsonText: String, count: Int): Result<List<AiRecipeProposal>> {
        return try {
            val sanitized = sanitizeJson(jsonText)
            val recipesArray = if (sanitized.startsWith("[")) {
                org.json.JSONArray(sanitized)
            } else {
                val json = JSONObject(sanitized)
                json.optJSONArray("recipes")
                    ?: json.optJSONArray("recipeList")
                    ?: json.optJSONArray("items")
                    ?: org.json.JSONArray().apply {
                        if (json.has("name")) {
                            put(json)
                        }
                    }
            }

            val resultList = mutableListOf<AiRecipeProposal>()

            for (i in 0 until recipesArray.length().coerceAtMost(count)) {
                val rObj = recipesArray.getJSONObject(i)
                val name = rObj.getString("name")
                val description = rObj.optString("description", "")
                val prepTime = rObj.optInt("prepTimeMinutes", 15)
                val cookTime = rObj.optInt("cookTimeMinutes", 20)
                val servings = rObj.optInt("servings", 2)
                val regional = rObj.optString("regionalCuisine", "Traditional")
                val spice = rObj.optString("spiceLevel", "Medium")

                val ingArray = rObj.optJSONArray("ingredients")
                val ingList = mutableListOf<AiIngredientItem>()
                if (ingArray != null) {
                    for (j in 0 until ingArray.length()) {
                        val ingObj = ingArray.getJSONObject(j)
                        ingList.add(
                            AiIngredientItem(
                                canonicalId = null,
                                name = ingObj.getString("name"),
                                quantity = ingObj.optDouble("quantity", 1.0).toFloat(),
                                unit = ingObj.optString("unit", "piece")
                            )
                        )
                    }
                }

                val cwArray = rObj.optJSONArray("cookware")
                val cwList = if (cwArray != null) {
                    (0 until cwArray.length()).map { cwArray.getString(it) }
                } else emptyList()

                val instArray = rObj.optJSONArray("instructions")
                val instList = if (instArray != null) {
                    (0 until instArray.length()).map { instArray.getString(it) }
                } else emptyList()

                val subsArray = rObj.optJSONArray("suggestedSubstitutions")
                val subsList = if (subsArray != null) {
                    (0 until subsArray.length()).map { subsArray.getString(it) }
                } else emptyList()

                resultList.add(
                    AiRecipeProposal(
                        name = name,
                        description = description,
                        ingredients = ingList,
                        cookware = cwList,
                        instructions = instList,
                        prepTimeMinutes = prepTime,
                        cookTimeMinutes = cookTime,
                        servings = servings,
                        regionalCuisine = regional,
                        spiceLevel = spice,
                        suggestedSubstitutions = subsList
                    )
                )
            }
            Result.success(resultList)
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing recipe JSON: $jsonText", e)
            Result.failure(Exception("Malformed AI recipe schema response: ${e.message}"))
        }
    }
}
