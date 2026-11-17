package com.example.domain.ai

import com.example.data.local.entity.UserProfileEntity

enum class ValidationStatus {
    DRAFT,
    VALIDATING,
    APPROVED,
    BLOCKED,
    INCOMPLETE,
    STALE
}

enum class NutritionCalculationStatus {
    CALCULATED,
    PARTIAL,
    UNAVAILABLE
}

data class SubstitutionDiff(
    val originalIngredient: String,
    val substitutedIngredient: String,
    val reason: String,
    val isApproved: Boolean = true
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isFromUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiFoodFitRequest(
    val query: String,
    val profile: UserProfileEntity?,
    val mealContext: String? = null
)

data class AiFoodFitProposal(
    val dishName: String,
    val identifiedIngredients: List<String>,
    val unknownOrUncertainIngredients: List<String>,
    val intendedCategory: String, // Breakfast, Main, Snack, Beverage, Dessert
    val ayurvedicDoshaTendency: String, // Vata-pacifying, Pitta-aggravating, etc.
    val culinaryNotes: String,
    val proposedAdjustments: List<String>
)

data class AiIngredientItem(
    val canonicalId: String? = null,
    val name: String,
    val quantity: Float,
    val unit: String
)

data class AiRecipeProposal(
    val name: String,
    val description: String,
    val ingredients: List<AiIngredientItem>,
    val cookware: List<String>,
    val instructions: List<String>,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val regionalCuisine: String,
    val spiceLevel: String,
    val suggestedSubstitutions: List<String>
)

data class ValidatedRecipe(
    val recipeId: String,
    val name: String,
    val description: String,
    val regionalCuisine: String,
    val mealType: String,
    val ingredients: List<AiIngredientItem>,
    val formattedIngredients: String,
    val cookware: List<String>,
    val instructions: List<String>,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val caloriesPerServing: Float?,
    val proteinPerServing: Float?,
    val carbsPerServing: Float?,
    val fatPerServing: Float?,
    val fiberPerServing: Float?,
    val dietaryTags: List<String>,
    val allergenTags: List<String>,
    val spiceLevel: String,
    val pantryMatchPercent: Int,
    val missingPantryItems: List<String>,
    val missingCookware: List<String>,
    val substitutions: List<String>,
    val substitutionDiffs: List<SubstitutionDiff> = emptyList(),
    val nutritionStatus: NutritionCalculationStatus,
    val validationStatus: ValidationStatus,
    val validationNotes: List<String>,
    val isApproved: Boolean
)

data class AiMealNutritionEstimate(
    val mealName: String,
    val category: String = "Main",
    val caloriesPer100g: Float,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val fiberPer100g: Float = 2.0f,
    val gramsPerDefaultUnit: Float = 150f,
    val isAiGenerated: Boolean = true
)

