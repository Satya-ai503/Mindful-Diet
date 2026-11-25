package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val id: String,
    val email: String,
    val fullName: String,
    val passwordHash: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey
    val userId: String,
    val goals: String = "", // Comma-separated: "Balanced eating,Healthy eating habits"
    val dietaryPattern: String = "Vegetarian", // Vegetarian, Vegan, Jain, Eggetarian, Non-vegetarian
    val regionalPreferences: String = "North Indian,South Indian",
    val spiceLevel: String = "Medium", // Mild, Medium, Spicy
    val age: Int? = null,
    val heightCm: Float? = null,
    val weightKg: Float? = null,
    val activityLevel: String = "Lightly Active", // Sedentary, Lightly Active, Moderately Active, Very Active
    val dailyStepTarget: Int = 8000,
    val dailyWaterTargetMl: Int = 2500,
    val allergies: String = "", // Comma-separated: "Peanuts,Dairy"
    val exclusions: String = "", // Comma-separated: "Refined sugar,Onion"
    val confirmedPantry: String = "", // Comma-separated list of confirmed ingredients
    val confirmedEquipment: String = "Kadai,Tawa,Pressure Cooker", // Comma-separated
    val targetCalories: Int? = null, // Approved calorie target or null if unapproved/uncalculated
    val isOnboarded: Boolean = false,
    val highContrastTheme: Boolean = false,
    val darkModeTheme: Boolean = false,
    val themeMode: String = "system", // "system", "light", "dark"
    val profileRevision: Long = 1L
)

@Entity(tableName = "foods")
data class FoodEntity(
    @PrimaryKey
    val foodId: String,
    val name: String,
    val regionalNames: String, // e.g. "Phulka, Chapati"
    val category: String, // Grain, Dal/Pulse, Vegetable/Sabzi, Dairy, Breakfast, Snack, Beverage
    val caloriesPer100g: Float?,
    val proteinPer100g: Float?,
    val carbsPer100g: Float?,
    val fatPer100g: Float?,
    val fiberPer100g: Float?,
    val defaultUnit: String, // "Roti", "Katori", "Piece", "Cup", "Spoon", "Gram"
    val gramsPerDefaultUnit: Float, // e.g. 30g for 1 Roti, 180g for 1 Katori dal
    val preparationState: String, // Cooked, Raw, Boiled, Roasted
    val allergenTags: String = "", // e.g. "Gluten", "Dairy", "Peanuts", "Mustard"
    val dietaryTags: String = "Vegetarian", // e.g. "Vegetarian,Jain,Vegan"
    val dataSource: String = "Indian Food Composition Tables (IFCT) / ICMR",
    val version: String = "2026.1"
)

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey
    val recipeId: String,
    val name: String,
    val regionalCuisine: String, // North Indian, South Indian, Odia, Bengali, Gujarati, Maharashtrian
    val mealType: String, // Breakfast, Lunch, Dinner, Snack
    val ingredients: String, // Formatted list of ingredients: "1 cup Moong Dal|1/2 tsp Turmeric|1 tbsp Ghee|..."
    val ingredientNames: String, // Comma-separated normalized names: "Moong Dal,Turmeric,Ghee,Cumin"
    val cookware: String, // "Pressure Cooker,Tadka Pan"
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val instructions: String, // Step 1...|Step 2...
    val servingSize: String, // "1 bowl (approx 220g)"
    val caloriesPerServing: Float?,
    val proteinPerServing: Float?,
    val carbsPerServing: Float?,
    val fatPerServing: Float?,
    val fiberPerServing: Float?,
    val dietaryTags: String, // "Vegetarian,Gluten-free"
    val allergenTags: String, // "Dairy"
    val spiceLevel: String // Mild, Medium, Spicy
)

/**
 * Canonical single meal container per (userId, dateString, category).
 * Enforces the cross-module Single Meal Logging Contract persistently at the SQLite boundary.
 */
@Entity(
    tableName = "meal_containers",
    indices = [
        Index(value = ["userId", "dateString", "category"], unique = true)
    ]
)
data class MealContainerEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val dateString: String, // Local calendar date "YYYY-MM-DD"
    val category: String,   // Breakfast, Lunch, Dinner, Snacks
    val revision: Long = 1L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meal_logs",
    indices = [
        Index(value = ["containerId"]),
        Index(value = ["userId", "dateString"])
    ]
)
data class MealLogEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val mealType: String, // Breakfast, Lunch, Dinner, Snacks
    val dateString: String, // Local calendar date "YYYY-MM-DD"
    val foodName: String,
    val portionQuantity: Float,
    val portionUnit: String, // Katori, Roti, Piece, Cup, Spoon, Gram
    val calculatedGrams: Float,
    val calories: Float?,
    val protein: Float?,
    val carbs: Float?,
    val fat: Float?,
    val fiber: Float?,
    val isConfirmed: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val containerId: String = "",
    val consumedAt: Long = createdAt,
    val nutritionSource: String = "ICMR/IFCT",
    val servingBasis: String = "per serving",
    val isNutritionPartial: Boolean = false,
    val clientMutationId: String = "",
    val containerRevision: Long = 1L
)

/**
 * Effective-dated target history so changing goals never retroactively alters historical
 * Progress & Trends target comparisons or historical meal/water/step records.
 */
@Entity(
    tableName = "target_history",
    indices = [
        Index(value = ["userId", "effectiveFromDate"], unique = true)
    ]
)
data class TargetHistoryEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val effectiveFromDate: String, // Local calendar date "YYYY-MM-DD"
    val targetCalories: Int?,
    val dailyWaterTargetMl: Int?,
    val dailyStepTarget: Int?,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val dateString: String, // "YYYY-MM-DD"
    val amountMl: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val dateString: String, // "YYYY-MM-DD"
    val steps: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_feedbacks")
data class FeedbackEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val userName: String,
    val userEmail: String,
    val category: String, // General, AI Assessment, Recipes, Diet & Nutrition, Bug Report, Feature Request
    val rating: Int, // 1 to 5
    val title: String,
    val comment: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "Under Review" // Under Review, Planned, Implemented
)
