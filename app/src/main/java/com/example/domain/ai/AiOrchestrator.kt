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
            Log.w(TAG, "Firebase AI Logic failed: ${fbError?.message}. Falling back to direct Gemini API...", fbError)

            // 2. Fallback to Direct Gemini API
            val directResult = directProvider.proposeFoodFit(request)
            if (directResult.isSuccess) {
                directResult
            } else {
                // 3. Deterministic ICMR & Ayurvedic Culinary Synthesis Fallback so Food-Fit never fails with HTTP 400/403
                val directError = directResult.exceptionOrNull()
                Log.w(TAG, "Direct Gemini Food-Fit failed (${directError?.message}). Using deterministic ICMR Food-Fit synthesis.")
                Result.success(buildDeterministicFoodFitProposal(query))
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
     * Synthesizes a comprehensive, dish-specific [AiFoodFitProposal] grounded in Indian culinary
     * composition and ICMR data when cloud endpoints are unreachable.
     */
    fun buildDeterministicFoodFitProposal(query: String): AiFoodFitProposal {
        val clean = query.trim().ifBlank { "Indian Meal" }
        val lower = clean.lowercase(Locale.ROOT)

        // Check preloaded recipes first
        val matchedRecipe = PreloadedData.recipes.firstOrNull {
            it.name.equals(clean, ignoreCase = true) ||
                it.name.contains(clean, ignoreCase = true) ||
                clean.contains(it.name, ignoreCase = true)
        }
        if (matchedRecipe != null) {
            val ingList = matchedRecipe.ingredientNames.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            return AiFoodFitProposal(
                dishName = matchedRecipe.name,
                identifiedIngredients = ingList,
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = matchedRecipe.mealType,
                ayurvedicDoshaTendency = "Tridoshic-balancing (${matchedRecipe.regionalCuisine})",
                culinaryNotes = "Traditional ${matchedRecipe.regionalCuisine} ${matchedRecipe.mealType.lowercase(Locale.ROOT)} prepared with ${matchedRecipe.cookware}.",
                proposedAdjustments = listOf(
                    "Use minimal cold-pressed oil or cow's ghee for optimal digestion",
                    "Pair with a fresh kachumber salad or spiced buttermilk (chaas) to balance glycemic load"
                )
            )
        }

        // Check preloaded foods
        val matchedFood = PreloadedData.foods.firstOrNull {
            it.name.equals(clean, ignoreCase = true) ||
                it.name.contains(clean, ignoreCase = true) ||
                it.regionalNames.contains(clean, ignoreCase = true)
        }
        if (matchedFood != null) {
            val baseIngredients = mutableListOf(matchedFood.name.substringBefore("(").trim())
            if (matchedFood.allergenTags.contains("dairy", ignoreCase = true)) baseIngredients.add("Milk / Ghee / Curd")
            if (matchedFood.allergenTags.contains("wheat", ignoreCase = true) || matchedFood.allergenTags.contains("gluten", ignoreCase = true)) baseIngredients.add("Whole Wheat")
            if (matchedFood.allergenTags.contains("peanut", ignoreCase = true)) baseIngredients.add("Peanuts")
            if (!matchedFood.dietaryTags.contains("jain", ignoreCase = true) && (matchedFood.category == "Vegetable/Sabzi" || matchedFood.category == "Dal/Pulse")) {
                baseIngredients.addAll(listOf("Cumin", "Turmeric", "Ginger"))
            }
            return AiFoodFitProposal(
                dishName = matchedFood.name,
                identifiedIngredients = baseIngredients.distinct(),
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = matchedFood.category,
                ayurvedicDoshaTendency = "Sattvic & digestive-friendly when freshly prepared",
                culinaryNotes = "ICMR-cataloged ${matchedFood.category.lowercase(Locale.ROOT)} (${matchedFood.preparationState}, standard unit: 1 ${matchedFood.defaultUnit} = ${matchedFood.gramsPerDefaultUnit.toInt()}g).",
                proposedAdjustments = listOf(
                    "Control portion size to 1-2 ${matchedFood.defaultUnit}s per meal",
                    "Season with roasted cumin (jeera) and ginger to aid Agni (digestive fire)"
                )
            )
        }

        return when {
            lower.contains("chicken") || lower.contains("चिकन") || lower.contains("mutton") || lower.contains("fish") -> {
                val isBiryani = lower.contains("biryani") || lower.contains("बिरयानी")
                val isButter = lower.contains("butter") || lower.contains("makhani") || lower.contains("बटर")
                val ingredients = buildList {
                    if (lower.contains("mutton")) add("Mutton") else if (lower.contains("fish")) add("Fish") else add("Chicken")
                    if (isBiryani) addAll(listOf("Basmati Rice", "Ghee", "Curd (Yogurt)", "Onion", "Garlic", "Ginger", "Biryani Spices", "Saffron"))
                    else if (isButter) addAll(listOf("Butter", "Fresh Cream", "Tomato", "Cashew Paste", "Onion", "Garlic", "Ginger", "Garam Masala"))
                    else addAll(listOf("Onion", "Tomato", "Garlic", "Ginger", "Mustard Oil", "Coriander", "Garam Masala"))
                }
                AiFoodFitProposal(
                    dishName = clean,
                    identifiedIngredients = ingredients,
                    unknownOrUncertainIngredients = emptyList(),
                    intendedCategory = "Main",
                    ayurvedicDoshaTendency = "Pitta & Kapha increasing (Heavy / Guru)",
                    culinaryNotes = "Rich non-vegetarian Indian main dish prepared with aromatic spices, aromatics, and protein.",
                    proposedAdjustments = listOf(
                        "For Vegetarian/Vegan diets: substitute meat with soya chunks, paneer, or jackfruit (kathal)",
                        "Use grilled or tandoori preparation with minimal butter/cream to reduce saturated fat",
                        "Pair with cucumber raita and a squeeze of lemon to aid protein digestion"
                    )
                )
            }
            lower.contains("poha") || lower.contains("पोहा") -> AiFoodFitProposal(
                dishName = clean,
                identifiedIngredients = listOf("Flattened Rice (Poha)", "Peanuts", "Mustard Seeds", "Curry Leaves", "Turmeric", "Onion", "Green Chilli", "Lemon Juice"),
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = "Breakfast",
                ayurvedicDoshaTendency = "Vata & Pitta balancing (Light / Laghu)",
                culinaryNotes = "Light, iron-rich steamed flattened rice breakfast popular across Central and Western India.",
                proposedAdjustments = listOf(
                    "Add green peas, grated carrot, and sprouts to boost protein and dietary fiber",
                    "Squeeze fresh lemon juice before serving to enhance non-heme iron absorption",
                    "For Peanut allergy or Jain diet: omit peanuts and onion; garnish with pomegranate and coriander"
                )
            )
            lower.contains("dosa") || lower.contains("डोसा") || lower.contains("idli") || lower.contains("इडली") -> AiFoodFitProposal(
                dishName = clean,
                identifiedIngredients = buildList {
                    addAll(listOf("Fermented Rice", "Urad Dal", "Fenugreek Seeds"))
                    if (lower.contains("masala") || lower.contains("मसाला")) {
                        addAll(listOf("Potato", "Onion", "Mustard Seeds", "Curry Leaves", "Turmeric", "Ghee / Oil"))
                    }
                },
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = "Breakfast",
                ayurvedicDoshaTendency = "Tridoshic (Fermented & Gut-Friendly)",
                culinaryNotes = "Naturally fermented South Indian rice-lentil preparation rich in bioavailable B-vitamins and probiotics.",
                proposedAdjustments = listOf(
                    "Pair with vegetable-rich sambar for complete amino-acid complementation",
                    "Request minimal ghee/oil on the tawa for a lighter everyday meal"
                )
            )
            lower.contains("samosa") || lower.contains("समोसा") || lower.contains("pakora") || lower.contains("kachori") -> AiFoodFitProposal(
                dishName = clean,
                identifiedIngredients = listOf("Refined Wheat Flour (Maida)", "Potato", "Green Peas", "Cooking Oil (Deep Fried)", "Cumin", "Coriander", "Garam Masala"),
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = "Snack",
                ayurvedicDoshaTendency = "Kapha & Pitta aggravating when deep-fried",
                culinaryNotes = "Savory deep-fried Indian pastry filled with spiced potatoes and peas.",
                proposedAdjustments = listOf(
                    "Bake or air-fry at 180°C using whole wheat (atta) crust instead of deep-frying in maida",
                    "Limit portion to 1 piece and pair with mint-coriander chutney rather than sweet tamarind syrup"
                )
            )
            lower.contains("dal") || lower.contains("दाल") -> AiFoodFitProposal(
                dishName = clean,
                identifiedIngredients = listOf("Toor / Moong Dal", "Ghee", "Cumin Seeds", "Turmeric", "Garlic", "Onion", "Tomato", "Asafoetida (Hing)"),
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = "Main",
                ayurvedicDoshaTendency = "Tridoshic & Agni-kindling (Deepana)",
                culinaryNotes = "Protein- and fiber-rich Indian lentil staple tempered with digestive spices.",
                proposedAdjustments = listOf(
                    "For Jain/Sattvic preparation: omit onion and garlic and temper with cumin, ginger, and hing",
                    "Combine with whole grains (roti or brown/hand-pounded rice) for complete plant protein"
                )
            )
            lower.contains("gulab jamun") || lower.contains("गुलाब जामुन") || lower.contains("halwa") || lower.contains("jalebi") || lower.contains("laddu") -> AiFoodFitProposal(
                dishName = clean,
                identifiedIngredients = listOf("Khoya (Milk Solids)", "Refined Wheat Flour (Maida)", "Sugar Syrup", "Ghee", "Cardamom", "Rose Water"),
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = "Dessert",
                ayurvedicDoshaTendency = "Kapha-increasing (Sweet / Madhura Rasa)",
                culinaryNotes = "Traditional festive Indian sweet rich in milk solids, ghee, and sugar.",
                proposedAdjustments = listOf(
                    "Enjoy 1 small piece mindfully after a fiber-rich meal to blunt the glycemic spike",
                    "Drain excess sugar syrup before serving"
                )
            )
            lower.contains("paneer") || lower.contains("पनीर") -> AiFoodFitProposal(
                dishName = clean,
                identifiedIngredients = listOf("Paneer (Cottage Cheese)", "Tomato", "Onion", "Garlic", "Ginger", "Butter / Ghee", "Cashew / Cream", "Garam Masala"),
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = "Main",
                ayurvedicDoshaTendency = "Kapha-nourishing, Pitta-pacifying",
                culinaryNotes = "Calcium- and protein-rich vegetarian Indian cottage cheese dish.",
                proposedAdjustments = listOf(
                    "Use home-made low-fat paneer and tomato-onion gravy instead of heavy cream",
                    "For Vegan / Dairy-free diet: substitute paneer with firm tofu"
                )
            )
            else -> AiFoodFitProposal(
                dishName = clean,
                identifiedIngredients = listOf(clean, "Turmeric", "Cumin", "Coriander", "Ginger", "Cooking Oil / Ghee"),
                unknownOrUncertainIngredients = emptyList(),
                intendedCategory = "Main",
                ayurvedicDoshaTendency = "Balanced Tridoshic when freshly cooked",
                culinaryNotes = "Traditional home-style preparation evaluated against ICMR dietary and allergen rules.",
                proposedAdjustments = listOf(
                    "Prepare fresh with moderate oil/ghee and seasonal vegetables",
                    "Include a source of protein (dal, curd, paneer, or legumes) alongside the meal"
                )
            )
        }
    }

    /**
     * Executes Personalized Recipe Generation pipeline with dual-layer fallback:
     * Builds sanitized user context -> AI generates structured candidates ->
     * Deterministic Rule Engine validates allergens, diet, cookware, pantry ->
     * Strictly removes BLOCKED (non-veg / allergen / incompatible) recipes ->
     * Tops up with compliant ICMR-validated recipes to guarantee [desiredCount] recipes.
     */
    suspend fun generatePersonalizedRecipes(
        profile: UserProfileEntity?,
        mealType: String = "Lunch",
        maxTimeMinutes: Int = 30,
        spiceLevel: String = "Medium",
        excludeRecipeNames: Set<String> = emptySet(),
        variationSeed: Int = 0,
        desiredCount: Int = 4
    ): Result<List<ValidatedRecipe>> {
        val targetCount = desiredCount.coerceAtLeast(3)
        val effectiveDiet = profile?.dietaryPattern?.trim()?.ifBlank { "Vegetarian" } ?: "Vegetarian"
        val dietRule = when (effectiveDiet.lowercase(Locale.ROOT)) {
            "vegetarian", "veg", "sattvic" ->
                "STRICT DIETARY RULE (NON-NEGOTIABLE): User is STRICTLY VEGETARIAN. Every recipe MUST be 100% vegetarian. ABSOLUTELY NO chicken, mutton, lamb, fish, prawns, seafood, meat, or eggs."
            "vegan" ->
                "STRICT DIETARY RULE (NON-NEGOTIABLE): User is STRICTLY VEGAN. Every recipe MUST be 100% plant-based. ABSOLUTELY NO meat, fish, seafood, eggs, dairy, paneer, ghee, butter, curd, milk, or honey."
            "jain" ->
                "STRICT DIETARY RULE (NON-NEGOTIABLE): User follows a STRICT JAIN diet. ABSOLUTELY NO meat, fish, seafood, eggs, onion, garlic, potato, carrot, radish, ginger, or root vegetables."
            "eggetarian" ->
                "STRICT DIETARY RULE (NON-NEGOTIABLE): User is EGGETARIAN. Vegetarian ingredients and eggs are allowed, but ABSOLUTELY NO chicken, mutton, lamb, fish, prawns, seafood, or meat."
            else ->
                "User Diet: $effectiveDiet"
        }

        val promptContext = buildString {
            appendLine("Target Meal: $mealType")
            appendLine("Maximum Cooking Time: $maxTimeMinutes minutes")
            appendLine("Desired Spice Level: $spiceLevel")
            appendLine("User Diet: $effectiveDiet")
            appendLine(dietRule)

            if (profile != null) {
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
                appendLine("Cookware: Kadhai, Pan, Tawa, Pressure Cooker")
            }

            if (excludeRecipeNames.isNotEmpty()) {
                appendLine("Previously Shown Recipes (DO NOT REPEAT ANY OF THESE — provide fresh, different dishes): ${excludeRecipeNames.joinToString(", ")}")
            }
            if (variationSeed > 0) {
                appendLine("Refresh Variation #$variationSeed: Choose different regional combinations and distinct main ingredients than prior suggestions.")
            }
        }

        val fbResult = firebaseProvider.proposeRecipes(promptContext, count = targetCount)
        val aiProposals = if (fbResult.isSuccess && fbResult.getOrNull()?.isNotEmpty() == true) {
            fbResult.getOrNull().orEmpty()
        } else {
            val fbError = fbResult.exceptionOrNull()
            Log.w(TAG, "Firebase AI Recipe generation failed: ${fbError?.message}. Falling back to direct Gemini API key...", fbError)

            val directResult = directProvider.proposeRecipes(promptContext, count = targetCount)
            if (directResult.isSuccess && directResult.getOrNull()?.isNotEmpty() == true) {
                directResult.getOrNull().orEmpty()
            } else {
                val directError = directResult.exceptionOrNull()
                Log.w(TAG, "Direct Gemini Recipe generation failed (${directError?.message}). Using deterministic ICMR recipe synthesis.")
                emptyList()
            }
        }

        val normalizedExcluded = excludeRecipeNames.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        val seenNames = mutableSetOf<String>()

        // Validate AI proposals and strictly discard BLOCKED (non-veg / allergen / incompatible) recipes
        val validAiRecipes = aiProposals
            .map { proposal ->
                DeterministicValidationEngine.validateRecipe(proposal, profile).copy(mealType = mealType)
            }
            .filter { it.validationStatus != ValidationStatus.BLOCKED }
            .filter { recipe ->
                val key = recipe.name.trim().lowercase(Locale.ROOT)
                seenNames.add(key)
            }

        // On refresh, prefer AI recipes that weren't just shown
        val preferredAiRecipes = if (normalizedExcluded.isNotEmpty()) {
            val fresh = validAiRecipes.filter { it.name.trim().lowercase(Locale.ROOT) !in normalizedExcluded }
            fresh.ifEmpty { validAiRecipes }
        } else {
            validAiRecipes
        }.toMutableList()

        // Guarantee at least [targetCount] compliant, distinct recipes by topping up deterministically
        if (preferredAiRecipes.size < targetCount) {
            val combinedExclude = excludeRecipeNames + preferredAiRecipes.map { it.name }
            val topUp = buildDeterministicPersonalizedRecipes(
                profile = profile,
                mealType = mealType,
                maxTimeMinutes = maxTimeMinutes,
                spiceLevel = spiceLevel,
                excludeRecipeNames = combinedExclude,
                variationSeed = variationSeed,
                desiredCount = targetCount
            )
            for (candidate in topUp) {
                if (preferredAiRecipes.size >= targetCount) break
                val key = candidate.name.trim().lowercase(Locale.ROOT)
                if (preferredAiRecipes.none { it.name.trim().lowercase(Locale.ROOT) == key }) {
                    preferredAiRecipes.add(candidate)
                }
            }
        }

        return Result.success(preferredAiRecipes.take(targetCount))
    }

    /**
     * Synthesizes [desiredCount] personalized, ICMR-validated recipes strictly compliant with
     * the user's dietary pattern and allergies. Never returns BLOCKED (non-veg / allergen) recipes.
     * Supports excluding previously shown recipes and rotating across refreshes via [variationSeed].
     */
    fun buildDeterministicPersonalizedRecipes(
        profile: UserProfileEntity?,
        mealType: String = "Lunch",
        maxTimeMinutes: Int = 30,
        spiceLevel: String = "Medium",
        excludeRecipeNames: Set<String> = emptySet(),
        variationSeed: Int = 0,
        desiredCount: Int = 4
    ): List<ValidatedRecipe> {
        val normalizedExcluded = excludeRecipeNames.map { it.trim().lowercase(Locale.ROOT) }.toSet()

        val candidates = PreloadedData.recipes.map { entity ->
            val adjusted = entity.copy(
                spiceLevel = spiceLevel.ifBlank { entity.spiceLevel }
            )
            convertRecipeEntityToValidatedRecipe(adjusted, profile)
        }

        // Strict fail-closed diet & allergen gate: NEVER include BLOCKED recipes
        val safeCandidates = candidates.filter { it.validationStatus != ValidationStatus.BLOCKED }
        if (safeCandidates.isEmpty()) return emptyList()

        val baseSorted = safeCandidates.sortedWith(
            compareByDescending<ValidatedRecipe> {
                it.isApproved
            }.thenByDescending {
                it.mealType.equals(mealType, ignoreCase = true)
            }.thenByDescending {
                (it.prepTimeMinutes + it.cookTimeMinutes) <= maxTimeMinutes
            }.thenByDescending {
                it.pantryMatchPercent
            }.thenBy {
                it.name
            }
        )

        val freshCandidates = baseSorted.filter {
            it.name.trim().lowercase(Locale.ROOT) !in normalizedExcluded
        }
        val previouslyShown = baseSorted.filter {
            it.name.trim().lowercase(Locale.ROOT) in normalizedExcluded
        }

        val orderedPool = if (freshCandidates.isNotEmpty()) {
            val rotatedFresh = if (variationSeed > 0 && freshCandidates.size > 1) {
                val shift = (variationSeed - 1) % freshCandidates.size
                freshCandidates.drop(shift) + freshCandidates.take(shift)
            } else {
                freshCandidates
            }
            rotatedFresh + previouslyShown
        } else {
            val shift = if (baseSorted.size > 1) variationSeed % baseSorted.size else 0
            baseSorted.drop(shift) + baseSorted.take(shift)
        }

        return orderedPool.take(desiredCount)
    }

    /**
     * Picks a single fresh, diet-compliant replacement recipe not present in [excludeRecipeNames].
     */
    fun pickReplacementRecipe(
        profile: UserProfileEntity?,
        mealType: String = "Lunch",
        maxTimeMinutes: Int = 30,
        spiceLevel: String = "Medium",
        excludeRecipeNames: Set<String>,
        variationSeed: Int = 1
    ): ValidatedRecipe? {
        val candidates = buildDeterministicPersonalizedRecipes(
            profile = profile,
            mealType = mealType,
            maxTimeMinutes = maxTimeMinutes,
            spiceLevel = spiceLevel,
            excludeRecipeNames = excludeRecipeNames,
            variationSeed = variationSeed,
            desiredCount = 1
        )
        return candidates.firstOrNull()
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
            appendLine(
                if (languageCode.equals("hi", ignoreCase = true)) {
                    "Preferred Response Language: Hindi (हिन्दी). Answer the user's question directly in natural Hindi."
                } else {
                    "Preferred Response Language: English. Answer the user's question directly, specifically, and concisely."
                }
            )
            if (profile != null) {
                appendLine("Diet: ${profile.dietaryPattern}")
                if (profile.allergies.isNotBlank()) appendLine("Allergies: ${profile.allergies}")
                if (profile.exclusions.isNotBlank()) appendLine("Exclusions: ${profile.exclusions}")
                if (profile.regionalPreferences.isNotBlank()) appendLine("Regional Preferences: ${profile.regionalPreferences}")
                if (profile.goals.isNotBlank()) appendLine("Wellness Goals: ${profile.goals}")
                if (profile.confirmedPantry.isNotBlank()) appendLine("Pantry: ${profile.confirmedPantry}")
            }
        }

        val fbResult = firebaseProvider.sendConversationalMessage(history, query, context)
        if (fbResult.isSuccess) {
            return fbResult
        }

        val fbError = fbResult.exceptionOrNull()
        Log.w(TAG, "Firebase AI Chat failed: ${fbError?.message}", fbError)

        val hasCustomRestKey = GeminiApiKeyManager.getEffectiveApiKey(this.context).startsWith("AIza")
        val directResult = if (hasCustomRestKey) {
            directProvider.sendConversationalMessage(history, query, context).also { res ->
                if (res.isSuccess) return res
            }
        } else {
            null
        }

        val directError = directResult?.exceptionOrNull()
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
            appendLine("=== MINDFUL VOICE AI CONTEXT (ACTIVE RECIPE DETAILS) ===")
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
                appendLine("Respond in warm, conversational Hindi (हिन्दी). Keep the response concise (2 to 4 spoken sentences) so it sounds natural when read aloud by Mindful Voice AI. Do NOT use markdown bullets, asterisks, or hashtags. Focus on practical Indian kitchen tips, safe ingredient substitutions, and Ayurvedic balance.")
            } else {
                appendLine("Respond in warm, conversational English. Keep the response concise (2 to 4 spoken sentences) so it sounds natural when read aloud by Mindful Voice AI. Do NOT use markdown bullets, asterisks, or hashtags. Focus on practical Indian kitchen tips, safe ingredient substitutions, and Ayurvedic balance.")
            }
        }
    }

    fun buildGeneralVoiceContext(
        profile: UserProfileEntity?,
        languageCode: String = "en"
    ): String {
        return buildString {
            appendLine("=== MINDFUL VOICE AI CONTEXT (GENERAL NUTRITION & CULINARY Q&A) ===")
            appendLine("Answer the user's spoken or typed question directly, accurately, and specifically.")
            if (profile != null) {
                appendLine("Dietary Pattern: ${profile.dietaryPattern}")
                if (profile.allergies.isNotBlank()) {
                    appendLine("DECLARED ALLERGENS (STRICTLY FORBIDDEN): ${profile.allergies}")
                }
                if (profile.exclusions.isNotBlank()) {
                    appendLine("Excluded Ingredients: ${profile.exclusions}")
                }
                if (profile.regionalPreferences.isNotBlank()) {
                    appendLine("Regional Preferences: ${profile.regionalPreferences}")
                }
                appendLine("Preferred Spice Level: ${profile.spiceLevel}")
                if (profile.goals.isNotBlank()) {
                    appendLine("Wellness Goals: ${profile.goals}")
                }
                if (profile.confirmedPantry.isNotBlank()) {
                    appendLine("Available Pantry: ${profile.confirmedPantry}")
                }
            }
            appendLine()
            appendLine("=== VOICE RESPONSE GUIDELINES ===")
            if (languageCode.lowercase() == "hi") {
                appendLine("Respond directly to the user's question in warm, conversational Hindi (हिन्दी). Keep the response clear and concise (2 to 4 spoken sentences) so it sounds natural when read aloud. Do NOT use markdown bullets, asterisks, or hashtags.")
            } else {
                appendLine("Respond directly to the user's question in warm, conversational English. Keep the response clear and concise (2 to 4 spoken sentences) so it sounds natural when read aloud. Do NOT use markdown bullets, asterisks, or hashtags.")
            }
        }
    }

    /**
     * Executes general Mindful Voice AI Q&A without forcing answers to be about a specific recipe.
     */
    suspend fun voiceChatGeneral(
        history: List<ChatMessage>,
        query: String,
        profile: UserProfileEntity?,
        languageCode: String = "en"
    ): Result<String> {
        val generalContext = buildGeneralVoiceContext(profile, languageCode)
        val fbResult = try {
            kotlinx.coroutines.withTimeout(45_000L) {
                firebaseProvider.sendConversationalMessage(history, query, generalContext)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (e !is kotlinx.coroutines.TimeoutCancellationException) throw e
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }

        val rawResult = if (fbResult.isSuccess) {
            fbResult
        } else {
            val hasCustomRestKey = GeminiApiKeyManager.getEffectiveApiKey(context).startsWith("AIza")
            if (hasCustomRestKey) {
                directProvider.sendConversationalMessage(history, query, generalContext)
            } else {
                fbResult
            }
        }

        return rawResult.map { reply ->
            reply.replace(Regex("[*#_`~]+"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }

    /**
     * Executes interactive Mindful Voice AI chat grounded in a specific [recipe].
     */
    suspend fun voiceChatWithChef(
        recipe: ValidatedRecipe,
        history: List<ChatMessage>,
        query: String,
        profile: UserProfileEntity?,
        languageCode: String = "en"
    ): Result<String> {
        val recipeContext = buildRecipeVoiceContext(recipe, profile, languageCode)

        val fbResult = try {
            kotlinx.coroutines.withTimeout(45_000L) {
                firebaseProvider.sendConversationalMessage(history, query, recipeContext)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (e !is kotlinx.coroutines.TimeoutCancellationException) throw e
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }

        val rawResult = if (fbResult.isSuccess) {
            fbResult
        } else {
            val hasCustomRestKey = GeminiApiKeyManager.getEffectiveApiKey(context).startsWith("AIza")
            if (hasCustomRestKey) {
                directProvider.sendConversationalMessage(history, query, recipeContext)
            } else {
                fbResult
            }
        }

        return rawResult.map { reply ->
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

