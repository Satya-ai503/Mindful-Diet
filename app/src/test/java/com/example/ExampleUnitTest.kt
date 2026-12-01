package com.example

import com.example.data.local.PreloadedData
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.FitVerdict
import com.example.domain.FoodFitEngine
import com.example.domain.NutritionCalculator
import com.example.domain.RecipeRecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testHouseholdPortionGramsCalculation() {
        val rotiFood = PreloadedData.foods.first { it.foodId == "food_roti" }
        val rotiGrams = NutritionCalculator.calculateGrams(rotiFood, 2f, "Roti")
        assertEquals(60f, rotiGrams, 0.1f)

        val dalFood = PreloadedData.foods.first { it.foodId == "food_moong_dal" }
        val dalGrams = NutritionCalculator.calculateGrams(dalFood, 1f, "Katori")
        assertEquals(180f, dalGrams, 0.1f)

        val directGrams = NutritionCalculator.calculateGrams(null, 150f, "Gram")
        assertEquals(150f, directGrams, 0.1f)
    }

    @Test
    fun testNutritionCalculationAccuracy() {
        val rotiFood = PreloadedData.foods.first { it.foodId == "food_roti" }
        // 2 Rotis = 60g. Per 100g = 283.3 kcal, 10g protein.
        // For 60g: ~170 kcal, ~6g protein
        val nutrition = NutritionCalculator.calculateNutrition(rotiFood, 2f, "Roti")
        assertEquals(60f, nutrition.calculatedGrams, 0.1f)
        assertNotNull(nutrition.calories)
        assertTrue(nutrition.calories!! in 165f..175f)
        assertTrue(nutrition.protein!! in 5.8f..6.2f)
    }

    @Test
    fun testCalorieEstimationWithMissingData() {
        // Missing age/height/weight should return unavailable without inventing numbers
        val result = NutritionCalculator.estimateDailyCalorieNeed(
            age = null,
            heightCm = 175f,
            weightKg = 70f,
            activityLevel = "Lightly Active",
            goals = "Balanced eating"
        )
        assertFalse(result.isAvailable)
        assertNull(result.estimatedCalories)
        assertTrue(result.methodExplanation.contains("Personalized estimate unavailable"))
    }

    @Test
    fun testCalorieEstimationWithValidData() {
        // 25 yrs, 175 cm, 70 kg, Lightly Active
        val result = NutritionCalculator.estimateDailyCalorieNeed(
            age = 25,
            heightCm = 175f,
            weightKg = 70f,
            activityLevel = "Lightly Active",
            goals = "Balanced eating"
        )
        assertTrue(result.isAvailable)
        assertNotNull(result.estimatedCalories)
        assertTrue(result.estimatedCalories!! > 1500)
    }

    @Test
    fun testFoodFitAllergenDetection() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "Peanuts,Mustard",
            dietaryPattern = "Vegetarian"
        )
        // Poha contains peanuts and mustard in preloaded dataset
        val poha = PreloadedData.foods.first { it.foodId == "food_poha" }
        val assessment = FoodFitEngine.assessFood(poha, profile)
        assertEquals(FitVerdict.CHECK_FIRST, assessment.verdict)
        assertNotNull(assessment.allergenWarning)
    }

    @Test
    fun testRecipeAllergyExclusion() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "Dairy",
            dietaryPattern = "Vegetarian"
        )
        val palakPaneerRecipe = PreloadedData.recipes.first { it.recipeId == "rec_palak_paneer" }
        val evaluation = RecipeRecommendationEngine.evaluateRecipe(palakPaneerRecipe, profile)
        assertFalse(evaluation.isSuitable)
        assertTrue(evaluation.reasonBlocked?.contains("Contains declared allergen: Dairy") == true)
    }

    @Test
    fun testRecipeDietaryVeganExclusion() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "",
            dietaryPattern = "Vegan"
        )
        val eggBhurji = PreloadedData.recipes.first { it.recipeId == "rec_egg_bhurji_roti" }
        val evaluation = RecipeRecommendationEngine.evaluateRecipe(eggBhurji, profile)
        assertFalse(evaluation.isSuitable)
    }

    @Test
    fun testAiDeterministicValidationAllergenDetection() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "Gluten",
            dietaryPattern = "Vegetarian"
        )
        val proposal = com.example.domain.ai.AiFoodFitProposal(
            dishName = "Atta Halwa",
            identifiedIngredients = listOf("Whole wheat flour (Atta)", "Ghee", "Sugar"),
            unknownOrUncertainIngredients = emptyList(),
            intendedCategory = "Dessert",
            ayurvedicDoshaTendency = "Kapha-increasing",
            culinaryNotes = "Traditional Punjabi kada prashad.",
            proposedAdjustments = listOf("Substitute with almond flour for gluten-free")
        )
        val assessment = com.example.domain.ai.DeterministicValidationEngine.validateFoodFit(
            query = "Atta Halwa",
            proposal = proposal,
            profile = profile
        )
        assertEquals(FitVerdict.CHECK_FIRST, assessment.verdict)
        assertTrue(assessment.bulletPoints.any { it.contains("Gluten", ignoreCase = true) })
    }

    @Test
    fun testAiDeterministicValidationJainRootVegetables() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "",
            dietaryPattern = "Jain"
        )
        val proposal = com.example.domain.ai.AiFoodFitProposal(
            dishName = "Aloo Gobi",
            identifiedIngredients = listOf("Potato (Aloo)", "Cauliflower", "Ginger", "Turmeric"),
            unknownOrUncertainIngredients = emptyList(),
            intendedCategory = "Main",
            ayurvedicDoshaTendency = "Vata-increasing",
            culinaryNotes = "North Indian classic curry.",
            proposedAdjustments = listOf("Substitute raw banana for potato")
        )
        val assessment = com.example.domain.ai.DeterministicValidationEngine.validateFoodFit(
            query = "Aloo Gobi",
            proposal = proposal,
            profile = profile
        )
        assertEquals(FitVerdict.CHECK_FIRST, assessment.verdict)
        assertTrue(assessment.bulletPoints.any { it.contains("root vegetables", ignoreCase = true) })
    }

    @Test
    fun testAiDeterministicRecipeNutritionCalculation() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "",
            dietaryPattern = "Vegetarian",
            confirmedPantry = "Moong Dal,Turmeric,Ghee,Salt",
            confirmedEquipment = "Pressure Cooker,Pan"
        )
        val recipeProposal = com.example.domain.ai.AiRecipeProposal(
            name = "Moong Dal Khichdi",
            description = "Nourishing comfort food.",
            ingredients = listOf(
                com.example.domain.ai.AiIngredientItem(
                    name = "Yellow Moong Dal (Tadka)",
                    quantity = 1f,
                    unit = "Katori" // 180g -> ~150 kcal
                ),
                com.example.domain.ai.AiIngredientItem(
                    name = "Steamed Basmati Rice",
                    quantity = 1f,
                    unit = "Katori" // 150g -> ~195 kcal
                )
            ),
            cookware = listOf("Pressure Cooker"),
            instructions = listOf("Wash dal and rice", "Pressure cook for 3 whistles"),
            prepTimeMinutes = 10,
            cookTimeMinutes = 20,
            servings = 2,
            regionalCuisine = "Traditional",
            spiceLevel = "Mild",
            suggestedSubstitutions = emptyList()
        )
        val validated = com.example.domain.ai.DeterministicValidationEngine.validateRecipe(
            proposal = recipeProposal,
            profile = profile
        )

        assertEquals(com.example.domain.ai.ValidationStatus.APPROVED, validated.validationStatus)
        assertTrue(validated.isApproved)
        assertNotNull(validated.caloriesPerServing)
        // Total ~345 kcal for 2 servings -> ~172.5 kcal per serving
        assertTrue(validated.caloriesPerServing!! in 150f..200f)
        assertNotNull(validated.proteinPerServing)
        assertTrue(validated.proteinPerServing!! > 0f)
    }

    @Test
    fun testGeminiConfigServiceValues() {
        assertEquals("gemini-4-argon", com.example.domain.ai.GeminiConfigService.PRIMARY_MODEL)
        assertEquals("gemini-3.8-flash", com.example.domain.ai.GeminiConfigService.FALLBACK_MODEL)
        assertEquals("gemini-4-hydrogen", com.example.domain.ai.GeminiConfigService.SECONDARY_FALLBACK_MODEL)
        assertEquals(
            listOf("gemini-3.8-flash", "gemini-4-hydrogen"),
            com.example.domain.ai.GeminiConfigService.BACKUP_MODELS
        )
        assertEquals(
            listOf("gemini-4-argon", "gemini-3.8-flash", "gemini-4-hydrogen"),
            com.example.domain.ai.GeminiConfigService.MODEL_CHAIN
        )
        assertEquals("gemini-4-argon", com.example.domain.ai.GeminiConfigService.CONVERSATIONAL_MODEL)
        assertEquals(60_000L, com.example.domain.ai.GeminiConfigService.TIMEOUT_MILLIS)
    }

    @Test
    fun testIngredientSubstitutionEngineJainDiff() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "",
            dietaryPattern = "Jain",
            confirmedPantry = "Raw Banana,Turmeric,Ghee"
        )
        val diff = com.example.domain.ai.IngredientSubstitutionEngine.findSubstitution("potato", profile)
        assertNotNull(diff)
        assertEquals("potato", diff!!.originalIngredient)
        assertTrue(diff.substitutedIngredient.contains("Raw Banana", ignoreCase = true))
        assertTrue(diff.reason.contains("Jain-compliant", ignoreCase = true))
    }

    @Test
    fun testDeterministicEngineR01BlockedAllergenInSubstitution() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "Gluten",
            dietaryPattern = "Vegetarian",
            confirmedPantry = ""
        )
        val proposal = com.example.domain.ai.AiRecipeProposal(
            name = "Roti",
            description = "Wheat bread",
            ingredients = listOf(
                com.example.domain.ai.AiIngredientItem(
                    name = "Whole Wheat Flour (Atta)",
                    quantity = 60f,
                    unit = "g"
                )
            ),
            cookware = listOf("Tawa"),
            instructions = listOf("Knead dough", "Roast on tawa"),
            prepTimeMinutes = 10,
            cookTimeMinutes = 10,
            servings = 1,
            regionalCuisine = "North Indian",
            spiceLevel = "Mild",
            suggestedSubstitutions = emptyList()
        )
        val validated = com.example.domain.ai.DeterministicValidationEngine.validateRecipe(proposal, profile)
        assertEquals(com.example.domain.ai.ValidationStatus.BLOCKED, validated.validationStatus)
        assertFalse(validated.isApproved)
    }

    @Test
    fun testJsonMarkdownFenceSanitizationAndParsing() {
        val markdownFencedJson = """
            ```json
            {
              "dishName": "Palak Paneer",
              "identifiedIngredients": ["Spinach", "Paneer", "Garam Masala"],
              "unknownOrUncertainIngredients": [],
              "intendedCategory": "Main",
              "ayurvedicDoshaTendency": "Pitta-pacifying",
              "culinaryNotes": "Traditional paneer dish.",
              "proposedAdjustments": ["Use tofu for vegan"]
            }
            ```
        """.trimIndent()

        var cleaned = markdownFencedJson.trim()
        if (cleaned.startsWith("```json", ignoreCase = true)) cleaned = cleaned.removePrefix("```json")
        if (cleaned.endsWith("```")) cleaned = cleaned.removeSuffix("```")
        cleaned = cleaned.trim()

        assertTrue(cleaned.startsWith("{"))
        assertTrue(cleaned.endsWith("}"))
        assertTrue(cleaned.contains("\"dishName\": \"Palak Paneer\""))
        assertFalse(cleaned.contains("```"))
    }

    @Test
    fun testFailClosedWhenQueryIsAmbiguous() {
        val profile = UserProfileEntity(userId = "u1", dietaryPattern = "Vegetarian")
        val ambiguousProposal = com.example.domain.ai.AiFoodFitProposal(
            dishName = "Mystery Soup",
            identifiedIngredients = emptyList(),
            unknownOrUncertainIngredients = listOf("Unknown stock", "Unspecified broth"),
            intendedCategory = "Soup",
            ayurvedicDoshaTendency = "Unknown",
            culinaryNotes = "Unknown ingredients",
            proposedAdjustments = emptyList()
        )
        val verdict = com.example.domain.ai.DeterministicValidationEngine.validateFoodFit(
            query = "Mystery Soup",
            proposal = ambiguousProposal,
            profile = profile
        )
        // Must fail closed to CHECK_FIRST
        assertEquals(FitVerdict.CHECK_FIRST, verdict.verdict)
        assertTrue(verdict.bulletPoints.any { it.contains("Uncertain", ignoreCase = true) || it.contains("Unknown", ignoreCase = true) })
    }

    @Test
    fun testLanguageSelectionAndFallback() {
        assertEquals(com.example.ui.i18n.AppLanguage.HINDI, com.example.ui.i18n.AppLanguage.fromCode("hi"))
        assertEquals(com.example.ui.i18n.AppLanguage.HINDI, com.example.ui.i18n.AppLanguage.fromCode("HI"))
        assertEquals(com.example.ui.i18n.AppLanguage.ENGLISH, com.example.ui.i18n.AppLanguage.fromCode("en"))
        assertEquals(com.example.ui.i18n.AppLanguage.ENGLISH, com.example.ui.i18n.AppLanguage.fromCode("fr"))
        assertEquals(com.example.ui.i18n.AppLanguage.ENGLISH, com.example.ui.i18n.AppLanguage.fromCode(null))
    }

    @Test
    fun testHindiAndEnglishStringsCompleteness() {
        val en = com.example.ui.i18n.EnglishStrings
        val hi = com.example.ui.i18n.HindiStrings

        assertEquals(com.example.ui.i18n.AppLanguage.ENGLISH, en.language)
        assertEquals(com.example.ui.i18n.AppLanguage.HINDI, hi.language)

        assertEquals("Ahar Kosh", en.appName)
        assertEquals("आहार कोष", hi.appName)

        assertEquals("Home", en.navHome)
        assertEquals("होम", hi.navHome)

        assertEquals("Meals", en.navMeals)
        assertEquals("भोजन", hi.navMeals)

        assertEquals("AI Studio", en.navAiStudio)
        assertEquals("एआई स्टूडियो", hi.navAiStudio)

        assertTrue(hi.appTagline.isNotBlank())
        assertTrue(hi.goodFitBadge.isNotBlank())
        assertTrue(hi.couldAdjustBadge.isNotBlank())
        assertTrue(hi.checkFirstBadge.isNotBlank())
        assertTrue(hi.geminiApiKeyLabel.isNotBlank())
        assertTrue(en.geminiApiKeyLabel.isNotBlank())
    }

    @Test
    fun testGeminiApiKeyManagerOverride() {
        com.example.domain.ai.GeminiApiKeyManager.setInMemoryKey("test_api_key_12345")
        assertEquals("test_api_key_12345", com.example.domain.ai.GeminiApiKeyManager.getEffectiveApiKey(null))
        assertTrue(com.example.domain.ai.GeminiApiKeyManager.hasValidKey(null))

        com.example.domain.ai.GeminiApiKeyManager.setInMemoryKey(null)
    }

    @Test
    fun testAiOrchestratorFallbackWhenFirebaseAiFails() = kotlinx.coroutines.runBlocking {
        // Mock failing Firebase provider with App Check error
        val failingFirebaseProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest): Result<com.example.domain.ai.AiFoodFitProposal> {
                return Result.failure(Exception("Firebase App Check token is invalid."))
            }
            override suspend fun proposeRecipes(promptContext: String, count: Int): Result<List<com.example.domain.ai.AiRecipeProposal>> {
                return Result.failure(Exception("Firebase App Check token is invalid."))
            }
            override suspend fun sendConversationalMessage(history: List<com.example.domain.ai.ChatMessage>, prompt: String, context: String): Result<String> {
                return Result.failure(Exception("Firebase App Check token is invalid."))
            }
        }

        // Mock successful Direct Gemini provider (using Gemini API Key)
        val successfulDirectProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest): Result<com.example.domain.ai.AiFoodFitProposal> {
                return Result.success(
                    com.example.domain.ai.AiFoodFitProposal(
                        dishName = "Moong Dal",
                        identifiedIngredients = listOf("Moong Dal", "Turmeric"),
                        unknownOrUncertainIngredients = emptyList(),
                        intendedCategory = "Main",
                        ayurvedicDoshaTendency = "Tridoshic",
                        culinaryNotes = "Digestible dal",
                        proposedAdjustments = emptyList()
                    )
                )
            }
            override suspend fun proposeRecipes(promptContext: String, count: Int): Result<List<com.example.domain.ai.AiRecipeProposal>> {
                return Result.success(emptyList())
            }
            override suspend fun sendConversationalMessage(history: List<com.example.domain.ai.ChatMessage>, prompt: String, context: String): Result<String> {
                return Result.success("Namaste! Here is your guidance.")
            }
        }

        val orchestrator = com.example.domain.ai.AiOrchestrator(
            context = null,
            firebaseProvider = failingFirebaseProvider,
            directProvider = successfulDirectProvider
        )

        val result = orchestrator.assessFoodFit("Moong Dal", null)
        assertTrue(result.isSuccess)
        val (assessment, proposal) = result.getOrThrow()
        assertEquals("Moong Dal", proposal.dishName)
        assertEquals(FitVerdict.GOOD_FIT, assessment.verdict)
    }

    @Test
    fun testAiJsonParsersFoodFitAndRecipes() {
        val sampleFoodFitJson = """
            {
              "dishName": "Khichdi",
              "identifiedIngredients": ["Rice", "Moong Dal", "Ghee"],
              "unknownOrUncertainIngredients": [],
              "intendedCategory": "Main",
              "ayurvedicDoshaTendency": "Tridoshic",
              "culinaryNotes": "Healing meal.",
              "proposedAdjustments": []
            }
        """.trimIndent()
        val parsedFit = com.example.domain.ai.AiJsonParsers.parseFoodFitJson(sampleFoodFitJson, "Khichdi")
        assertTrue(parsedFit.isSuccess)
        assertEquals("Khichdi", parsedFit.getOrThrow().dishName)
        assertEquals(3, parsedFit.getOrThrow().identifiedIngredients.size)

        val sampleRecipesJson = """
            {
              "recipes": [
                {
                  "name": "Moong Dal Soup",
                  "description": "Light soup",
                  "prepTimeMinutes": 5,
                  "cookTimeMinutes": 15,
                  "servings": 2,
                  "regionalCuisine": "Indian",
                  "spiceLevel": "Mild",
                  "cookware": ["Pot"],
                  "instructions": ["Boil dal", "Season and serve"],
                  "suggestedSubstitutions": [],
                  "ingredients": [
                    { "name": "Moong Dal", "quantity": 100, "unit": "g" }
                  ]
                }
              ]
            }
        """.trimIndent()
        val parsedRecipes = com.example.domain.ai.AiJsonParsers.parseRecipesJson(sampleRecipesJson, 3)
        assertTrue(parsedRecipes.isSuccess)
        assertEquals(1, parsedRecipes.getOrThrow().size)
        assertEquals("Moong Dal Soup", parsedRecipes.getOrThrow()[0].name)
    }

    @Test
    fun testFeedbackEntityAndSampleCommunityFeedbacks() {
        val samples = com.example.data.local.PreloadedData.sampleFeedbacks
        assertTrue(samples.isNotEmpty())
        assertEquals(4, samples.size)
        samples.forEach { fb ->
            assertTrue(fb.id.isNotBlank())
            assertTrue(fb.title.isNotBlank())
            assertTrue(fb.comment.isNotBlank())
            assertTrue(fb.rating in 1..5)
            assertTrue(fb.category.isNotBlank())
        }
    }

    @Test
    fun testHeightFeetInchesConversion() {
        // 5 ft 11 in -> 71 in * 2.54 = 180.34 cm -> 180.3 cm
        val cm1 = NutritionCalculator.feetInchesToCm("5", "11")
        assertNotNull(cm1)
        assertEquals(180.3f, cm1!!, 0.1f)

        // Convert back from cm to ft & in
        val (ft1, in1) = NutritionCalculator.cmToFeetInches(180.3f)
        assertEquals("5", ft1)
        assertEquals("11", in1)

        // 5 ft 0 in -> 60 in * 2.54 = 152.4 cm
        val cm2 = NutritionCalculator.feetInchesToCm("5", "0")
        assertNotNull(cm2)
        assertEquals(152.4f, cm2!!, 0.1f)

        val (ft2, in2) = NutritionCalculator.cmToFeetInches(152.4f)
        assertEquals("5", ft2)
        assertEquals("0", in2)

        // 6 ft 2 in -> 74 in * 2.54 = 187.96 -> 188.0 cm
        val cm3 = NutritionCalculator.feetInchesToCm("6", "2")
        assertNotNull(cm3)
        assertEquals(188.0f, cm3!!, 0.1f)

        // Empty/null handling
        assertNull(NutritionCalculator.feetInchesToCm("", ""))
        assertNull(NutritionCalculator.feetInchesToCm("  ", "  "))
        assertEquals("" to "", NutritionCalculator.cmToFeetInches(null))
        assertEquals("" to "", NutritionCalculator.cmToFeetInches(-5f))
    }

    @Test
    fun testOmniVoiceRecipeContextAndStrings() {
        val en = com.example.ui.i18n.EnglishStrings
        val hi = com.example.ui.i18n.HindiStrings

        assertEquals("Mindful Voice AI", en.omniVoiceTitle)
        assertEquals("माइंडफुल वॉइस एआई", hi.omniVoiceTitle)
        assertEquals("Mindful Voice AI", en.omniVoiceAskChefBtn)
        assertEquals("माइंडफुल वॉइस एआई", hi.omniVoiceAskChefBtn)
        assertEquals("gemini-3.1-flash-tts-preview", com.example.domain.ai.GeminiConfigService.TTS_MODEL)

        val proposal = com.example.domain.ai.AiRecipeProposal(
            name = "Moong Dal Khichdi",
            description = "Comforting Ayurvedic one-pot meal",
            ingredients = listOf(
                com.example.domain.ai.AiIngredientItem(name = "Moong Dal", quantity = 100f, unit = "g"),
                com.example.domain.ai.AiIngredientItem(name = "Ghee", quantity = 1f, unit = "tbsp")
            ),
            cookware = listOf("Pressure Cooker"),
            instructions = listOf("Wash dal and rice", "Pressure cook with turmeric and salt"),
            prepTimeMinutes = 10,
            cookTimeMinutes = 15,
            servings = 2,
            regionalCuisine = "North Indian",
            spiceLevel = "Mild",
            suggestedSubstitutions = listOf("Use mustard oil instead of ghee for vegan diet")
        )
        val profile = UserProfileEntity(
            userId = "u_voice",
            dietaryPattern = "Vegetarian",
            allergies = "Peanuts",
            exclusions = "Onion",
            spiceLevel = "Mild",
            confirmedPantry = "Moong Dal,Rice,Ghee",
            confirmedEquipment = "Pressure Cooker"
        )
        val validatedRecipe = com.example.domain.ai.DeterministicValidationEngine.validateRecipe(proposal, profile)
        val orchestrator = com.example.domain.ai.AiOrchestrator()

        val enContext = orchestrator.buildRecipeVoiceContext(validatedRecipe, profile, "en")
        assertTrue(enContext.contains("Moong Dal Khichdi"))
        assertTrue(enContext.contains("Peanuts"))
        assertTrue(enContext.contains("Pressure Cooker"))
        assertTrue(enContext.contains("Respond in warm, conversational English"))

        val hiContext = orchestrator.buildRecipeVoiceContext(validatedRecipe, profile, "hi")
        assertTrue(hiContext.contains("Moong Dal Khichdi"))
        assertTrue(hiContext.contains("Respond in warm, conversational Hindi"))
    }

    @Test
    fun testOmniVoiceApiKeyIntegration() {
        val manager = com.example.domain.ai.OmniVoiceApiKeyManager
        // 1. Verify default active key
        assertEquals("sk_test_bea71aef4c7d4d2f860bbfb2d1441dde", manager.DEFAULT_OMNI_VOICE_KEY)
        assertEquals("sk_test_bea71aef4c7d4d2f860bbfb2d1441dde", manager.getEffectiveApiKey(null))
        assertTrue(manager.hasValidKey(null))
        assertTrue(manager.isAssistantEnabled(null))

        // 2. Verify masking
        val masked = manager.maskApiKey("sk_test_bea71aef4c7d4d2f860bbfb2d1441dde")
        assertEquals("sk_test_••••••••1dde", masked)

        // 3. Test in-memory override
        manager.setInMemoryKey("sk_test_custom_override_key_9999")
        assertEquals("sk_test_custom_override_key_9999", manager.getEffectiveApiKey(null))
        assertEquals("sk_test_••••••••9999", manager.getDisplayMaskedKey(null))

        // Reset
        manager.setInMemoryKey(null)
        assertEquals("sk_test_bea71aef4c7d4d2f860bbfb2d1441dde", manager.getEffectiveApiKey(null))
    }

    @Test
    fun testOmniVoiceEndToEndRecipeAndChefFallback() = kotlinx.coroutines.runBlocking {
        val profile = UserProfileEntity(
            userId = "u_omni_e2e",
            dietaryPattern = "Vegetarian",
            spiceLevel = "Medium",
            confirmedPantry = "Moong Dal,Rice,Turmeric,Ghee",
            confirmedEquipment = "Pressure Cooker,Kadai"
        )
        val orchestrator = com.example.domain.ai.AiOrchestrator()

        val recipes = orchestrator.buildDeterministicPersonalizedRecipes(
            profile = profile,
            mealType = "Lunch",
            maxTimeMinutes = 30,
            spiceLevel = "Medium"
        )
        assertTrue(recipes.isNotEmpty())
        val firstRecipe = recipes.first()
        assertTrue(firstRecipe.name.isNotBlank())
        assertTrue(firstRecipe.ingredients.isNotEmpty())
        assertTrue(firstRecipe.instructions.isNotEmpty())

        val enSubReply = orchestrator.buildRecipeGroundedChefFallback(
            recipe = firstRecipe,
            query = "What can I substitute in this recipe?",
            profile = profile,
            languageCode = "en"
        )
        assertTrue(enSubReply.contains(firstRecipe.name))

        val hiAyurvedaReply = orchestrator.buildRecipeGroundedChefFallback(
            recipe = firstRecipe,
            query = "आयुर्वेद और पाचन लाभ बताएं",
            profile = profile,
            languageCode = "hi"
        )
        assertTrue(hiAyurvedaReply.contains(firstRecipe.name))
        assertTrue(hiAyurvedaReply.contains("आयुर्वेद"))
    }

    @Test
    fun testAiMealNutritionCalculationByQuantityAndUnit() {
        val units = NutritionCalculator.STANDARD_UNIT_OPTIONS
        assertTrue(units.contains("Katori"))
        assertTrue(units.contains("Roti"))
        assertTrue(units.contains("Piece"))
        assertTrue(units.contains("Cup"))
        assertTrue(units.contains("Plate"))
        assertTrue(units.contains("Gram (g)"))

        val dalEstimate = NutritionCalculator.estimateBaselineMealNutrition("Dal Tadka")
        val oneKatori = NutritionCalculator.calculateFromEstimate(dalEstimate, 1f, "Katori")
        val twoKatori = NutritionCalculator.calculateFromEstimate(dalEstimate, 2f, "Katori")

        assertNotNull(oneKatori.calories)
        assertNotNull(oneKatori.protein)
        assertNotNull(oneKatori.carbs)
        assertNotNull(oneKatori.fat)
        assertTrue(oneKatori.calories!! > 0f)
        assertEquals(oneKatori.calories!! * 2f, twoKatori.calories!!, 0.5f)
        assertEquals(oneKatori.protein!! * 2f, twoKatori.protein!!, 0.5f)
        assertEquals(oneKatori.carbs!! * 2f, twoKatori.carbs!!, 0.5f)
        assertEquals(oneKatori.fat!! * 2f, twoKatori.fat!!, 0.5f)

        val parsed = com.example.domain.ai.AiJsonParsers.parseMealNutritionJson(
            """{"mealName":"Paneer Tikka","category":"Dairy","caloriesPer100g":220.0,"proteinPer100g":14.0,"carbsPer100g":6.0,"fatPer100g":15.0,"fiberPer100g":1.5,"gramsPerDefaultUnit":150.0}""",
            "Paneer Tikka"
        ).getOrNull()
        assertNotNull(parsed)
        assertEquals(220.0f, parsed!!.caloriesPer100g, 0.01f)
    }

    @Test
    fun testFoodFitResilienceWhenCloudProvidersFail() = kotlinx.coroutines.runBlocking {
        val failingProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest): Result<com.example.domain.ai.AiFoodFitProposal> {
                return Result.failure(Exception("Gemini API Error (400): API key not valid. Please pass a valid API key."))
            }
            override suspend fun proposeRecipes(promptContext: String, count: Int): Result<List<com.example.domain.ai.AiRecipeProposal>> {
                return Result.failure(Exception("Gemini API Error (400): API key not valid."))
            }
            override suspend fun sendConversationalMessage(history: List<com.example.domain.ai.ChatMessage>, prompt: String, context: String): Result<String> {
                return Result.failure(Exception("Gemini API Error (400): API key not valid."))
            }
        }

        val orchestrator = com.example.domain.ai.AiOrchestrator(
            context = null,
            firebaseProvider = failingProvider,
            directProvider = failingProvider
        )

        val vegProfile = UserProfileEntity(userId = "u_veg", dietaryPattern = "Vegetarian", allergies = "")
        val biryaniVegResult = orchestrator.assessFoodFit("Chicken Biryani", vegProfile)
        assertTrue(biryaniVegResult.isSuccess)
        val (vegAssessment, vegProposal) = biryaniVegResult.getOrThrow()
        assertEquals("Chicken Biryani", vegProposal.dishName)
        assertEquals(FitVerdict.CHECK_FIRST, vegAssessment.verdict)
        assertTrue(vegProposal.identifiedIngredients.any { it.contains("Chicken", ignoreCase = true) })

        val omnivoreProfile = UserProfileEntity(userId = "u_omni", dietaryPattern = "Omnivore", allergies = "")
        val biryaniOmniResult = orchestrator.assessFoodFit("Chicken Biryani", omnivoreProfile)
        assertTrue(biryaniOmniResult.isSuccess)
        val (omniAssessment, _) = biryaniOmniResult.getOrThrow()
        assertEquals(FitVerdict.GOOD_FIT, omniAssessment.verdict)
    }

    @Test
    fun testVegetarianRecipeSynthesisBlocksNonVegReturnsFourAndRefreshes() = kotlinx.coroutines.runBlocking {
        // Simulate an AI provider returning only 2 recipes, one of which is non-veg (Chicken Curry) and one Egg Bhurji
        val nonVegAiProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest): Result<com.example.domain.ai.AiFoodFitProposal> {
                return Result.failure(Exception("Unused"))
            }

            override suspend fun proposeRecipes(promptContext: String, count: Int): Result<List<com.example.domain.ai.AiRecipeProposal>> {
                return Result.success(
                    listOf(
                        com.example.domain.ai.AiRecipeProposal(
                            name = "Butter Chicken Masala",
                            description = "Rich chicken gravy",
                            ingredients = listOf(
                                com.example.domain.ai.AiIngredientItem(name = "Chicken Breast", quantity = 200f, unit = "g"),
                                com.example.domain.ai.AiIngredientItem(name = "Tomato", quantity = 100f, unit = "g")
                            ),
                            cookware = listOf("Kadai"),
                            instructions = listOf("Cook chicken with spices"),
                            prepTimeMinutes = 10,
                            cookTimeMinutes = 20,
                            servings = 2,
                            regionalCuisine = "North Indian",
                            spiceLevel = "Medium",
                            suggestedSubstitutions = emptyList()
                        ),
                        com.example.domain.ai.AiRecipeProposal(
                            name = "Masala Egg Bhurji",
                            description = "Spiced scrambled eggs",
                            ingredients = listOf(
                                com.example.domain.ai.AiIngredientItem(name = "Farm Eggs", quantity = 2f, unit = "piece"),
                                com.example.domain.ai.AiIngredientItem(name = "Onion", quantity = 1f, unit = "piece")
                            ),
                            cookware = listOf("Kadai"),
                            instructions = listOf("Scramble eggs in kadai"),
                            prepTimeMinutes = 5,
                            cookTimeMinutes = 10,
                            servings = 1,
                            regionalCuisine = "North Indian",
                            spiceLevel = "Medium",
                            suggestedSubstitutions = emptyList()
                        )
                    )
                )
            }

            override suspend fun sendConversationalMessage(history: List<com.example.domain.ai.ChatMessage>, prompt: String, context: String): Result<String> {
                return Result.failure(Exception("Unused"))
            }
        }

        val vegProfile = UserProfileEntity(
            userId = "veg_user",
            dietaryPattern = "Vegetarian",
            allergies = "",
            confirmedEquipment = "Kadai,Tawa,Pressure Cooker"
        )
        val orchestrator = com.example.domain.ai.AiOrchestrator(
            context = null,
            firebaseProvider = nonVegAiProvider,
            directProvider = nonVegAiProvider
        )

        val firstBatch = orchestrator.generatePersonalizedRecipes(
            profile = vegProfile,
            mealType = "Lunch",
            maxTimeMinutes = 30,
            spiceLevel = "Medium"
        ).getOrThrow()

        // Must return 4 distinct recipes, and ZERO non-veg or egg recipes
        assertEquals(4, firstBatch.size)
        assertEquals(4, firstBatch.map { it.name }.distinct().size)
        firstBatch.forEach { recipe ->
            assertTrue(recipe.validationStatus != com.example.domain.ai.ValidationStatus.BLOCKED)
            assertFalse(com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood(recipe.name))
            assertFalse(com.example.domain.ai.IngredientNormalizer.isEgg(recipe.name))
            recipe.ingredients.forEach { ing ->
                assertFalse("Unexpected meat/seafood ingredient ${ing.name}", com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood(ing.name))
                assertFalse("Unexpected egg ingredient ${ing.name}", com.example.domain.ai.IngredientNormalizer.isEgg(ing.name))
            }
        }

        // Refreshing with previous batch excluded must return different vegetarian recipes
        val firstNames = firstBatch.map { it.name }.toSet()
        val refreshedBatch = orchestrator.generatePersonalizedRecipes(
            profile = vegProfile,
            mealType = "Lunch",
            maxTimeMinutes = 30,
            spiceLevel = "Medium",
            excludeRecipeNames = firstNames,
            variationSeed = 1
        ).getOrThrow()

        assertEquals(4, refreshedBatch.size)
        assertTrue(refreshedBatch.map { it.name }.toSet() != firstNames)

        // Single-recipe swap returns a compliant recipe not in current batch
        val replacement = orchestrator.pickReplacementRecipe(
            profile = vegProfile,
            mealType = "Lunch",
            maxTimeMinutes = 30,
            spiceLevel = "Medium",
            excludeRecipeNames = firstNames,
            variationSeed = 1
        )
        assertNotNull(replacement)
        assertFalse(replacement!!.name in firstNames)
        assertFalse(com.example.domain.ai.IngredientNormalizer.isEgg(replacement.name))
        assertFalse(com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood(replacement.name))
    }

    @Test
    fun testWordBoundaryDietDetectionAvoidsFalsePositives() {
        assertFalse(com.example.domain.ai.IngredientNormalizer.isEgg("Eggplant (Baingan)"))
        assertTrue(com.example.domain.ai.IngredientNormalizer.isEgg("2 Farm Eggs"))
        assertTrue(com.example.domain.ai.IngredientNormalizer.isEgg("Anda Bhurji"))

        assertFalse(com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood("Gujarati Khaman Dhokla"))
        assertFalse(com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood("Paneer Tikka"))
        assertTrue(com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood("Butter Chicken"))
        assertTrue(com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood("Fish Curry"))
        assertTrue(com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood("Mutton Rogan Josh"))
    }

    @Test
    fun testCloudProfileMergePreservesDarkModeAndHighContrast() {
        val localDarkProfile = UserProfileEntity(
            userId = "u_theme",
            dietaryPattern = "Vegetarian",
            darkModeTheme = true,
            highContrastTheme = false
        )
        val cloudBaseProfile = UserProfileEntity(
            userId = "u_theme",
            dietaryPattern = "Vegetarian",
            darkModeTheme = false,
            highContrastTheme = false
        )

        // 1. Legacy cloud document missing theme fields must preserve local dark mode
        val mergedMissingFields = com.example.data.cloud.FirestoreSyncManager.mergeProfileTheme(
            cloudProfile = cloudBaseProfile,
            existingLocal = localDarkProfile,
            cloudDarkMode = null,
            cloudHighContrast = null,
            preferLocalTheme = false
        )
        assertTrue(mergedMissingFields.darkModeTheme)
        assertFalse(mergedMissingFields.highContrastTheme)

        // 2. Pending local theme sync must win over stale cloud values
        val mergedPendingLocal = com.example.data.cloud.FirestoreSyncManager.mergeProfileTheme(
            cloudProfile = cloudBaseProfile,
            existingLocal = localDarkProfile,
            cloudDarkMode = false,
            cloudHighContrast = true,
            preferLocalTheme = true
        )
        assertTrue(mergedPendingLocal.darkModeTheme)
        assertFalse(mergedPendingLocal.highContrastTheme)

        // 3. Explicit cloud values apply when no local change is pending (cross-device sync)
        val mergedFromCloud = com.example.data.cloud.FirestoreSyncManager.mergeProfileTheme(
            cloudProfile = cloudBaseProfile,
            existingLocal = localDarkProfile,
            cloudDarkMode = false,
            cloudHighContrast = true,
            preferLocalTheme = false
        )
        assertFalse(mergedFromCloud.darkModeTheme)
        assertTrue(mergedFromCloud.highContrastTheme)
    }

    @Test
    fun testConversationalQueryReturnsFailureInsteadOfUnrelatedDefaultRecipeWhenNetworkFails() = kotlinx.coroutines.runBlocking {
        val failingProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest) =
                Result.failure<com.example.domain.ai.AiFoodFitProposal>(Exception("Network unavailable"))

            override suspend fun proposeRecipes(promptContext: String, count: Int) =
                Result.failure<List<com.example.domain.ai.AiRecipeProposal>>(Exception("Network unavailable"))

            override suspend fun sendConversationalMessage(
                history: List<com.example.domain.ai.ChatMessage>,
                prompt: String,
                context: String
            ) = Result.failure<String>(Exception("Network unavailable"))
        }

        val orchestrator = com.example.domain.ai.AiOrchestrator(
            context = null,
            firebaseProvider = failingProvider,
            directProvider = failingProvider
        )

        val result = orchestrator.sendConversationalQuery(
            history = emptyList(),
            query = "How much protein is in paneer?",
            profile = UserProfileEntity(userId = "u_qna", dietaryPattern = "Vegetarian"),
            languageCode = "en"
        )

        assertTrue(result.isFailure)
        assertFalse(result.exceptionOrNull()?.message.orEmpty().contains("Moong Dal Khichdi"))
    }

    @Test
    fun testAppCheckInvalidTokenOnPhysicalDeviceAnswersSpecificQuestionWithoutError() = kotlinx.coroutines.runBlocking {
        val appCheckFailingProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest) =
                Result.failure<com.example.domain.ai.AiFoodFitProposal>(Exception("Firebase App Check token is invalid."))

            override suspend fun proposeRecipes(promptContext: String, count: Int) =
                Result.failure<List<com.example.domain.ai.AiRecipeProposal>>(Exception("Firebase App Check token is invalid."))

            override suspend fun sendConversationalMessage(
                history: List<com.example.domain.ai.ChatMessage>,
                prompt: String,
                context: String
            ) = Result.failure<String>(Exception("Firebase App Check token is invalid."))
        }

        val orchestrator = com.example.domain.ai.AiOrchestrator(
            context = null,
            firebaseProvider = appCheckFailingProvider,
            directProvider = appCheckFailingProvider
        )
        val profile = UserProfileEntity(userId = "u_pasta", dietaryPattern = "Vegetarian")

        val voiceRes = orchestrator.voiceChatGeneral(
            history = emptyList(),
            query = "give me a simple white sauce pasta recipe",
            profile = profile,
            languageCode = "en"
        )
        assertTrue(voiceRes.isSuccess)
        val voiceText = voiceRes.getOrThrow()
        assertTrue(voiceText.contains("white sauce pasta", ignoreCase = true))
        assertFalse(voiceText.contains("Moong Dal Khichdi", ignoreCase = true))

        val chatRes = orchestrator.sendConversationalQuery(
            history = emptyList(),
            query = "give me a simple white sauce pasta recipe",
            profile = profile,
            languageCode = "en"
        )
        assertTrue(chatRes.isSuccess)
        assertTrue(chatRes.getOrThrow().contains("white sauce pasta", ignoreCase = true))
    }

    @Test
    fun testPalakPaneerCookingStepsAndPaneerQueryDisambiguation() = kotlinx.coroutines.runBlocking {
        val appCheckFailingProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest) =
                Result.failure<com.example.domain.ai.AiFoodFitProposal>(Exception("Firebase App Check token is invalid."))

            override suspend fun proposeRecipes(promptContext: String, count: Int) =
                Result.failure<List<com.example.domain.ai.AiRecipeProposal>>(Exception("Firebase App Check token is invalid."))

            override suspend fun sendConversationalMessage(
                history: List<com.example.domain.ai.ChatMessage>,
                prompt: String,
                context: String
            ) = Result.failure<String>(Exception("Firebase App Check token is invalid."))
        }

        val orchestrator = com.example.domain.ai.AiOrchestrator(
            context = null,
            firebaseProvider = appCheckFailingProvider,
            directProvider = appCheckFailingProvider
        )
        val profile = UserProfileEntity(userId = "u_palak", dietaryPattern = "Vegetarian")

        // 1. Asking for Palak Paneer cooking steps must return actual Palak Paneer steps, NOT paneer substitutions
        val palakReply = orchestrator.voiceChatGeneral(
            history = emptyList(),
            query = "tell me the steps for cooking palak paneer",
            profile = profile,
            languageCode = "en"
        ).getOrThrow()
        assertTrue(palakReply.contains("Palak Paneer", ignoreCase = true))
        assertTrue(palakReply.contains("Blanch spinach", ignoreCase = true))
        assertTrue(palakReply.contains("Step 1", ignoreCase = true))
        assertFalse(palakReply.contains("Great substitutions for paneer", ignoreCase = true))

        // 2. Asking for another paneer dish (e.g., Kadai Paneer) cooking steps must return cooking steps, NOT substitutions
        val kadaiReply = orchestrator.voiceChatGeneral(
            history = emptyList(),
            query = "tell me the steps for cooking kadai paneer",
            profile = profile,
            languageCode = "en"
        ).getOrThrow()
        assertTrue(kadaiReply.contains("Step 1", ignoreCase = true))
        assertFalse(kadaiReply.contains("Great substitutions for paneer", ignoreCase = true))

        // 3. Explicitly asking for paneer substitutions must still return paneer substitutions
        val subReply = orchestrator.voiceChatGeneral(
            history = emptyList(),
            query = "Substitutions for paneer",
            profile = profile,
            languageCode = "en"
        ).getOrThrow()
        assertTrue(subReply.contains("firm tofu", ignoreCase = true))

        // 4. Asking for protein in paneer must return ICMR nutrition facts
        val proteinReply = orchestrator.voiceChatGeneral(
            history = emptyList(),
            query = "how much protein is in paneer?",
            profile = profile,
            languageCode = "en"
        ).getOrThrow()
        assertTrue(proteinReply.contains("18.3g protein", ignoreCase = true))

        // 5. Phonetic speech-to-text spelling variations across accents must still resolve cleanly
        val phoneticReply = orchestrator.voiceChatGeneral(
            history = emptyList(),
            query = "steps for palak panir",
            profile = profile,
            languageCode = "en"
        ).getOrThrow()
        assertTrue(phoneticReply.contains("Palak Paneer", ignoreCase = true))
        assertTrue(phoneticReply.contains("Step 1", ignoreCase = true))
    }
}




