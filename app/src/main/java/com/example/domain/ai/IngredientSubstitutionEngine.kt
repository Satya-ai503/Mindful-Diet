package com.example.domain.ai

import com.example.data.local.entity.UserProfileEntity
import java.util.Locale

object IngredientSubstitutionEngine {

    private val commonSubstitutions = mapOf(
        // Dairy replacements
        "paneer" to listOf("Tofu (Soy Paneer)", "Roasted Makhana"),
        "curd" to listOf("Coconut Yogurt", "Almond Curd"),
        "ghee" to listOf("Cold-pressed Mustard Oil", "Cold-pressed Coconut Oil"),
        "butter" to listOf("Cold-pressed Sesame Oil", "Peanut Butter"),
        "milk" to listOf("Oat Milk", "Almond Milk", "Soy Milk"),

        // Root vegetable replacements (for Jain / Sattvic diets)
        "potato" to listOf("Raw Banana (Kacha Kela)", "Suran (Elephant Foot Yam)", "Water Chestnut (Singhara)"),
        "aloo" to listOf("Raw Banana (Kacha Kela)", "Suran (Elephant Foot Yam)"),
        "onion" to listOf("Cabbage (finely shredded)", "Fennel bulb", "Asafoetida (Hing) & Cumin infusion"),
        "pyaaz" to listOf("Cabbage (finely shredded)", "Asafoetida (Hing) & Cumin infusion"),
        "garlic" to listOf("Asafoetida (Hing)", "Ginger (in moderate amounts)"),
        "lehsun" to listOf("Asafoetida (Hing)"),

        // Gluten replacements
        "atta" to listOf("Jowar Flour (Sorghum)", "Bajra Flour (Pearl Millet)", "Ragi Flour (Finger Millet)"),
        "wheat flour" to listOf("Jowar Flour (Sorghum)", "Bajra Flour (Pearl Millet)"),
        "maida" to listOf("Rice Flour", "Tapioca Starch"),
        "sooji" to listOf("Roasted Ragi", "Coarse Rice Flour"),

        // Legume & Protein alternatives
        "toor dal" to listOf("Yellow Moong Dal (Tadka)", "Masoor Dal"),
        "chana dal" to listOf("Yellow Moong Dal", "Split Green Moong")
    )

    /**
     * Finds compliant ICMR substitutions for missing or restricted ingredients based on user profile.
     */
    fun findSubstitution(
        ingredientName: String,
        profile: UserProfileEntity?
    ): SubstitutionDiff? {
        val clean = ingredientName.lowercase(Locale.ROOT).trim()
        val userDiet = profile?.dietaryPattern?.lowercase(Locale.ROOT)?.trim() ?: ""
        val userAllergies = profile?.allergies?.split(",")?.map { it.trim().lowercase(Locale.ROOT) }?.filter { it.isNotEmpty() } ?: emptyList()
        val userExclusions = profile?.exclusions?.split(",")?.map { it.trim().lowercase(Locale.ROOT) }?.filter { it.isNotEmpty() } ?: emptyList()

        for ((key, options) in commonSubstitutions) {
            if (clean.contains(key) || key.contains(clean)) {
                // Find first option that doesn't violate user's diet or allergies
                val validOption = options.firstOrNull { option ->
                    val optLower = option.lowercase(Locale.ROOT)
                    val passesAllergy = userAllergies.none { allergy ->
                        optLower.contains(allergy) ||
                        (allergy == "gluten" && IngredientNormalizer.isGluten(optLower)) ||
                        (allergy == "dairy" && IngredientNormalizer.isDairy(optLower))
                    }
                    val passesExclusion = userExclusions.none { optLower.contains(it) }
                    val passesDiet = when (userDiet) {
                        "vegan" -> !IngredientNormalizer.isDairy(optLower)
                        "jain" -> !IngredientNormalizer.isRootVegetable(optLower)
                        else -> true
                    }
                    passesAllergy && passesExclusion && passesDiet
                }

                if (validOption != null) {
                    val reason = when {
                        userDiet == "vegan" && IngredientNormalizer.isDairy(clean) ->
                            "Replaced dairy with plant-based alternative for Vegan diet"
                        userDiet == "jain" && IngredientNormalizer.isRootVegetable(clean) ->
                            "Replaced underground root tuber with Jain-compliant vegetable"
                        userAllergies.any { clean.contains(it) } ->
                            "Replaced declared allergen with allergy-safe alternative"
                        else -> "Pantry optimization substitution"
                    }

                    return SubstitutionDiff(
                        originalIngredient = ingredientName,
                        substitutedIngredient = validOption,
                        reason = reason,
                        isApproved = true
                    )
                }
            }
        }
        return null
    }

    /**
     * Evaluates a list of recipe ingredients, identifies missing pantry items, and generates substitution diffs.
     */
    fun evaluateSubstitutions(
        ingredients: List<AiIngredientItem>,
        profile: UserProfileEntity?
    ): List<SubstitutionDiff> {
        val confirmedPantry = profile?.confirmedPantry?.split(",")?.map { it.trim().lowercase(Locale.ROOT) }?.filter { it.isNotEmpty() } ?: emptyList()
        val diffs = mutableListOf<SubstitutionDiff>()

        for (ing in ingredients) {
            val ingLower = ing.name.lowercase(Locale.ROOT)
            val hasInPantry = confirmedPantry.isEmpty() || confirmedPantry.any {
                ingLower.contains(it) || it.contains(ingLower)
            }
            if (!hasInPantry) {
                findSubstitution(ing.name, profile)?.let { diffs.add(it) }
            }
        }
        return diffs
    }
}
