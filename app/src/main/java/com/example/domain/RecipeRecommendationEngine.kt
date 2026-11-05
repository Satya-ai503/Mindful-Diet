package com.example.domain

import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserProfileEntity

data class RecipeEvaluation(
    val recipe: RecipeEntity,
    val isSuitable: Boolean,
    val reasonBlocked: String? = null,
    val pantryMatchPercent: Int, // 0 to 100%
    val missingPantryIngredients: List<String>,
    val missingCookware: List<String>,
    val regionalPreferenceMatch: Boolean,
    val spiceMatch: Boolean,
    val recommendationScore: Int
)

object RecipeRecommendationEngine {

    fun evaluateRecipe(recipe: RecipeEntity, profile: UserProfileEntity?): RecipeEvaluation {
        if (profile == null) {
            return RecipeEvaluation(
                recipe = recipe,
                isSuitable = true,
                pantryMatchPercent = 100,
                missingPantryIngredients = emptyList(),
                missingCookware = emptyList(),
                regionalPreferenceMatch = true,
                spiceMatch = true,
                recommendationScore = 80
            )
        }

        // 1. ALLERGEN VALIDATION (Strict removal)
        val userAllergies = profile.allergies.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val recipeAllergens = recipe.allergenTags.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        for (allergy in userAllergies) {
            if (recipeAllergens.any { it.contains(allergy) || allergy.contains(it) }) {
                return RecipeEvaluation(
                    recipe = recipe,
                    isSuitable = false,
                    reasonBlocked = "Contains declared allergen: ${allergy.replaceFirstChar { it.uppercase() }}",
                    pantryMatchPercent = 0,
                    missingPantryIngredients = emptyList(),
                    missingCookware = emptyList(),
                    regionalPreferenceMatch = false,
                    spiceMatch = false,
                    recommendationScore = -100
                )
            }
        }

        // 2. DIETARY RESTRICTION VALIDATION (Strict removal)
        val userDiet = profile.dietaryPattern.trim().lowercase()
        val recipeDietTags = recipe.dietaryTags.split(",").map { it.trim().lowercase() }

        when (userDiet) {
            "vegan" -> {
                if (recipe.allergenTags.contains("Dairy", ignoreCase = true) || !recipeDietTags.contains("vegan")) {
                    return RecipeEvaluation(
                        recipe = recipe,
                        isSuitable = false,
                        reasonBlocked = "Contains dairy or animal-derived ingredients (Incompatible with Vegan diet)",
                        pantryMatchPercent = 0,
                        missingPantryIngredients = emptyList(),
                        missingCookware = emptyList(),
                        regionalPreferenceMatch = false,
                        spiceMatch = false,
                        recommendationScore = -100
                    )
                }
            }
            "jain" -> {
                if (!recipeDietTags.contains("jain")) {
                    return RecipeEvaluation(
                        recipe = recipe,
                        isSuitable = false,
                        reasonBlocked = "May contain onion, garlic, or root vegetables (Incompatible with Jain diet)",
                        pantryMatchPercent = 0,
                        missingPantryIngredients = emptyList(),
                        missingCookware = emptyList(),
                        regionalPreferenceMatch = false,
                        spiceMatch = false,
                        recommendationScore = -100
                    )
                }
            }
            "vegetarian" -> {
                if (!recipeDietTags.contains("vegetarian")) {
                    return RecipeEvaluation(
                        recipe = recipe,
                        isSuitable = false,
                        reasonBlocked = "Not classified as vegetarian",
                        pantryMatchPercent = 0,
                        missingPantryIngredients = emptyList(),
                        missingCookware = emptyList(),
                        regionalPreferenceMatch = false,
                        spiceMatch = false,
                        recommendationScore = -100
                    )
                }
            }
        }

        // 3. PANTRY INGREDIENTS CHECK
        val confirmedPantry = profile.confirmedPantry.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val recipeIngredients = recipe.ingredientNames.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        val missingIngredients = mutableListOf<String>()
        var matchedCount = 0
        for (ing in recipeIngredients) {
            val ingLower = ing.lowercase()
            val hasInPantry = confirmedPantry.any { pantryItem ->
                ingLower.contains(pantryItem) || pantryItem.contains(ingLower)
            }
            if (hasInPantry) {
                matchedCount++
            } else {
                missingIngredients.add(ing)
            }
        }

        val pantryPercent = if (confirmedPantry.isEmpty()) 100 else {
            if (recipeIngredients.isNotEmpty()) ((matchedCount.toFloat() / recipeIngredients.size) * 100).toInt() else 100
        }

        // 4. COOKWARE CHECK
        val confirmedEquipment = profile.confirmedEquipment.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val requiredCookware = recipe.cookware.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val missingCookware = mutableListOf<String>()

        for (eq in requiredCookware) {
            val eqLower = eq.lowercase()
            val hasEq = confirmedEquipment.any { it.contains(eqLower) || eqLower.contains(it) }
            if (!hasEq && confirmedEquipment.isNotEmpty()) {
                missingCookware.add(eq)
            }
        }

        // 5. REGIONAL & SPICE MATCH
        val regionalPrefs = profile.regionalPreferences.split(",").map { it.trim().lowercase() }
        val regionalMatch = regionalPrefs.isEmpty() || regionalPrefs.any { it.contains(recipe.regionalCuisine.lowercase()) || recipe.regionalCuisine.lowercase().contains(it) }
        val spiceMatch = profile.spiceLevel.equals(recipe.spiceLevel, ignoreCase = true)

        // 6. RANKING SCORE
        var score = 50
        score += (pantryPercent * 0.3).toInt()
        if (regionalMatch) score += 20
        if (spiceMatch) score += 10
        if (missingCookware.isEmpty()) score += 10

        return RecipeEvaluation(
            recipe = recipe,
            isSuitable = true,
            pantryMatchPercent = pantryPercent,
            missingPantryIngredients = missingIngredients,
            missingCookware = missingCookware,
            regionalPreferenceMatch = regionalMatch,
            spiceMatch = spiceMatch,
            recommendationScore = score
        )
    }

    fun getRecommendedRecipes(recipes: List<RecipeEntity>, profile: UserProfileEntity?): List<RecipeEvaluation> {
        return recipes.map { evaluateRecipe(it, profile) }
            .filter { it.isSuitable }
            .sortedByDescending { it.recommendationScore }
    }
}
