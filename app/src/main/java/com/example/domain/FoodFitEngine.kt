package com.example.domain

import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.UserProfileEntity

enum class FitVerdict {
    GOOD_FIT,
    COULD_ADJUST,
    CHECK_FIRST
}

data class FoodFitAssessment(
    val verdict: FitVerdict,
    val title: String,
    val summary: String,
    val bulletPoints: List<String>,
    val allergenWarning: String? = null,
    val disclaimer: String = "Mindful Diet provides general dietary wellness information only. Never make guaranteed allergen-free assumptions; always verify fresh preparation and packaged ingredient labels."
)

object FoodFitEngine {

    fun assessFood(food: FoodEntity, profile: UserProfileEntity?): FoodFitAssessment {
        if (profile == null) {
            return FoodFitAssessment(
                verdict = FitVerdict.GOOD_FIT,
                title = "Standard Indian Staple",
                summary = "Nutritious traditional preparation.",
                bulletPoints = listOf("Reference item from Indian Food Composition Tables.")
            )
        }

        val issues = mutableListOf<String>()
        val cautions = mutableListOf<String>()
        val positives = mutableListOf<String>()

        // 1. ALLERGEN CHECKS
        val userAllergies = profile.allergies.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val foodAllergens = food.allergenTags.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        for (allergy in userAllergies) {
            if (foodAllergens.any { it.contains(allergy) || allergy.contains(it) }) {
                issues.add("Contains declared allergen: ${allergy.replaceFirstChar { it.uppercase() }}")
            }
        }

        // 2. DIETARY PATTERN CHECKS
        val dietaryPattern = profile.dietaryPattern.trim()
        val foodDietary = food.dietaryTags.split(",").map { it.trim().lowercase() }

        when (dietaryPattern.lowercase()) {
            "vegan" -> {
                if (food.allergenTags.contains("Dairy", ignoreCase = true) || food.name.contains("curd", true) || food.name.contains("paneer", true) || food.name.contains("ghee", true)) {
                    issues.add("Contains dairy ingredients (incompatible with Vegan preference)")
                }
                if (food.allergenTags.contains("Egg", ignoreCase = true)) {
                    issues.add("Contains egg (incompatible with Vegan preference)")
                }
            }
            "jain" -> {
                if (!foodDietary.contains("jain")) {
                    cautions.add("Traditional preparation often contains onion, garlic, or root tubers. Check Jain preparation.")
                }
                if (food.allergenTags.contains("Egg", ignoreCase = true)) {
                    issues.add("Contains egg (incompatible with Jain diet)")
                }
            }
            "vegetarian" -> {
                if (food.allergenTags.contains("Egg", ignoreCase = true)) {
                    issues.add("Contains egg (incompatible with pure Vegetarian preference)")
                }
            }
            "eggetarian" -> {
                // Allows egg, flags non-veg
            }
        }

        // 3. EXCLUSIONS CHECK
        val userExclusions = profile.exclusions.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        for (exclusion in userExclusions) {
            if (food.name.lowercase().contains(exclusion) || food.regionalNames.lowercase().contains(exclusion)) {
                cautions.add("Matches ingredient exclusion: '${exclusion.replaceFirstChar { it.uppercase() }}'")
            }
        }

        // 4. GOALS CHECK
        if (profile.goals.contains("Weight management", ignoreCase = true)) {
            val calories = food.caloriesPer100g ?: 0f
            if (calories > 250f) {
                cautions.add("Energy dense (${calories.toInt()} kcal/100g). Mind portion sizes.")
            } else if (calories in 50f..150f) {
                positives.add("Moderate caloric density suitable for weight management.")
            }
        }

        if (profile.goals.contains("Balanced eating", ignoreCase = true)) {
            val protein = food.proteinPer100g ?: 0f
            val fiber = food.fiberPer100g ?: 0f
            if (protein >= 5f) {
                positives.add("Good source of protein (${protein}g per 100g).")
            }
            if (fiber >= 3f) {
                positives.add("High in dietary fiber (${fiber}g per 100g) supporting digestion.")
            }
        }

        // 5. DETERMINE VERDICT
        return when {
            issues.isNotEmpty() -> {
                FoodFitAssessment(
                    verdict = FitVerdict.CHECK_FIRST,
                    title = "Check First",
                    summary = "Contains declared allergens or restricts your selected dietary pattern.",
                    bulletPoints = issues + cautions,
                    allergenWarning = issues.firstOrNull { it.contains("allergen", ignoreCase = true) }
                )
            }
            cautions.isNotEmpty() -> {
                FoodFitAssessment(
                    verdict = FitVerdict.COULD_ADJUST,
                    title = "Could Adjust",
                    summary = "Fits your baseline diet but may require small culinary adjustments or portion mindfulness.",
                    bulletPoints = cautions + positives
                )
            }
            else -> {
                FoodFitAssessment(
                    verdict = FitVerdict.GOOD_FIT,
                    title = "Good Fit",
                    summary = "Harmonizes smoothly with your dietary preferences, restrictions, and wellness goals.",
                    bulletPoints = if (positives.isNotEmpty()) positives else listOf("Aligns with your confirmed dietary profile.", "Traditional, nourishing Indian staple.")
                )
            }
        }
    }
}
