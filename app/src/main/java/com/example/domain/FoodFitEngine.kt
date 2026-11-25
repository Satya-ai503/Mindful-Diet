package com.example.domain

import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.UserProfileEntity
import java.util.Locale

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
    val disclaimer: String = "NutriBites provides general dietary wellness information only. Assessments are based solely on available data and cannot guarantee allergen-free preparation or rule out cross-contact; always verify actual prepared and packaged ingredients.",
    val matchedRestrictions: List<String> = emptyList(),
    val hasInsufficientData: Boolean = false
)

object FoodFitEngine {

    fun verdictStatusLabel(verdict: FitVerdict, isHindi: Boolean): String {
        return when (verdict) {
            FitVerdict.CHECK_FIRST -> if (isHindi) "विरोध मिला (Conflict identified)" else "Conflict identified"
            FitVerdict.COULD_ADJUST -> if (isHindi) "समीक्षा आवश्यक / अपर्याप्त डेटा" else "Needs review / insufficient data"
            FitVerdict.GOOD_FIT -> if (isHindi) "उपलब्ध डेटा के आधार पर कोई विरोध नहीं" else "No identified conflict based on available data"
        }
    }

    fun assessFood(food: FoodEntity, profile: UserProfileEntity?): FoodFitAssessment {
        val missingNutrition = food.caloriesPer100g == null ||
            food.proteinPer100g == null ||
            food.carbsPer100g == null ||
            food.fatPer100g == null

        if (profile == null) {
            val bullets = mutableListOf("Reference item from ${food.dataSource}.")
            if (missingNutrition) {
                bullets.add("Some nutrient values are unavailable and are kept as unknown (not zero).")
            }
            return FoodFitAssessment(
                verdict = if (missingNutrition) FitVerdict.COULD_ADJUST else FitVerdict.GOOD_FIT,
                title = if (missingNutrition) "Needs review / insufficient data" else "No identified conflict based on available data",
                summary = if (missingNutrition) {
                    "Profile restrictions are not set and nutrient composition is incomplete. Verify ingredients directly."
                } else {
                    "No profile restrictions are saved yet. Reference nutrition data is shown below."
                },
                bulletPoints = bullets,
                hasInsufficientData = true
            )
        }

        val issues = mutableListOf<String>()
        val cautions = mutableListOf<String>()
        val positives = mutableListOf<String>()
        val matchedRestrictions = linkedSetOf<String>()

        val searchableFoodText = "${food.name} ${food.regionalNames} ${food.allergenTags} ${food.category}".lowercase(Locale.ROOT)
        val foodAllergens = food.allergenTags.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }

        // 1. ALLERGEN CHECKS (supports normalized synonyms such as Groundnut -> Peanuts)
        val normalized = RestrictionNormalizer.parseAndNormalize(profile.allergies, profile.exclusions)
        val allAllergiesToCheck = (normalized.confirmedAllergies + normalized.ambiguousItemsNeedingClassification).distinct()

        for (allergy in allAllergiesToCheck) {
            val allergyLower = allergy.lowercase(Locale.ROOT)
            val tokens = RestrictionNormalizer.matchTokensFor(allergy)
            val matchedTag = foodAllergens.any { tag ->
                tag.contains(allergyLower) || allergyLower.contains(tag) || tokens.any { tok -> tag.contains(tok) }
            }
            val matchedText = tokens.any { tok -> Regex("\\b${Regex.escape(tok)}\\b").containsMatchIn(searchableFoodText) }
            if (matchedTag || matchedText) {
                issues.add("Contains declared allergen: $allergy")
                matchedRestrictions.add("Allergy: $allergy")
            }
        }

        // 2. DIETARY PATTERN CHECKS
        val dietaryPattern = profile.dietaryPattern.trim()
        val foodDietary = food.dietaryTags.split(",").map { it.trim().lowercase(Locale.ROOT) }

        when (dietaryPattern.lowercase(Locale.ROOT)) {
            "vegan" -> {
                if (food.allergenTags.contains("Dairy", ignoreCase = true) ||
                    food.name.contains("curd", true) ||
                    food.name.contains("paneer", true) ||
                    food.name.contains("ghee", true) ||
                    food.name.contains("milk", true)
                ) {
                    issues.add("Contains dairy ingredients (incompatible with Vegan preference)")
                    matchedRestrictions.add("Dietary pattern: Vegan")
                }
                if (food.allergenTags.contains("Egg", ignoreCase = true) ||
                    com.example.domain.ai.IngredientNormalizer.isEgg(food.name)
                ) {
                    issues.add("Contains egg (incompatible with Vegan preference)")
                    matchedRestrictions.add("Dietary pattern: Vegan")
                }
                if (com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood(food.name)) {
                    issues.add("Contains meat or seafood (incompatible with Vegan preference)")
                    matchedRestrictions.add("Dietary pattern: Vegan")
                }
            }
            "jain" -> {
                if (!foodDietary.contains("jain")) {
                    cautions.add("Traditional preparation may contain onion, garlic, or root vegetables. Verify Jain preparation.")
                    matchedRestrictions.add("Dietary pattern: Jain")
                }
                if (food.allergenTags.contains("Egg", ignoreCase = true) ||
                    com.example.domain.ai.IngredientNormalizer.isEgg(food.name) ||
                    com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood(food.name)
                ) {
                    issues.add("Contains egg or meat (incompatible with Jain diet)")
                    matchedRestrictions.add("Dietary pattern: Jain")
                }
            }
            "vegetarian" -> {
                if (food.allergenTags.contains("Egg", ignoreCase = true) ||
                    com.example.domain.ai.IngredientNormalizer.isEgg(food.name)
                ) {
                    issues.add("Contains egg (incompatible with pure Vegetarian preference)")
                    matchedRestrictions.add("Dietary pattern: Vegetarian")
                }
                if (com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood(food.name)) {
                    issues.add("Contains meat or seafood (incompatible with Vegetarian preference)")
                    matchedRestrictions.add("Dietary pattern: Vegetarian")
                }
            }
            "eggetarian" -> {
                if (com.example.domain.ai.IngredientNormalizer.isMeatOrSeafood(food.name)) {
                    issues.add("Contains meat or seafood (incompatible with Eggetarian preference)")
                    matchedRestrictions.add("Dietary pattern: Eggetarian")
                }
            }
        }

        // 3. VOLUNTARY EXCLUSIONS CHECK
        for (exclusion in normalized.voluntaryExclusions) {
            val tokens = RestrictionNormalizer.matchTokensFor(exclusion)
            if (tokens.any { tok -> Regex("\\b${Regex.escape(tok)}\\b").containsMatchIn(searchableFoodText) }) {
                cautions.add("Matches saved voluntary exclusion: '$exclusion'")
                matchedRestrictions.add("Exclusion: $exclusion")
            }
        }

        // 4. DATA COMPLETENESS CHECK (never treat missing nutrients as zero)
        if (missingNutrition) {
            cautions.add("Some nutrient values are unavailable in the reference dataset and are kept as unknown (not zero).")
        }

        // 5. GOALS CHECK (strictly using non-null nutrient values only)
        if (profile.goals.contains("Weight management", ignoreCase = true)) {
            val calories = food.caloriesPer100g
            if (calories != null) {
                if (calories > 250f) {
                    cautions.add("Higher energy density (${calories.toInt()} kcal/100g). Consider portion size.")
                } else if (calories in 50f..150f) {
                    positives.add("Moderate caloric density (${calories.toInt()} kcal/100g).")
                }
            }
        }

        if (profile.goals.contains("Balanced eating", ignoreCase = true)) {
            val protein = food.proteinPer100g
            val fiber = food.fiberPer100g
            if (protein != null && protein >= 5f) {
                positives.add("Provides ${protein}g protein per 100g.")
            }
            if (fiber != null && fiber >= 3f) {
                positives.add("Provides ${fiber}g dietary fiber per 100g.")
            }
        }

        // 6. DETERMINE VERDICT (3-state fail-closed semantics)
        return when {
            issues.isNotEmpty() -> {
                FoodFitAssessment(
                    verdict = FitVerdict.CHECK_FIRST,
                    title = "Conflict identified",
                    summary = "Matches a saved allergen or dietary restriction. Review details before consuming.",
                    bulletPoints = issues + cautions,
                    allergenWarning = issues.firstOrNull { it.contains("allergen", ignoreCase = true) },
                    matchedRestrictions = matchedRestrictions.toList(),
                    hasInsufficientData = missingNutrition
                )
            }
            cautions.isNotEmpty() -> {
                FoodFitAssessment(
                    verdict = FitVerdict.COULD_ADJUST,
                    title = "Needs review / insufficient data",
                    summary = "Review exclusions, preparation notes, or incomplete nutrition data before consuming.",
                    bulletPoints = cautions + positives,
                    matchedRestrictions = matchedRestrictions.toList(),
                    hasInsufficientData = missingNutrition
                )
            }
            else -> {
                FoodFitAssessment(
                    verdict = FitVerdict.GOOD_FIT,
                    title = "No identified conflict based on available data",
                    summary = "No conflict detected against your saved profile restrictions based on available reference data.",
                    bulletPoints = if (positives.isNotEmpty()) {
                        positives + "Always verify actual preparation ingredients and cross-contact risk."
                    } else {
                        listOf(
                            "No conflicts detected against saved dietary pattern and restrictions.",
                            "Always verify actual preparation ingredients and cross-contact risk."
                        )
                    },
                    matchedRestrictions = emptyList(),
                    hasInsufficientData = false
                )
            }
        }
    }
}
