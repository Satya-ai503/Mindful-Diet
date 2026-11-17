package com.example.domain

import com.example.data.local.PreloadedData
import com.example.data.local.entity.FoodEntity
import com.example.domain.ai.AiMealNutritionEstimate
import kotlin.math.roundToInt

data class CalculatedNutrition(
    val calculatedGrams: Float,
    val calories: Float?,
    val protein: Float?,
    val carbs: Float?,
    val fat: Float?,
    val fiber: Float?
)

data class CalorieEstimateResult(
    val estimatedCalories: Int?,
    val bmr: Int?,
    val tdee: Int?,
    val methodExplanation: String,
    val isAvailable: Boolean
)

object NutritionCalculator {

    val STANDARD_UNIT_OPTIONS: List<String> = listOf(
        "Katori",
        "Roti",
        "Piece",
        "Cup",
        "Plate",
        "Bowl",
        "Glass",
        "Tablespoon (tbsp)",
        "Teaspoon (tsp)",
        "Gram (g)",
        "Milliliter (ml)"
    )

    /**
     * Converts a given portion quantity and household unit into grams based on dish density.
     * Indian household units vary: 1 katori of rice is denser (~150g) than cooked dal (~180g)
     * or sambhar (~200g) or dry sabzi (~120-150g).
     */
    fun calculateGrams(food: FoodEntity?, portionQuantity: Float, unit: String): Float {
        if (portionQuantity <= 0f) return 0f
        val cleanUnit = unit.trim().lowercase()
        return when {
            cleanUnit == "gram" || cleanUnit == "g" || cleanUnit == "grams" || cleanUnit.startsWith("gram") -> portionQuantity
            cleanUnit == "ml" || cleanUnit == "milliliter" || cleanUnit.startsWith("milliliter") -> portionQuantity
            cleanUnit == "roti" || cleanUnit == "phulka" || cleanUnit == "chapati" -> {
                if (food != null && food.gramsPerDefaultUnit > 0 && food.defaultUnit.equals("Roti", ignoreCase = true)) {
                    portionQuantity * food.gramsPerDefaultUnit
                } else {
                    portionQuantity * 35f // standard whole wheat roti/phulka is ~35g
                }
            }
            cleanUnit == "katori" || cleanUnit == "bowl" -> {
                if (food != null) {
                    when (food.category) {
                        "Grain" -> portionQuantity * 150f
                        "Dal/Pulse" -> portionQuantity * 180f
                        "Vegetable/Sabzi" -> portionQuantity * 140f
                        "Dairy" -> portionQuantity * 150f
                        "Breakfast" -> portionQuantity * 150f
                        else -> portionQuantity * food.gramsPerDefaultUnit.coerceAtLeast(100f)
                    }
                } else {
                    portionQuantity * 150f
                }
            }
            cleanUnit == "plate" || cleanUnit == "thali" || cleanUnit == "serving" -> {
                if (food != null && food.gramsPerDefaultUnit >= 180f) {
                    portionQuantity * food.gramsPerDefaultUnit
                } else {
                    portionQuantity * 250f
                }
            }
            cleanUnit == "glass" -> portionQuantity * 250f
            cleanUnit == "piece" || cleanUnit == "pc" || cleanUnit == "pieces" -> {
                if (food != null && food.gramsPerDefaultUnit > 0 && food.defaultUnit.equals("Piece", ignoreCase = true)) {
                    portionQuantity * food.gramsPerDefaultUnit
                } else {
                    portionQuantity * 45f
                }
            }
            cleanUnit == "cup" -> {
                if (food != null && food.category == "Beverage") {
                    portionQuantity * 150f // 150ml Indian chai cup
                } else {
                    portionQuantity * 200f
                }
            }
            cleanUnit == "spoon" || cleanUnit == "tbsp" || cleanUnit.contains("tablespoon") -> portionQuantity * 15f
            cleanUnit == "tsp" || cleanUnit.contains("teaspoon") -> portionQuantity * 5f
            else -> {
                if (food != null && food.gramsPerDefaultUnit > 0) {
                    portionQuantity * food.gramsPerDefaultUnit
                } else {
                    portionQuantity * 100f
                }
            }
        }
    }

    /**
     * Computes calories and macronutrients strictly from 100g reference values.
     */
    fun calculateNutrition(food: FoodEntity, portionQuantity: Float, unit: String): CalculatedNutrition {
        val grams = calculateGrams(food, portionQuantity, unit)
        val multiplier = grams / 100f

        val calories = food.caloriesPer100g?.let { (it * multiplier * 10f).roundToInt() / 10f }
        val protein = food.proteinPer100g?.let { (it * multiplier * 10f).roundToInt() / 10f }
        val carbs = food.carbsPer100g?.let { (it * multiplier * 10f).roundToInt() / 10f }
        val fat = food.fatPer100g?.let { (it * multiplier * 10f).roundToInt() / 10f }
        val fiber = food.fiberPer100g?.let { (it * multiplier * 10f).roundToInt() / 10f }

        return CalculatedNutrition(
            calculatedGrams = grams,
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat,
            fiber = fiber
        )
    }

    /**
     * Calculates nutrition for a custom or AI-estimated meal according to the selected quantity and unit.
     */
    fun calculateFromEstimate(
        estimate: AiMealNutritionEstimate,
        portionQuantity: Float,
        unit: String
    ): CalculatedNutrition {
        val virtualFood = FoodEntity(
            foodId = "ai_est_${estimate.mealName.lowercase().hashCode()}",
            name = estimate.mealName,
            regionalNames = "",
            category = estimate.category,
            preparationState = "Prepared",
            defaultUnit = "Katori",
            gramsPerDefaultUnit = estimate.gramsPerDefaultUnit,
            caloriesPer100g = estimate.caloriesPer100g,
            proteinPer100g = estimate.proteinPer100g,
            carbsPer100g = estimate.carbsPer100g,
            fatPer100g = estimate.fatPer100g,
            fiberPer100g = estimate.fiberPer100g,
            allergenTags = "",
            dietaryTags = ""
        )
        return calculateNutrition(virtualFood, portionQuantity, unit)
    }

    /**
     * Provides an instant ICMR-grounded nutritional profile per 100g for any entered meal or dish name
     * by matching against the database, preloaded recipes, or culinary category composition.
     */
    fun estimateBaselineMealNutrition(
        mealName: String,
        allFoods: List<FoodEntity> = emptyList()
    ): AiMealNutritionEstimate {
        val trimmed = mealName.trim()
        if (trimmed.isBlank()) {
            return AiMealNutritionEstimate(
                mealName = "",
                category = "Main",
                caloriesPer100g = 140f,
                proteinPer100g = 5.0f,
                carbsPer100g = 18.0f,
                fatPer100g = 4.5f,
                fiberPer100g = 2.5f,
                gramsPerDefaultUnit = 150f,
                isAiGenerated = false
            )
        }

        val foodsPool = allFoods.ifEmpty { PreloadedData.foods }
        val exactOrPartialFood = foodsPool.firstOrNull {
            it.name.equals(trimmed, ignoreCase = true) ||
                it.regionalNames.split(",").any { r -> r.trim().equals(trimmed, ignoreCase = true) }
        } ?: foodsPool.firstOrNull {
            it.name.contains(trimmed, ignoreCase = true) ||
                trimmed.contains(it.name.substringBefore("(").trim(), ignoreCase = true) ||
                it.regionalNames.contains(trimmed, ignoreCase = true)
        }

        if (exactOrPartialFood != null) {
            return AiMealNutritionEstimate(
                mealName = exactOrPartialFood.name,
                category = exactOrPartialFood.category,
                caloriesPer100g = exactOrPartialFood.caloriesPer100g ?: 140f,
                proteinPer100g = exactOrPartialFood.proteinPer100g ?: 5.0f,
                carbsPer100g = exactOrPartialFood.carbsPer100g ?: 18.0f,
                fatPer100g = exactOrPartialFood.fatPer100g ?: 4.5f,
                fiberPer100g = exactOrPartialFood.fiberPer100g ?: 2.5f,
                gramsPerDefaultUnit = exactOrPartialFood.gramsPerDefaultUnit.coerceAtLeast(30f),
                isAiGenerated = true
            )
        }

        val lower = trimmed.lowercase()
        return when {
            lower.contains("paneer") || lower.contains("पनीर") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Dairy",
                caloriesPer100g = 215f,
                proteinPer100g = 11.5f,
                carbsPer100g = 7.5f,
                fatPer100g = 15.5f,
                fiberPer100g = 1.5f,
                gramsPerDefaultUnit = 150f,
                isAiGenerated = true
            )
            lower.contains("chicken") || lower.contains("mutton") || lower.contains("fish") || lower.contains("चिकन") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Main",
                caloriesPer100g = 185f,
                proteinPer100g = 16.5f,
                carbsPer100g = 5.0f,
                fatPer100g = 10.5f,
                fiberPer100g = 1.0f,
                gramsPerDefaultUnit = 160f,
                isAiGenerated = true
            )
            lower.contains("egg") || lower.contains("omelette") || lower.contains("अंडा") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Breakfast",
                caloriesPer100g = 155f,
                proteinPer100g = 12.6f,
                carbsPer100g = 1.2f,
                fatPer100g = 10.6f,
                fiberPer100g = 0f,
                gramsPerDefaultUnit = 50f,
                isAiGenerated = true
            )
            lower.contains("dal") || lower.contains("rajma") || lower.contains("chole") || lower.contains("sambar") || lower.contains("दाल") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Dal/Pulse",
                caloriesPer100g = 125f,
                proteinPer100g = 6.8f,
                carbsPer100g = 16.5f,
                fatPer100g = 3.6f,
                fiberPer100g = 4.2f,
                gramsPerDefaultUnit = 180f,
                isAiGenerated = true
            )
            lower.contains("roti") || lower.contains("chapati") || lower.contains("phulka") || lower.contains("paratha") || lower.contains("naan") || lower.contains("रोटी") || lower.contains("पराठा") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Grain",
                caloriesPer100g = if (lower.contains("paratha") || lower.contains("पराठा")) 260f else 240f,
                proteinPer100g = 7.8f,
                carbsPer100g = 43.0f,
                fatPer100g = if (lower.contains("paratha") || lower.contains("पराठा")) 8.5f else 3.2f,
                fiberPer100g = 4.5f,
                gramsPerDefaultUnit = if (lower.contains("paratha") || lower.contains("पराठा")) 60f else 35f,
                isAiGenerated = true
            )
            lower.contains("rice") || lower.contains("biryani") || lower.contains("pulao") || lower.contains("khichdi") || lower.contains("चावल") || lower.contains("खिचड़ी") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Grain",
                caloriesPer100g = if (lower.contains("biryani") || lower.contains("pulao")) 165f else 130f,
                proteinPer100g = if (lower.contains("khichdi") || lower.contains("biryani")) 5.2f else 2.8f,
                carbsPer100g = 24.5f,
                fatPer100g = if (lower.contains("biryani") || lower.contains("pulao")) 5.2f else 1.5f,
                fiberPer100g = 1.8f,
                gramsPerDefaultUnit = 150f,
                isAiGenerated = true
            )
            lower.contains("dosa") || lower.contains("idli") || lower.contains("poha") || lower.contains("upma") || lower.contains("डोसा") || lower.contains("इडली") || lower.contains("पोहा") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Breakfast",
                caloriesPer100g = 158f,
                proteinPer100g = 4.2f,
                carbsPer100g = 26.0f,
                fatPer100g = 4.2f,
                fiberPer100g = 2.2f,
                gramsPerDefaultUnit = 120f,
                isAiGenerated = true
            )
            lower.contains("samosa") || lower.contains("pakora") || lower.contains("kachori") || lower.contains("vada") || lower.contains("समोसा") -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Snack",
                caloriesPer100g = 295f,
                proteinPer100g = 5.5f,
                carbsPer100g = 32.0f,
                fatPer100g = 16.0f,
                fiberPer100g = 2.5f,
                gramsPerDefaultUnit = 60f,
                isAiGenerated = true
            )
            else -> AiMealNutritionEstimate(
                mealName = trimmed,
                category = "Vegetable/Sabzi",
                caloriesPer100g = 135f,
                proteinPer100g = 4.8f,
                carbsPer100g = 16.2f,
                fatPer100g = 5.4f,
                fiberPer100g = 3.0f,
                gramsPerDefaultUnit = 150f,
                isAiGenerated = true
            )
        }
    }

    /**
     * Computes BMR and TDEE using the standard Mifflin-St Jeor Equation and ICMR Physical Activity Ratios.
     * If age, height, or weight is missing, returns "Personalized estimate unavailable."
     */
    fun estimateDailyCalorieNeed(
        age: Int?,
        heightCm: Float?,
        weightKg: Float?,
        activityLevel: String,
        goals: String
    ): CalorieEstimateResult {
        if (age == null || heightCm == null || weightKg == null || age <= 0 || heightCm <= 0 || weightKg <= 0) {
            return CalorieEstimateResult(
                estimatedCalories = null,
                bmr = null,
                tdee = null,
                methodExplanation = "Personalized estimate unavailable. Age, height, and weight are required to calculate energy expenditure mathematically.",
                isAvailable = false
            )
        }

        // Gender-neutral baseline Mifflin-St Jeor (midpoint between male +5 and female -161: approx -78)
        val bmr = (10f * weightKg + 6.25f * heightCm - 5f * age - 78f).roundToInt()

        val activityMultiplier = when (activityLevel.lowercase()) {
            "sedentary" -> 1.2f
            "lightly active" -> 1.375f
            "moderately active" -> 1.55f
            "very active" -> 1.725f
            else -> 1.375f
        }

        val tdee = (bmr * activityMultiplier).roundToInt()

        // Adjust based on explicit goal
        val adjustedCalories = when {
            goals.contains("Weight management", ignoreCase = true) -> (tdee - 350).coerceAtLeast(1400)
            else -> tdee
        }

        val explanation = "Calculated using the Mifflin-St Jeor formula (BMR = ${bmr} kcal) with an ICMR Activity Ratio factor of $activityMultiplier for '$activityLevel' activity (TDEE = ${tdee} kcal). Adjusted for goal: $adjustedCalories kcal/day."

        return CalorieEstimateResult(
            estimatedCalories = adjustedCalories,
            bmr = bmr,
            tdee = tdee,
            methodExplanation = explanation,
            isAvailable = true
        )
    }

    /**
     * Converts height in feet and inches into centimeters.
     * Returns null if neither feet nor inches has been entered.
     */
    fun feetInchesToCm(feetStr: String, inchesStr: String): Float? {
        val f = feetStr.trim().toIntOrNull()
        val i = inchesStr.trim().toFloatOrNull()
        if (f == null && i == null) return null
        val totalInches = (f ?: 0) * 12f + (i ?: 0f)
        if (totalInches <= 0f) return null
        return (totalInches * 2.54f * 10f).roundToInt() / 10f
    }

    /**
     * Converts height in centimeters into a pair of feet and inches (e.g. "5" to "11").
     */
    fun cmToFeetInches(cm: Float?): Pair<String, String> {
        if (cm == null || cm <= 0f) return "" to ""
        val totalInches = cm / 2.54f
        var feet = (totalInches / 12f).toInt()
        var inches = (totalInches % 12f).roundToInt()
        if (inches >= 12) {
            feet += 1
            inches = 0
        }
        return feet.toString() to inches.toString()
    }
}
