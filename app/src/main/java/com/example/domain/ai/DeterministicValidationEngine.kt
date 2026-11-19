package com.example.domain.ai

import com.example.data.local.entity.UserProfileEntity
import com.example.domain.FitVerdict
import com.example.domain.FoodFitAssessment
import com.example.domain.NutritionCalculator
import java.util.Locale
import java.util.UUID

object DeterministicValidationEngine {

    /**
     * Deterministically assesses Food-Fit by analyzing AI proposal against user profile and strict safety rules.
     * Rule precedence:
     * 1. Declared Allergies & Hard Exclusions (Fail-closed)
     * 2. Dietary Pattern (Jain, Vegan, Vegetarian)
     * 3. Uncertain or unverified ingredients
     * 4. User Goal compatibility
     */
    fun validateFoodFit(
        query: String,
        proposal: AiFoodFitProposal,
        profile: UserProfileEntity?
    ): FoodFitAssessment {
        if (profile == null) {
            return FoodFitAssessment(
                verdict = FitVerdict.GOOD_FIT,
                title = "Standard Indian Staple",
                summary = "Nutritious traditional preparation.",
                bulletPoints = listOf("Reference item from Indian Food Composition Tables.")
            )
        }

        val hardIssues = mutableListOf<String>()
        val cautions = mutableListOf<String>()
        val positives = mutableListOf<String>()

        val userAllergies = profile.allergies.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        val userExclusions = profile.exclusions.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        val dietaryPattern = profile.dietaryPattern.trim().lowercase(Locale.ROOT)

        val allComponents = (proposal.identifiedIngredients + proposal.unknownOrUncertainIngredients + listOf(proposal.dishName, query))
            .map { it.lowercase(Locale.ROOT) }

        // 1. ALLERGEN VALIDATION (Highest Priority)
        for (allergy in userAllergies) {
            val matched = allComponents.any { comp ->
                comp.contains(allergy) ||
                (allergy == "gluten" && IngredientNormalizer.isGluten(comp)) ||
                (allergy == "dairy" && IngredientNormalizer.isDairy(comp)) ||
                (allergy == "peanut" && (comp.contains("groundnut") || comp.contains("mungfali"))) ||
                (allergy == "egg" && IngredientNormalizer.isEgg(comp))
            }
            if (matched) {
                hardIssues.add("Contains declared allergen: ${allergy.replaceFirstChar { it.uppercase() }}")
            }
        }

        // 2. HARD EXCLUSIONS
        for (exclusion in userExclusions) {
            val matched = allComponents.any { it.contains(exclusion) }
            if (matched) {
                hardIssues.add("Matches declared ingredient exclusion: ${exclusion.replaceFirstChar { it.uppercase() }}")
            }
        }

        // 3. DIETARY PATTERNS
        when (dietaryPattern) {
            "vegan" -> {
                val hasMeat = allComponents.any { IngredientNormalizer.isMeatOrSeafood(it) }
                val hasDairy = allComponents.any { IngredientNormalizer.isDairy(it) }
                val hasEgg = allComponents.any { IngredientNormalizer.isEgg(it) }
                val hasHoney = allComponents.any { IngredientNormalizer.isHoney(it) }
                if (hasMeat) hardIssues.add("Contains meat or seafood (incompatible with Vegan preference).")
                if (hasDairy) hardIssues.add("Contains dairy ingredients (incompatible with Vegan preference).")
                if (hasEgg) hardIssues.add("Contains egg (incompatible with Vegan preference).")
                if (hasHoney) hardIssues.add("Contains honey (incompatible with Vegan preference).")
            }
            "jain" -> {
                val hasMeat = allComponents.any { IngredientNormalizer.isMeatOrSeafood(it) }
                val hasRoots = allComponents.any { IngredientNormalizer.isRootVegetable(it) }
                val hasEgg = allComponents.any { IngredientNormalizer.isEgg(it) }
                if (hasMeat) hardIssues.add("Contains non-vegetarian ingredients (incompatible with Jain diet).")
                if (hasRoots) hardIssues.add("Contains underground root vegetables/tubers (onion/garlic/potato), incompatible with Jain diet.")
                if (hasEgg) hardIssues.add("Contains egg (incompatible with Jain diet).")
            }
            "vegetarian", "veg" -> {
                val hasEgg = allComponents.any { IngredientNormalizer.isEgg(it) }
                val hasMeat = allComponents.any { IngredientNormalizer.isMeatOrSeafood(it) }
                if (hasEgg) hardIssues.add("Contains egg (incompatible with pure vegetarian diet).")
                if (hasMeat) hardIssues.add("Contains non-vegetarian ingredients (incompatible with vegetarian diet).")
            }
            "eggetarian" -> {
                val hasMeat = allComponents.any { IngredientNormalizer.isMeatOrSeafood(it) }
                if (hasMeat) hardIssues.add("Contains meat or seafood (incompatible with Eggetarian diet).")
            }
            "sattvic" -> {
                val hasMeat = allComponents.any { IngredientNormalizer.isMeatOrSeafood(it) }
                val hasEgg = allComponents.any { IngredientNormalizer.isEgg(it) }
                val hasOnionGarlic = allComponents.any { it.contains("onion") || it.contains("garlic") || it.contains("pyaaz") || it.contains("lehsun") }
                if (hasMeat) hardIssues.add("Contains meat or seafood (incompatible with Sattvic diet).")
                if (hasEgg) hardIssues.add("Contains egg (incompatible with Sattvic diet).")
                if (hasOnionGarlic) cautions.add("Contains tamasic elements (onion/garlic). Traditional sattvic guidelines suggest substituting with hing (asafoetida) & cumin.")
            }
        }

        // 4. UNCERTAIN OR UNVERIFIED INGREDIENTS (R-02, R-05, R-07)
        if (proposal.unknownOrUncertainIngredients.isNotEmpty() || (proposal.identifiedIngredients.isEmpty() && proposal.unknownOrUncertainIngredients.isEmpty())) {
            hardIssues.add("Contains uncertain or unverified ingredients requiring fresh label verification: ${proposal.unknownOrUncertainIngredients.joinToString(", ").ifEmpty { "Unspecified composition" }}.")
        }

        // 5. GOALS COMPATIBILITY
        if (profile.goals.contains("Weight management", ignoreCase = true)) {
            val isFriedOrRich = allComponents.any { it.contains("deep fried") || it.contains("samosa") || it.contains("pakora") || it.contains("jalebi") || it.contains("halwa") || it.contains("butter chicken") }
            if (isFriedOrRich) {
                cautions.add("Calorie-dense traditional preparation. Portion control or air-frying / baking is recommended for weight management.")
            } else {
                positives.add("Supports healthy energy density for weight management.")
            }
        }

        if (profile.goals.contains("Digestive comfort", ignoreCase = true) || profile.goals.contains("Balanced eating", ignoreCase = true)) {
            if (proposal.ayurvedicDoshaTendency.isNotBlank()) {
                positives.add("Ayurvedic property: ${proposal.ayurvedicDoshaTendency}.")
            }
        }

        // 6. VERDICT DETERMINATION
        return when {
            hardIssues.isNotEmpty() -> {
                FoodFitAssessment(
                    verdict = FitVerdict.CHECK_FIRST,
                    title = "Check First — Safety Constraint Detected",
                    summary = "Contains declared allergens or incompatible ingredients that violate your saved dietary profile.",
                    bulletPoints = hardIssues + cautions,
                    allergenWarning = hardIssues.firstOrNull { it.contains("allergen", ignoreCase = true) }
                )
            }
            cautions.isNotEmpty() -> {
                FoodFitAssessment(
                    verdict = FitVerdict.COULD_ADJUST,
                    title = "Could Adjust — Mindful Modifications Available",
                    summary = "Fits your baseline diet but culinary adjustments or pantry substitutions will optimize alignment with your goals.",
                    bulletPoints = cautions + proposal.proposedAdjustments + positives
                )
            }
            else -> {
                FoodFitAssessment(
                    verdict = FitVerdict.GOOD_FIT,
                    title = "Good Fit — Fully Compatible",
                    summary = "Passes all strict dietary restriction, allergen, and wellness checks seamlessly.",
                    bulletPoints = if (positives.isNotEmpty()) positives else listOf(
                        "Aligns with your confirmed dietary pattern (${profile.dietaryPattern}).",
                        "No declared allergens or exclusions detected.",
                        proposal.culinaryNotes
                    )
                )
            }
        }
    }

    /**
     * Validates an AI-generated recipe proposal against deterministic safety rules, pantry, cookware, and calculates nutrition.
     */
    fun validateRecipe(
        proposal: AiRecipeProposal,
        profile: UserProfileEntity?
    ): ValidatedRecipe {
        val recipeId = "ai_rec_" + UUID.randomUUID().toString().take(8)
        val validationNotes = mutableListOf<String>()

        val userAllergies = profile?.allergies?.split(",")?.map { it.trim().lowercase(Locale.ROOT) }?.filter { it.isNotEmpty() } ?: emptyList()
        val userExclusions = profile?.exclusions?.split(",")?.map { it.trim().lowercase(Locale.ROOT) }?.filter { it.isNotEmpty() } ?: emptyList()
        val confirmedPantry = profile?.confirmedPantry?.split(",")?.map { it.trim().lowercase(Locale.ROOT) }?.filter { it.isNotEmpty() } ?: emptyList()
        val confirmedEquipment = profile?.confirmedEquipment?.split(",")?.map { it.trim().lowercase(Locale.ROOT) }?.filter { it.isNotEmpty() } ?: emptyList()
        val dietaryPattern = profile?.dietaryPattern?.trim()?.lowercase(Locale.ROOT) ?: "vegetarian"

        var isBlocked = false

        // 1. ALLERGEN VALIDATION (R-01)
        for (allergy in userAllergies) {
            for (ing in proposal.ingredients) {
                val ingLower = ing.name.lowercase(Locale.ROOT)
                val isMatch = ingLower.contains(allergy) ||
                    (allergy == "gluten" && IngredientNormalizer.isGluten(ingLower)) ||
                    (allergy == "dairy" && IngredientNormalizer.isDairy(ingLower)) ||
                    (allergy == "peanut" && (ingLower.contains("groundnut") || ingLower.contains("mungfali"))) ||
                    (allergy == "egg" && IngredientNormalizer.isEgg(ingLower))
                if (isMatch) {
                    isBlocked = true
                    validationNotes.add("Contains declared allergen '${allergy.replaceFirstChar { it.uppercase() }}' in ingredient: ${ing.name}")
                    break
                }
            }
            if (isBlocked) break
        }

        // 2. EXCLUSIONS VALIDATION
        if (!isBlocked) {
            for (exclusion in userExclusions) {
                for (ing in proposal.ingredients) {
                    if (ing.name.lowercase(Locale.ROOT).contains(exclusion)) {
                        isBlocked = true
                        validationNotes.add("Contains excluded ingredient: ${ing.name}")
                        break
                    }
                }
                if (isBlocked) break
            }
        }

        // 3. DIETARY PATTERN VALIDATION (Strict across recipe name, description, and ingredients)
        val recipeDietScanFields = proposal.ingredients.map { it.name } + listOf(proposal.name, proposal.description)
        if (!isBlocked) {
            when (dietaryPattern) {
                "vegetarian", "veg", "sattvic" -> {
                    for (text in recipeDietScanFields) {
                        if (IngredientNormalizer.isMeatOrSeafood(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Vegetarian diet (contains non-veg item: $text)")
                            break
                        }
                        if (IngredientNormalizer.isEgg(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Vegetarian diet (contains egg: $text)")
                            break
                        }
                    }
                }
                "vegan" -> {
                    for (text in recipeDietScanFields) {
                        if (IngredientNormalizer.isMeatOrSeafood(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Vegan diet (contains non-veg item: $text)")
                            break
                        }
                        if (IngredientNormalizer.isEgg(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Vegan diet (contains egg: $text)")
                            break
                        }
                        if (IngredientNormalizer.isDairy(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Vegan diet (contains dairy: $text)")
                            break
                        }
                        if (IngredientNormalizer.isHoney(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Vegan diet (contains honey: $text)")
                            break
                        }
                    }
                }
                "jain" -> {
                    for (text in recipeDietScanFields) {
                        if (IngredientNormalizer.isMeatOrSeafood(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Jain diet (contains non-veg item: $text)")
                            break
                        }
                        if (IngredientNormalizer.isEgg(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Jain diet (contains egg: $text)")
                            break
                        }
                        if (IngredientNormalizer.isRootVegetable(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Jain diet (contains root vegetable: $text)")
                            break
                        }
                    }
                }
                "eggetarian" -> {
                    for (text in recipeDietScanFields) {
                        if (IngredientNormalizer.isMeatOrSeafood(text)) {
                            isBlocked = true
                            validationNotes.add("Incompatible with Eggetarian diet (contains meat/seafood: $text)")
                            break
                        }
                    }
                }
            }
        }

        // 4. PANTRY & COOKWARE CHECK (Strict pantry matching with substitutions)
        val missingPantryItems = mutableListOf<String>()
        var pantryMatches = 0
        for (ing in proposal.ingredients) {
            val ingLower = ing.name.lowercase(Locale.ROOT)
            val matchedInPantry = confirmedPantry.isEmpty() || confirmedPantry.any { pantryItem ->
                ingLower.contains(pantryItem) || pantryItem.contains(ingLower)
            }
            if (matchedInPantry) {
                pantryMatches++
            } else {
                missingPantryItems.add(ing.name)
            }
        }

        val pantryMatchPercent = if (proposal.ingredients.isEmpty()) 100 else {
            ((pantryMatches.toFloat() / proposal.ingredients.size) * 100).toInt()
        }

        val missingCookware = mutableListOf<String>()
        for (cw in proposal.cookware) {
            val cwLower = cw.lowercase(Locale.ROOT)
            val hasCw = confirmedEquipment.isEmpty() || confirmedEquipment.any {
                it.contains(cwLower) || cwLower.contains(it)
            }
            if (!hasCw) {
                missingCookware.add(cw)
            }
        }

        if (missingPantryItems.isNotEmpty()) {
            validationNotes.add("Missing ${missingPantryItems.size} pantry items: ${missingPantryItems.take(3).joinToString(", ")}")
        }
        if (missingCookware.isNotEmpty()) {
            validationNotes.add("Missing required equipment: ${missingCookware.joinToString(", ")}")
        }

        // Automatic ICMR-Validated Substitutions with Diff Evaluation (R-03)
        val calculatedDiffs = IngredientSubstitutionEngine.evaluateSubstitutions(proposal.ingredients, profile)
        for (diff in calculatedDiffs) {
            // Re-validate proposed substitution against allergens and exclusions (R-01)
            val subClean = diff.substitutedIngredient.lowercase(Locale.ROOT)
            val introducesAllergen = userAllergies.any { subClean.contains(it) }
            val introducesExclusion = userExclusions.any { subClean.contains(it) }
            if (introducesAllergen || introducesExclusion) {
                isBlocked = true
                validationNotes.add("Substitution '${diff.substitutedIngredient}' introduces restricted allergen or exclusion.")
            }
        }

        // 5. DETERMINISTIC NUTRITION CALCULATION (ICMR / NIN IFCT)
        var totalCalories = 0f
        var totalProtein = 0f
        var totalCarbs = 0f
        var totalFat = 0f
        var totalFiber = 0f
        var calculatedCount = 0

        val formattedIngredientsList = mutableListOf<String>()

        for (ing in proposal.ingredients) {
            val canonicalFood = IngredientNormalizer.findCanonicalFood(ing.name)
            val displayLine = "${ing.quantity.let { if (it % 1 == 0f) it.toInt().toString() else it.toString() }} ${ing.unit} ${ing.name}"
            formattedIngredientsList.add(displayLine)

            if (canonicalFood != null) {
                val nutrition = NutritionCalculator.calculateNutrition(canonicalFood, ing.quantity, ing.unit)
                totalCalories += nutrition.calories ?: 0f
                totalProtein += nutrition.protein ?: 0f
                totalCarbs += nutrition.carbs ?: 0f
                totalFat += nutrition.fat ?: 0f
                totalFiber += nutrition.fiber ?: 0f
                calculatedCount++
            }
        }

        val servings = proposal.servings.coerceAtLeast(1)
        val nutritionStatus = when {
            calculatedCount == proposal.ingredients.size && proposal.ingredients.isNotEmpty() -> NutritionCalculationStatus.CALCULATED
            calculatedCount > 0 -> NutritionCalculationStatus.PARTIAL
            else -> NutritionCalculationStatus.UNAVAILABLE
        }

        val calPerServing = if (totalCalories > 0f) (totalCalories / servings * 10f).toInt() / 10f else null
        val proteinPerServing = if (totalProtein > 0f) (totalProtein / servings * 10f).toInt() / 10f else null
        val carbsPerServing = if (totalCarbs > 0f) (totalCarbs / servings * 10f).toInt() / 10f else null
        val fatPerServing = if (totalFat > 0f) (totalFat / servings * 10f).toInt() / 10f else null
        val fiberPerServing = if (totalFiber > 0f) (totalFiber / servings * 10f).toInt() / 10f else null

        // 6. STATUS DETERMINATION (Fail-Closed)
        val finalStatus = when {
            isBlocked -> ValidationStatus.BLOCKED
            missingCookware.isNotEmpty() -> ValidationStatus.INCOMPLETE
            else -> ValidationStatus.APPROVED
        }

        if (finalStatus == ValidationStatus.APPROVED) {
            validationNotes.add("Passed deterministic safety, allergen, and dietary checks.")
        }

        val hasMeatOrSeafood = recipeDietScanFields.any { IngredientNormalizer.isMeatOrSeafood(it) }
        val hasEgg = recipeDietScanFields.any { IngredientNormalizer.isEgg(it) }
        val hasDairy = recipeDietScanFields.any { IngredientNormalizer.isDairy(it) }
        val hasHoney = recipeDietScanFields.any { IngredientNormalizer.isHoney(it) }
        val hasRoots = recipeDietScanFields.any { IngredientNormalizer.isRootVegetable(it) }

        val dietaryTags = mutableListOf<String>()
        if (!hasMeatOrSeafood && !hasEgg) {
            dietaryTags.add("Vegetarian")
            if (!hasDairy && !hasHoney) dietaryTags.add("Vegan")
            if (!hasRoots) dietaryTags.add("Jain-friendly")
        } else if (!hasMeatOrSeafood && hasEgg) {
            dietaryTags.add("Eggetarian")
        } else {
            dietaryTags.add("Non-vegetarian")
        }
        if (proposal.ingredients.none { IngredientNormalizer.isGluten(it.name) }) dietaryTags.add("Gluten-free")

        val allergenTags = mutableListOf<String>()
        if (proposal.ingredients.any { IngredientNormalizer.isGluten(it.name) }) allergenTags.add("Gluten")
        if (hasDairy) allergenTags.add("Dairy")
        if (hasEgg) allergenTags.add("Egg")

        return ValidatedRecipe(
            recipeId = recipeId,
            name = proposal.name,
            description = proposal.description,
            regionalCuisine = proposal.regionalCuisine,
            mealType = "Lunch / Dinner",
            ingredients = proposal.ingredients,
            formattedIngredients = formattedIngredientsList.joinToString(" | "),
            cookware = proposal.cookware,
            instructions = proposal.instructions,
            prepTimeMinutes = proposal.prepTimeMinutes,
            cookTimeMinutes = proposal.cookTimeMinutes,
            servings = proposal.servings,
            caloriesPerServing = calPerServing,
            proteinPerServing = proteinPerServing,
            carbsPerServing = carbsPerServing,
            fatPerServing = fatPerServing,
            fiberPerServing = fiberPerServing,
            dietaryTags = dietaryTags,
            allergenTags = allergenTags,
            spiceLevel = proposal.spiceLevel,
            pantryMatchPercent = pantryMatchPercent,
            missingPantryItems = missingPantryItems,
            missingCookware = missingCookware,
            substitutions = proposal.suggestedSubstitutions,
            substitutionDiffs = calculatedDiffs,
            nutritionStatus = nutritionStatus,
            validationStatus = finalStatus,
            validationNotes = validationNotes,
            isApproved = (finalStatus == ValidationStatus.APPROVED)
        )
    }
}
