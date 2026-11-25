package com.example.domain

import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserProfileEntity
import java.util.Locale

data class RecipeEvaluation(
    val recipe: RecipeEntity,
    val isSuitable: Boolean,
    val reasonBlocked: String? = null,
    val pantryMatchPercent: Int, // 0 to 100% (0 when pantry is unconfirmed)
    val missingPantryIngredients: List<String>,
    val missingCookware: List<String>,
    val regionalPreferenceMatch: Boolean,
    val spiceMatch: Boolean,
    val recommendationScore: Int,
    val confirmedPresentIngredients: List<String> = emptyList(),
    val unknownPantryIngredients: List<String> = emptyList(),
    val hasConfirmedPantry: Boolean = false,
    val isPantryReady: Boolean = false
)

object RecipeRecommendationEngine {

    fun evaluateRecipe(recipe: RecipeEntity, profile: UserProfileEntity?): RecipeEvaluation {
        val recipeIngredients = recipe.ingredientNames.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        if (profile == null) {
            return RecipeEvaluation(
                recipe = recipe,
                isSuitable = true,
                pantryMatchPercent = 0,
                missingPantryIngredients = emptyList(),
                missingCookware = emptyList(),
                regionalPreferenceMatch = true,
                spiceMatch = true,
                recommendationScore = 50,
                confirmedPresentIngredients = emptyList(),
                unknownPantryIngredients = recipeIngredients,
                hasConfirmedPantry = false,
                isPantryReady = false
            )
        }

        // 1. ALLERGEN VALIDATION (Strict removal with synonym normalization)
        val normalizedRestrictions = RestrictionNormalizer.parseAndNormalize(profile.allergies, profile.exclusions)
        val allergiesToBlock = (normalizedRestrictions.confirmedAllergies + normalizedRestrictions.ambiguousItemsNeedingClassification).distinct()
        val recipeAllergens = recipe.allergenTags.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        val recipeSearchText = "${recipe.name} ${recipe.ingredientNames} ${recipe.allergenTags}".lowercase(Locale.ROOT)

        for (allergy in allergiesToBlock) {
            val allergyLower = allergy.lowercase(Locale.ROOT)
            val tokens = RestrictionNormalizer.matchTokensFor(allergy)
            val matchesTag = recipeAllergens.any { tag ->
                tag.contains(allergyLower) || allergyLower.contains(tag) || tokens.any { tok -> tag.contains(tok) }
            }
            val matchesIngredient = tokens.any { tok -> Regex("\\b${Regex.escape(tok)}\\b").containsMatchIn(recipeSearchText) }
            if (matchesTag || matchesIngredient) {
                return RecipeEvaluation(
                    recipe = recipe,
                    isSuitable = false,
                    reasonBlocked = "Contains declared allergen: $allergy",
                    pantryMatchPercent = 0,
                    missingPantryIngredients = emptyList(),
                    missingCookware = emptyList(),
                    regionalPreferenceMatch = false,
                    spiceMatch = false,
                    recommendationScore = -100
                )
            }
        }

        // 1b. VOLUNTARY EXCLUSION VALIDATION
        for (exclusion in normalizedRestrictions.voluntaryExclusions) {
            val tokens = RestrictionNormalizer.matchTokensFor(exclusion)
            if (tokens.any { tok -> Regex("\\b${Regex.escape(tok)}\\b").containsMatchIn(recipeSearchText) }) {
                return RecipeEvaluation(
                    recipe = recipe,
                    isSuitable = false,
                    reasonBlocked = "Contains excluded ingredient: $exclusion",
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
        val userDiet = profile.dietaryPattern.trim().lowercase(Locale.ROOT)
        val recipeDietTags = recipe.dietaryTags.split(",").map { it.trim().lowercase(Locale.ROOT) }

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
        // Distinguish confirmed present vs confirmed absent vs unknown (when pantry has not been set)
        val confirmedPantry = profile.confirmedPantry.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        val hasConfirmedPantry = confirmedPantry.isNotEmpty()

        val presentIngredients = mutableListOf<String>()
        val absentIngredients = mutableListOf<String>()
        val unknownIngredients = mutableListOf<String>()

        if (!hasConfirmedPantry) {
            unknownIngredients.addAll(recipeIngredients)
        } else {
            for (ing in recipeIngredients) {
                val ingLower = ing.lowercase(Locale.ROOT)
                val hasInPantry = confirmedPantry.any { pantryItem ->
                    ingLower.contains(pantryItem) || pantryItem.contains(ingLower)
                }
                if (hasInPantry) {
                    presentIngredients.add(ing)
                } else {
                    absentIngredients.add(ing)
                }
            }
        }

        val pantryPercent = if (!hasConfirmedPantry || recipeIngredients.isEmpty()) {
            0
        } else {
            ((presentIngredients.size.toFloat() / recipeIngredients.size) * 100).toInt()
        }

        // Strict "Pantry Ready": true ONLY when pantry is configured and ALL required ingredients are confirmed present
        val isPantryReady = hasConfirmedPantry && recipeIngredients.isNotEmpty() && absentIngredients.isEmpty()

        // 4. COOKWARE CHECK
        val confirmedEquipment = profile.confirmedEquipment.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        val requiredCookware = recipe.cookware.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val missingCookware = mutableListOf<String>()

        for (eq in requiredCookware) {
            val eqLower = eq.lowercase(Locale.ROOT)
            val hasEq = confirmedEquipment.any { it.contains(eqLower) || eqLower.contains(it) }
            if (!hasEq && confirmedEquipment.isNotEmpty()) {
                missingCookware.add(eq)
            }
        }

        // 5. REGIONAL & SPICE MATCH
        val regionalPrefs = profile.regionalPreferences.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        val regionalMatch = regionalPrefs.isEmpty() || regionalPrefs.any { it.contains(recipe.regionalCuisine.lowercase(Locale.ROOT)) || recipe.regionalCuisine.lowercase(Locale.ROOT).contains(it) }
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
            missingPantryIngredients = absentIngredients,
            missingCookware = missingCookware,
            regionalPreferenceMatch = regionalMatch,
            spiceMatch = spiceMatch,
            recommendationScore = score,
            confirmedPresentIngredients = presentIngredients,
            unknownPantryIngredients = unknownIngredients,
            hasConfirmedPantry = hasConfirmedPantry,
            isPantryReady = isPantryReady
        )
    }

    fun getRecommendedRecipes(recipes: List<RecipeEntity>, profile: UserProfileEntity?): List<RecipeEvaluation> {
        return recipes.map { evaluateRecipe(it, profile) }
            .filter { it.isSuitable }
            .sortedByDescending { it.recommendationScore }
    }
}
