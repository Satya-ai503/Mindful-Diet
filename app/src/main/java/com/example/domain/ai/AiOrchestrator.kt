package com.example.domain.ai

import android.content.Context
import android.util.Log
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.FoodFitAssessment

class AiOrchestrator(
    private val context: Context? = null,
    private val firebaseProvider: AiProvider = FirebaseAiLogicProvider(),
    private val directProvider: AiProvider = DirectGeminiApiProvider(context)
) {
    companion object {
        private const val TAG = "AiOrchestrator"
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
        val aiResult = if (fbResult.isSuccess) {
            fbResult
        } else {
            val fbError = fbResult.exceptionOrNull()
            Log.w(TAG, "Firebase AI Recipe generation failed: ${fbError?.message}. Falling back to direct Gemini API key...", fbError)

            val directResult = directProvider.proposeRecipes(promptContext, count = 3)
            if (directResult.isSuccess) {
                directResult
            } else {
                val directError = directResult.exceptionOrNull()
                val message = formatDualFailureMessage(fbError, directError)
                Result.failure(Exception(message, directError ?: fbError))
            }
        }

        return aiResult.map { candidateProposals ->
            candidateProposals.map { proposal ->
                DeterministicValidationEngine.validateRecipe(proposal, profile)
            }
        }
    }

    /**
     * Executes Conversational Culinary & Ayurvedic Guidance Q&A with dual-layer fallback.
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

        val directError = directResult.exceptionOrNull()
        val message = formatDualFailureMessage(fbError, directError)
        return Result.failure(Exception(message, directError ?: fbError))
    }

    private fun formatDualFailureMessage(fbError: Throwable?, directError: Throwable?): String {
        val fbMsg = fbError?.message ?: "Firebase AI error"
        val directMsg = directError?.message ?: "Direct API error"

        return if (fbMsg.contains("App Check", ignoreCase = true) || fbMsg.contains("appcheck", ignoreCase = true)) {
            if (directMsg.contains("API key is not configured", ignoreCase = true)) {
                "Firebase AI is unavailable (Firebase App Check token is invalid). Please configure your Google Gemini API key in Profile Settings to continue."
            } else {
                "Gemini AI error: $directMsg"
            }
        } else {
            directMsg.ifBlank { fbMsg }
        }
    }
}
