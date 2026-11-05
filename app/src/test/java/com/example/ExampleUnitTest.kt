package com.example

import com.example.data.local.PreloadedData
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.FitVerdict
import com.example.domain.FoodFitEngine
import com.example.domain.NutritionCalculator
import com.example.domain.RecipeRecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testHouseholdPortionGramsCalculation() {
        val rotiFood = PreloadedData.foods.first { it.foodId == "food_roti" }
        val rotiGrams = NutritionCalculator.calculateGrams(rotiFood, 2f, "Roti")
        assertEquals(60f, rotiGrams, 0.1f)

        val dalFood = PreloadedData.foods.first { it.foodId == "food_moong_dal" }
        val dalGrams = NutritionCalculator.calculateGrams(dalFood, 1f, "Katori")
        assertEquals(180f, dalGrams, 0.1f)

        val directGrams = NutritionCalculator.calculateGrams(null, 150f, "Gram")
        assertEquals(150f, directGrams, 0.1f)
    }

    @Test
    fun testNutritionCalculationAccuracy() {
        val rotiFood = PreloadedData.foods.first { it.foodId == "food_roti" }
        // 2 Rotis = 60g. Per 100g = 283.3 kcal, 10g protein.
        // For 60g: ~170 kcal, ~6g protein
        val nutrition = NutritionCalculator.calculateNutrition(rotiFood, 2f, "Roti")
        assertEquals(60f, nutrition.calculatedGrams, 0.1f)
        assertNotNull(nutrition.calories)
        assertTrue(nutrition.calories!! in 165f..175f)
        assertTrue(nutrition.protein!! in 5.8f..6.2f)
    }

    @Test
    fun testCalorieEstimationWithMissingData() {
        // Missing age/height/weight should return unavailable without inventing numbers
        val result = NutritionCalculator.estimateDailyCalorieNeed(
            age = null,
            heightCm = 175f,
            weightKg = 70f,
            activityLevel = "Lightly Active",
            goals = "Balanced eating"
        )
        assertFalse(result.isAvailable)
        assertNull(result.estimatedCalories)
        assertTrue(result.methodExplanation.contains("Personalized estimate unavailable"))
    }

    @Test
    fun testCalorieEstimationWithValidData() {
        // 25 yrs, 175 cm, 70 kg, Lightly Active
        val result = NutritionCalculator.estimateDailyCalorieNeed(
            age = 25,
            heightCm = 175f,
            weightKg = 70f,
            activityLevel = "Lightly Active",
            goals = "Balanced eating"
        )
        assertTrue(result.isAvailable)
        assertNotNull(result.estimatedCalories)
        assertTrue(result.estimatedCalories!! > 1500)
    }

    @Test
    fun testFoodFitAllergenDetection() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "Peanuts,Mustard",
            dietaryPattern = "Vegetarian"
        )
        // Poha contains peanuts and mustard in preloaded dataset
        val poha = PreloadedData.foods.first { it.foodId == "food_poha" }
        val assessment = FoodFitEngine.assessFood(poha, profile)
        assertEquals(FitVerdict.CHECK_FIRST, assessment.verdict)
        assertNotNull(assessment.allergenWarning)
    }

    @Test
    fun testRecipeAllergyExclusion() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "Dairy",
            dietaryPattern = "Vegetarian"
        )
        val palakPaneerRecipe = PreloadedData.recipes.first { it.recipeId == "rec_palak_paneer" }
        val evaluation = RecipeRecommendationEngine.evaluateRecipe(palakPaneerRecipe, profile)
        assertFalse(evaluation.isSuitable)
        assertTrue(evaluation.reasonBlocked?.contains("Contains declared allergen: Dairy") == true)
    }

    @Test
    fun testRecipeDietaryVeganExclusion() {
        val profile = UserProfileEntity(
            userId = "test_user",
            allergies = "",
            dietaryPattern = "Vegan"
        )
        val eggBhurji = PreloadedData.recipes.first { it.recipeId == "rec_egg_bhurji_roti" }
        val evaluation = RecipeRecommendationEngine.evaluateRecipe(eggBhurji, profile)
        assertFalse(evaluation.isSuitable)
    }
}
