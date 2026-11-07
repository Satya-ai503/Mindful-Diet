package com.example.domain.ai

import com.example.data.local.entity.UserProfileEntity
import com.example.domain.FoodFitAssessment

class AiOrchestrator(
    private val aiProvider: AiProvider = FirebaseAiLogicProvider()
) {

    /**
     * Executes Food-Fit Assessment pipeline:
     * AI Proposes -> Deterministic Rule Engine Validates -> Returns final clinical assessment.
     */
    suspend fun assessFoodFit(
        query: String,
        profile: UserProfileEntity?,
        mealContext: String? = null
    ): Result<Pair<FoodFitAssessment, AiFoodFitProposal>> {
        val aiResult = aiProvider.proposeFoodFit(
            AiFoodFitRequest(
                query = query,
                profile = profile,
                mealContext = mealContext
            )
        )

        return aiResult.map { proposal ->
            val validatedAssessment = DeterministicValidationEngine.validateFoodFit(
                query = query,
                proposal = proposal,
                profile = profile
            )
            Pair(validatedAssessment, proposal)
        }
    }

    /**
     * Executes Personalized Recipe Generation pipeline:
     * Builds sanitized user context -> AI generates structured candidates ->
     * Deterministic Rule Engine validates allergens, diet, cookware, pantry ->
     * Nutrition Engine calculates ICMR macros -> Returns approved recipes.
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

        val aiResult = aiProvider.proposeRecipes(promptContext, count = 3)

        return aiResult.map { candidateProposals ->
            candidateProposals.map { proposal ->
                DeterministicValidationEngine.validateRecipe(proposal, profile)
            }
        }
    }

    /**
     * Executes Conversational Culinary & Ayurvedic Guidance Q&A.
     * Grounded in user profile context and data minimization principles.
     */
    suspend fun sendConversationalQuery(
        history: List<ChatMessage>,
        query: String,
        profile: UserProfileEntity?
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
        return aiProvider.sendConversationalMessage(history, query, context)
    }
}
