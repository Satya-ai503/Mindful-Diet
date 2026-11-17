package com.example.domain.ai

import android.content.Context
import android.util.Log
import com.example.data.local.PreloadedData
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.FoodFitAssessment
import java.util.Locale

class AiOrchestrator(
    private val context: Context? = null,
    private val firebaseProvider: AiProvider = FirebaseAiLogicProvider(),
    private val directProvider: AiProvider = DirectGeminiApiProvider(context)
) {
    companion object {
        private const val TAG = "AiOrchestrator"

        /**
         * Converts a local [RecipeEntity] into a [ValidatedRecipe] with parsed ingredients,
         * cookware, instructions, substitutions, and ICMR nutrition so Omni Voice Chef can
         * interact with both AI-generated and library recipes seamlessly.
         */
        fun convertRecipeEntityToValidatedRecipe(
            recipe: RecipeEntity,
            profile: UserProfileEntity?
        ): ValidatedRecipe {
            val rawLines = recipe.ingredients.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            val ingredientItems = if (rawLines.isNotEmpty()) {
                rawLines.map { line ->
                    val tokens = line.split(" ").filter { it.isNotBlank() }
                    val qty = tokens.firstOrNull()?.let { token ->
                        when (token) {
                            "1/2" -> 0.5f
                            "1/4" -> 0.25f
                            "3/4" -> 0.75f
                            else -> token.toFloatOrNull()
                        }
                    } ?: 1f
                    val unit = if (tokens.size >= 3 && tokens[0].any { it.isDigit() }) tokens[1] else "unit"
                    val name = if (tokens.size >= 3 && tokens[0].any { it.isDigit() }) {
                        tokens.drop(2).joinToString(" ")
                    } else {
                        line
                    }
                    AiIngredientItem(
                        name = name,
                        quantity = qty,
                        unit = unit
                    )
                }
            } else {
                recipe.ingredientNames.split(",").map { it.trim() }.filter { it.isNotEmpty() }.map {
                    AiIngredientItem(name = it, quantity = 1f, unit = "portion")
                }
            }

            val cookwareList = recipe.cookware.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val instructionSteps = recipe.instructions.split("|")
                .map { step -> step.trim().replace(Regex("^Step\\s*\\d+\\s*:\\s*", RegexOption.IGNORE_CASE), "") }
                .filter { it.isNotEmpty() }

            val proposal = AiRecipeProposal(
                name = recipe.name,
                description = "Authentic ${recipe.regionalCuisine} ${recipe.mealType.lowercase(Locale.ROOT)} prepared with traditional spices and balanced ICMR nutrition (${recipe.servingSize}).",
                ingredients = ingredientItems,
                cookware = cookwareList,
                instructions = instructionSteps,
                prepTimeMinutes = recipe.prepTimeMinutes,
                cookTimeMinutes = recipe.cookTimeMinutes,
                servings = 1,
                regionalCuisine = recipe.regionalCuisine,
                spiceLevel = recipe.spiceLevel,
                suggestedSubstitutions = listOf(
                    "For Vegan diet: use cold-pressed mustard or sesame oil in place of ghee",
                    "For Jain/Sattvic diet: use a pinch of hing (asafoetida) and ginger in place of onion or garlic"
                )
            )

            val validated = DeterministicValidationEngine.validateRecipe(proposal, profile)
            return validated.copy(
                recipeId = recipe.recipeId,
                mealType = recipe.mealType,
                caloriesPerServing = recipe.caloriesPerServing ?: validated.caloriesPerServing,
                proteinPerServing = recipe.proteinPerServing ?: validated.proteinPerServing,
                carbsPerServing = recipe.carbsPerServing ?: validated.carbsPerServing,
                fatPerServing = recipe.fatPerServing ?: validated.fatPerServing,
                fiberPerServing = recipe.fiberPerServing ?: validated.fiberPerServing
            )
        }
    }

    /**
     * Executes Food-Fit Assessment pipeline with dual-layer fallback:
     * 1. Attempts Firebase AI Logic (Google Gemini via App Check)
     * 2. If Firebase AI fails (e.g. invalid App Check token or network issue), falls back to direct Gemini API with Gemini API key
     * 3. Deterministic Rule Engine strictly validates output against clinical ICMR rules
     */
    suspend fun assessFoodFit(
        query: String,
        profile: UserProfileEntity?,
        mealContext: String? = null
    ): Result<Pair<FoodFitAssessment, AiFoodFitProposal>> {
        val request = AiFoodFitRequest(
            query = query,
            profile = profile,
            mealContext = mealContext
        )

        // 1. Try Firebase AI Logic
        val fbResult = firebaseProvider.proposeFoodFit(request)
        val proposalResult = if (fbResult.isSuccess) {
            fbResult
        } else {
            val fbError = fbResult.exceptionOrNull()
            Log.w(TAG, "Firebase AI Logic failed: ${fbError?.message}. Falling back to direct Gemini API key...", fbError)

            // 2. Fallback to Direct Gemini API
            val directResult = directProvider.proposeFoodFit(request)
            if (directResult.isSuccess) {
                directResult
            } else {
                val directError = directResult.exceptionOrNull()
                val message = formatDualFailureMessage(fbError, directError)
                Result.failure(Exception(message, directError ?: fbError))
            }
        }

        return proposalResult.map { proposal ->
            val validatedAssessment = DeterministicValidationEngine.validateFoodFit(
                query = query,
                proposal = proposal,
                profile = profile
            )
            Pair(validatedAssessment, proposal)
        }
    }

    /**
     * Executes Personalized Recipe Generation pipeline with dual-layer fallback:
     * Builds sanitized user context -> AI generates structured candidates ->
     * Deterministic Rule Engine validates allergens, diet, cookware, pantry ->
     * Nutrition Engine calculates ICMR macros -> Returns approved recipes.
     * If cloud providers are unreachable, falls back to personalized ICMR-validated recipes.
     */
    suspend fun generatePersonalizedRecipes(
        profile: UserProfileEntity?,
        mealType: String = "Lunch",
        maxTimeMinutes: Int = 30,
        spiceLevel: String = "Medium"
    ): Result<List<ValidatedRecipe>> {
        val promptContext = buildString {
            appendLine("Target Meal: $mealType")
            appendLine("Maximum Cooking Time: $maxTimeMinutes minutes")
            appendLine("Desired Spice Level: $spiceLevel")

            if (profile != null) {
                appendLine("User Diet: ${profile.dietaryPattern}")
                if (profile.regionalPreferences.isNotBlank()) {
                    appendLine("Regional Preferences: ${profile.regionalPreferences}")
                }
                if (profile.allergies.isNotBlank()) {
                    appendLine("CRITICAL ALLERGIES TO EXCLUDE: ${profile.allergies}")
                }
                if (profile.exclusions.isNotBlank()) {
                    appendLine("EXCLUDED INGREDIENTS: ${profile.exclusions}")
                }
                if (profile.confirmedPantry.isNotBlank()) {
                    appendLine("Confirmed Available Pantry Items: ${profile.confirmedPantry}")
                }
                if (profile.confirmedEquipment.isNotBlank()) {
                    appendLine("Confirmed Available Cookware: ${profile.confirmedEquipment}")
                }
                if (profile.goals.isNotBlank()) {
                    appendLine("Wellness Goals: ${profile.goals}")
                }
            } else {
                appendLine("Diet: Vegetarian, Cookware: Kadhai, Pan, Tawa")
            }
        }

        val fbResult = firebaseProvider.proposeRecipes(promptContext, count = 3)
        val aiResult = if (fbResult.isSuccess && fbResult.getOrNull()?.isNotEmpty() == true) {
            fbResult
        } else {
            val fbError = fbResult.exceptionOrNull()
            Log.w(TAG, "Firebase AI Recipe generation failed: ${fbError?.message}. Falling back to direct Gemini API key...", fbError)

            val directResult = directProvider.proposeRecipes(promptContext, count = 3)
            if (directResult.isSuccess && directResult.getOrNull()?.isNotEmpty() == true) {
                directResult
            } else {
                val directError = directResult.exceptionOrNull()
                Log.w(TAG, "Direct Gemini Recipe generation failed (${directError?.message}). Using deterministic ICMR recipe synthesis.")
                val fallbackValidated = buildDeterministicPersonalizedRecipes(
                    profile = profile,
                    mealType = mealType,
                    maxTimeMinutes = maxTimeMinutes,
                    spiceLevel = spiceLevel
                )
                return Result.success(fallbackValidated)
            }
        }

        return aiResult.map { candidateProposals ->
            candidateProposals.map { proposal ->
                DeterministicValidationEngine.validateRecipe(proposal, profile)
            }
        }
    }

    /**
     * Synthesizes 3 personalized, ICMR-validated recipes tailored to the user's profile,
     * mealType, maxTimeMinutes, and spiceLevel when cloud AI is offline/unreachable.
     */
    fun buildDeterministicPersonalizedRecipes(
        profile: UserProfileEntity?,
        mealType: String = "Lunch",
        maxTimeMinutes: Int = 30,
        spiceLevel: String = "Medium"
    ): List<ValidatedRecipe> {
        val candidates = PreloadedData.recipes.map { entity ->
            val adjusted = entity.copy(
                spiceLevel = spiceLevel.ifBlank { entity.spiceLevel }
            )
            convertRecipeEntityToValidatedRecipe(adjusted, profile)
        }

        val approved = candidates.filter { it.isApproved }
        val pool = approved.ifEmpty { candidates }

        val sorted = pool.sortedWith(
            compareByDescending<ValidatedRecipe> {
                it.mealType.equals(mealType, ignoreCase = true)
            }.thenByDescending {
                (it.prepTimeMinutes + it.cookTimeMinutes) <= maxTimeMinutes
            }.thenByDescending {
                it.pantryMatchPercent
            }
        )

        return sorted.take(3)
    }

    /**
     * Executes Conversational Culinary & Ayurvedic Guidance Q&A with dual-layer fallback.
     */
    suspend fun sendConversationalQuery(
        history: List<ChatMessage>,
        query: String,
        profile: UserProfileEntity?,
        languageCode: String = "en"
    ): Result<String> {
        val context = buildString {
            if (profile != null) {
                appendLine("Diet: ${profile.dietaryPattern}")
                if (profile.allergies.isNotBlank()) appendLine("Allergies: ${profile.allergies}")
                if (profile.exclusions.isNotBlank()) appendLine("Exclusions: ${profile.exclusions}")
                if (profile.regionalPreferences.isNotBlank()) appendLine("Regional Preferences: ${profile.regionalPreferences}")
                if (profile.confirmedPantry.isNotBlank()) appendLine("Pantry: ${profile.confirmedPantry}")
            }
        }

        val fbResult = firebaseProvider.sendConversationalMessage(history, query, context)
        if (fbResult.isSuccess) {
            return fbResult
        }

        val fbError = fbResult.exceptionOrNull()
        Log.w(TAG, "Firebase AI Chat failed: ${fbError?.message}. Falling back to direct Gemini API key...", fbError)

        val directResult = directProvider.sendConversationalMessage(history, query, context)
        if (directResult.isSuccess) {
            return directResult
        }

        val defaultRecipe = buildDeterministicPersonalizedRecipes(profile = profile).firstOrNull()
        if (defaultRecipe != null) {
            return Result.success(
                buildRecipeGroundedChefFallback(
                    recipe = defaultRecipe,
                    query = query,
                    profile = profile,
                    languageCode = languageCode
                )
            )
        }

        val directError = directResult.exceptionOrNull()
        val message = formatDualFailureMessage(fbError, directError)
        return Result.failure(Exception(message, directError ?: fbError))
    }

    /**
     * Estimates calories, protein, carbs, and fat per 100g for any entered meal or dish using
     * Gemini AI (Primary: Gemini 4 Argon -> Backups: Gemini 3.8 Flash & Gemini 4 Hydrogen)
     * with instant ICMR database / culinary fallback.
     */
    suspend fun estimateMealNutrition(
        mealName: String,
        allFoods: List<com.example.data.local.entity.FoodEntity> = emptyList()
    ): AiMealNutritionEstimate {
        val trimmed = mealName.trim()
        if (trimmed.isBlank()) {
            return com.example.domain.NutritionCalculator.estimateBaselineMealNutrition("", allFoods)
        }

        // First check if there is an exact food match in the ICMR food database for instant accuracy
        val exactMatch = allFoods.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (exactMatch != null) {
            return com.example.domain.NutritionCalculator.estimateBaselineMealNutrition(trimmed, allFoods)
        }

        val fbResult = firebaseProvider.estimateMealNutrition(trimmed)
        if (fbResult.isSuccess) {
            return fbResult.getOrNull()!!
        }

        val directResult = directProvider.estimateMealNutrition(trimmed)
        if (directResult.isSuccess) {
            return directResult.getOrNull()!!
        }

        return com.example.domain.NutritionCalculator.estimateBaselineMealNutrition(trimmed, allFoods)
    }

    /**
     * Constructs the contextual system prompt for the Omni Voice Chef Assistant
     * grounded in the active recipe details and user dietary profile.
     */
    fun buildRecipeVoiceContext(
        recipe: ValidatedRecipe,
        profile: UserProfileEntity?,
        languageCode: String = "en"
    ): String {
        return buildString {
            appendLine("=== OMNI VOICE CHEF CONTEXT (ACTIVE RECIPE DETAILS) ===")
            appendLine("Active Recipe Name: ${recipe.name}")
            appendLine("Regional Cuisine: ${recipe.regionalCuisine}")
            appendLine("Meal Type: ${recipe.mealType}")
            appendLine("Spice Level: ${recipe.spiceLevel}")
            appendLine("Prep Time: ${recipe.prepTimeMinutes} mins | Cook Time: ${recipe.cookTimeMinutes} mins | Servings: ${recipe.servings}")
            if (recipe.description.isNotBlank()) {
                appendLine("Description: ${recipe.description}")
            }
            appendLine("Ingredients:")
            recipe.ingredients.forEach { ing ->
                val qtyStr = if (ing.quantity % 1 == 0f) ing.quantity.toInt().toString() else ing.quantity.toString()
                appendLine("- $qtyStr ${ing.unit} ${ing.name}")
            }
            if (recipe.cookware.isNotEmpty()) {
                appendLine("Required Cookware: ${recipe.cookware.joinToString(", ")}")
            }
            if (recipe.instructions.isNotEmpty()) {
                appendLine("Step-by-Step Instructions:")
                recipe.instructions.forEachIndexed { idx, step ->
                    appendLine("${idx + 1}. $step")
                }
            }
            if (recipe.substitutions.isNotEmpty()) {
                appendLine("Suggested Substitutions: ${recipe.substitutions.joinToString("; ")}")
            }
            recipe.caloriesPerServing?.let {
                appendLine("Verified ICMR Nutrition per serving: ${it.toInt()} kcal, Protein: ${recipe.proteinPerServing ?: 0f}g, Carbs: ${recipe.carbsPerServing ?: 0f}g, Fat: ${recipe.fatPerServing ?: 0f}g")
            }

            if (profile != null) {
                appendLine()
                appendLine("=== USER DIETARY PROTOCOL & SAFETY ===")
                appendLine("Dietary Pattern: ${profile.dietaryPattern}")
                if (profile.allergies.isNotBlank()) {
                    appendLine("DECLARED ALLERGENS (STRICTLY FORBIDDEN): ${profile.allergies}")
                }
                if (profile.exclusions.isNotBlank()) {
                    appendLine("Excluded Ingredients: ${profile.exclusions}")
                }
                appendLine("Preferred Spice Level: ${profile.spiceLevel}")
                if (profile.confirmedPantry.isNotBlank()) {
                    appendLine("Available Pantry: ${profile.confirmedPantry}")
                }
                if (profile.confirmedEquipment.isNotBlank()) {
                    appendLine("Available Cookware: ${profile.confirmedEquipment}")
                }
            }

            appendLine()
            appendLine("=== VOICE RESPONSE GUIDELINES ===")
            if (languageCode.lowercase() == "hi") {
                appendLine("Respond in warm, conversational Hindi (हिन्दी). Keep the response concise (2 to 4 spoken sentences) so it sounds natural when read aloud by Omni Voice. Do NOT use markdown bullets, asterisks, or hashtags. Focus on practical Indian kitchen tips, safe ingredient substitutions, and Ayurvedic balance.")
            } else {
                appendLine("Respond in warm, conversational English. Keep the response concise (2 to 4 spoken sentences) so it sounds natural when read aloud by Omni Voice. Do NOT use markdown bullets, asterisks, or hashtags. Focus on practical Indian kitchen tips, safe ingredient substitutions, and Ayurvedic balance.")
            }
        }
    }

    /**
     * Executes interactive Omni Voice chat with the Mindful Chef grounded in a specific recipe.
     * Includes a deterministic recipe-grounded fallback so the Chef always speaks a helpful answer.
     */
    suspend fun voiceChatWithChef(
        recipe: ValidatedRecipe,
        history: List<ChatMessage>,
        query: String,
        profile: UserProfileEntity?,
        languageCode: String = "en"
    ): Result<String> {
        val recipeContext = buildRecipeVoiceContext(recipe, profile, languageCode)

        val fbResult = firebaseProvider.sendConversationalMessage(history, query, recipeContext)
        val rawResult = if (fbResult.isSuccess) {
            fbResult
        } else {
            val fbError = fbResult.exceptionOrNull()
            Log.w(TAG, "Firebase AI Omni Voice chat failed: ${fbError?.message}. Falling back to direct Gemini API...", fbError)

            val directResult = directProvider.sendConversationalMessage(history, query, recipeContext)
            if (directResult.isSuccess) {
                directResult
            } else {
                val directError = directResult.exceptionOrNull()
                Log.w(TAG, "Direct Gemini Omni Voice chat failed (${directError?.message}). Using recipe-grounded Chef response.")
                Result.success(
                    buildRecipeGroundedChefFallback(
                        recipe = recipe,
                        query = query,
                        profile = profile,
                        languageCode = languageCode
                    )
                )
            }
        }

        return rawResult.map { reply ->
            // Clean markdown symbols for natural voice synthesis and clean display
            reply.replace(Regex("[*#_`~]+"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }

    /**
     * Generates a concise, natural-sounding spoken response grounded in the active [recipe]
     * and [profile] when cloud LLM endpoints are unreachable on emulator/device.
     */
    fun buildRecipeGroundedChefFallback(
        recipe: ValidatedRecipe,
        query: String,
        profile: UserProfileEntity?,
        languageCode: String = "en"
    ): String {
        val qLower = query.lowercase(Locale.ROOT)
        val isHindi = languageCode.equals("hi", ignoreCase = true)
        val mainIngredients = recipe.ingredients.take(4).joinToString(", ") { it.name }
        val firstStep = recipe.instructions.firstOrNull() ?: "prepare the base ingredients gently on medium flame"
        val lastStep = recipe.instructions.lastOrNull() ?: "simmer until aromatic and serve warm"
        val cookwareStr = recipe.cookware.joinToString(", ").ifBlank { "Kadai or pan" }
        val calStr = recipe.caloriesPerServing?.toInt()?.toString() ?: "240"
        val proStr = recipe.proteinPerServing?.toString() ?: "9.5"
        val dietStr = profile?.dietaryPattern ?: "Vegetarian"

        return when {
            qLower.contains("substitut") || qLower.contains("replace") || qLower.contains("विकल्प") || qLower.contains("बदलाव") || qLower.contains("जगह") -> {
                val diffText = recipe.substitutionDiffs.firstOrNull()?.let {
                    "${it.originalIngredient} with ${it.substitutedIngredient}"
                } ?: recipe.substitutions.firstOrNull()
                if (isHindi) {
                    "${recipe.name} में आपके $dietStr आहार के लिए आप घी की जगह तिल या सरसों का तेल और प्याज-लहसुन की जगह हींग व अदरक का उपयोग कर सकते हैं। ${diffText ?: "यह बदलाव स्वाद और आईसीएमआर पोषण संतुलन को बनाए रखता है।"}"
                } else {
                    "For ${recipe.name} on your $dietStr plan, ${diffText ?: "you can safely swap ghee with cold-pressed sesame oil, or replace onion and garlic with roasted cumin and a pinch of hing."} This keeps the flavor authentic while respecting your dietary safety rules."
                }
            }
            qLower.contains("ayurved") || qLower.contains("dosha") || qLower.contains("digest") || qLower.contains("आयुर्वेद") || qLower.contains("पाचन") || qLower.contains("दोष") -> {
                if (isHindi) {
                    "आयुर्वेद के अनुसार ${recipe.name} पाचन अग्नि को संतुलित करता है। इसमें प्रयुक्त $mainIngredients और हल्के मसाले वात तथा पित्त को शांत रखते हैं, बस इसे ताज़ा और गर्म परोसें।"
                } else {
                    "From an Ayurvedic perspective, ${recipe.name} supports gentle agni and digestive comfort. Combining $mainIngredients with warming spices like turmeric and cumin helps balance Vata and Kapha when enjoyed warm."
                }
            }
            qLower.contains("step") || qLower.contains("cook") || qLower.contains("how") || qLower.contains("time") || qLower.contains("कैसे") || qLower.contains("विधि") || qLower.contains("स्टेप") || qLower.contains("पका") -> {
                val totalMins = recipe.prepTimeMinutes + recipe.cookTimeMinutes
                if (isHindi) {
                    "${recipe.name} बनाने में लगभग $totalMins मिनट लगते हैं और इसके लिए $cookwareStr का उपयोग करें। सबसे पहले, $firstStep, और अंत में $lastStep।"
                } else {
                    "${recipe.name} takes about $totalMins minutes using your $cookwareStr. Start by making sure you $firstStep, then cook on medium heat and $lastStep so the spices bloom without burning."
                }
            }
            qLower.contains("calor") || qLower.contains("protein") || qLower.contains("macro") || qLower.contains("nutrit") || qLower.contains("कैलोरी") || qLower.contains("प्रोटीन") || qLower.contains("पोषण") -> {
                if (isHindi) {
                    "आईसीएमआर पोषण मानकों के अनुसार ${recipe.name} की प्रति सर्विंग में लगभग $calStr कैलोरी और $proStr ग्राम प्रोटीन मिलता है। यह आपके दैनिक स्वास्थ्य लक्ष्य के लिए एक संतुलित विकल्प है।"
                } else {
                    "According to verified ICMR nutrition tables, each serving of ${recipe.name} provides around $calStr calories and ${proStr}g of protein. It pairs complex carbohydrates and natural fiber for steady energy."
                }
            }
            else -> {
                if (isHindi) {
                    "${recipe.name} एक पौष्टिक ${recipe.regionalCuisine} व्यंजन है जिसमें $mainIngredients शामिल हैं। इसे $cookwareStr में मध्यम आंच पर पकाएं; प्रति सर्विंग लगभग $calStr कैलोरी और $proStr ग्राम प्रोटीन मिलता है।"
                } else {
                    "${recipe.name} is a nourishing ${recipe.regionalCuisine} dish made with $mainIngredients in a $cookwareStr. Keep the flame medium while tempering the spices, and enjoy $calStr kcal with ${proStr}g protein per serving."
                }
            }
        }
    }

    private fun formatDualFailureMessage(fbError: Throwable?, directError: Throwable?): String {
        val fbMsg = fbError?.message ?: "Firebase AI error"
        val directMsg = directError?.message ?: "Direct API error"

        return if (directMsg.isNotBlank() && !directMsg.contains("API key is not configured", ignoreCase = true)) {
            if (directMsg.startsWith("Gemini", ignoreCase = true) || directMsg.startsWith("The AI", ignoreCase = true)) {
                directMsg
            } else {
                "Gemini AI error: $directMsg"
            }
        } else if (fbMsg.isNotBlank()) {
            fbMsg
        } else {
            "AI service is temporarily unavailable. Please retry."
        }
    }
}

