package com.example.domain

import com.example.data.local.entity.FoodEntity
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

    /**
     * Converts a given portion quantity and household unit into grams based on dish density.
     * Indian household units vary: 1 katori of rice is denser (~150g) than cooked dal (~180g)
     * or sambhar (~200g) or dry sabzi (~120-150g).
     */
    fun calculateGrams(food: FoodEntity?, portionQuantity: Float, unit: String): Float {
        if (portionQuantity <= 0f) return 0f
        return when (unit.lowercase()) {
            "gram", "g", "grams" -> portionQuantity
            "roti", "phulka" -> {
                if (food != null && food.gramsPerDefaultUnit > 0) {
                    portionQuantity * food.gramsPerDefaultUnit
                } else {
                    portionQuantity * 30f // standard whole wheat phulka is ~30g
                }
            }
            "katori", "bowl" -> {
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
            "piece", "pc", "pieces" -> {
                if (food != null && food.gramsPerDefaultUnit > 0) {
                    portionQuantity * food.gramsPerDefaultUnit
                } else {
                    portionQuantity * 40f
                }
            }
            "cup" -> {
                if (food != null && food.category == "Beverage") {
                    portionQuantity * 150f // 150ml Indian chai cup
                } else {
                    portionQuantity * 200f
                }
            }
            "spoon", "tbsp" -> portionQuantity * 15f
            "tsp" -> portionQuantity * 5f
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
     * Missing values are kept null (displayed as "Unknown" or "Unavailable" in UI).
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
