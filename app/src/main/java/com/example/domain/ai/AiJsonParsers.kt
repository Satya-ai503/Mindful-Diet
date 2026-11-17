package com.example.domain.ai

import android.util.Log
import org.json.JSONObject

object AiJsonParsers {
    private const val TAG = "AiJsonParsers"

    fun sanitizeJson(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```json", ignoreCase = true)) {
            text = text.substring(7)
        } else if (text.startsWith("```")) {
            text = text.substring(3)
        }
        if (text.endsWith("```")) {
            text = text.substring(0, text.length - 3)
        }
        return text.trim()
    }

    fun parseFoodFitJson(jsonText: String, query: String): Result<AiFoodFitProposal> {
        return try {
            val sanitized = sanitizeJson(jsonText)
            val json = JSONObject(sanitized)
            val dishName = json.optString("dishName", query)

            val identifiedArray = json.optJSONArray("identifiedIngredients")
            val identifiedList = mutableListOf<String>()
            if (identifiedArray != null) {
                for (i in 0 until identifiedArray.length()) {
                    identifiedList.add(identifiedArray.getString(i))
                }
            }

            val uncertainArray = json.optJSONArray("unknownOrUncertainIngredients")
            val uncertainList = mutableListOf<String>()
            if (uncertainArray != null) {
                for (i in 0 until uncertainArray.length()) {
                    uncertainList.add(uncertainArray.getString(i))
                }
            }

            val adjustmentsArray = json.optJSONArray("proposedAdjustments")
            val adjustmentsList = mutableListOf<String>()
            if (adjustmentsArray != null) {
                for (i in 0 until adjustmentsArray.length()) {
                    adjustmentsList.add(adjustmentsArray.getString(i))
                }
            }

            Result.success(
                AiFoodFitProposal(
                    dishName = dishName,
                    identifiedIngredients = identifiedList,
                    unknownOrUncertainIngredients = uncertainList,
                    intendedCategory = json.optString("intendedCategory", "Main"),
                    ayurvedicDoshaTendency = json.optString("ayurvedicDoshaTendency", "Tridoshic"),
                    culinaryNotes = json.optString("culinaryNotes", "Traditional Indian preparation."),
                    proposedAdjustments = adjustmentsList
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing food-fit JSON: $jsonText", e)
            Result.failure(Exception("Malformed AI food-fit schema response: ${e.message}"))
        }
    }

    fun parseRecipesJson(jsonText: String, count: Int): Result<List<AiRecipeProposal>> {
        return try {
            val sanitized = sanitizeJson(jsonText)
            val recipesArray = if (sanitized.startsWith("[")) {
                org.json.JSONArray(sanitized)
            } else {
                val json = JSONObject(sanitized)
                json.optJSONArray("recipes")
                    ?: json.optJSONArray("recipeList")
                    ?: json.optJSONArray("items")
                    ?: org.json.JSONArray().apply {
                        if (json.has("name")) {
                            put(json)
                        }
                    }
            }

            val resultList = mutableListOf<AiRecipeProposal>()

            for (i in 0 until recipesArray.length().coerceAtMost(count)) {
                val rObj = recipesArray.getJSONObject(i)
                val name = rObj.getString("name")
                val description = rObj.optString("description", "")
                val prepTime = rObj.optInt("prepTimeMinutes", 15)
                val cookTime = rObj.optInt("cookTimeMinutes", 20)
                val servings = rObj.optInt("servings", 2)
                val regional = rObj.optString("regionalCuisine", "Traditional")
                val spice = rObj.optString("spiceLevel", "Medium")

                val ingArray = rObj.optJSONArray("ingredients")
                val ingList = mutableListOf<AiIngredientItem>()
                if (ingArray != null) {
                    for (j in 0 until ingArray.length()) {
                        val ingObj = ingArray.getJSONObject(j)
                        ingList.add(
                            AiIngredientItem(
                                canonicalId = null,
                                name = ingObj.getString("name"),
                                quantity = ingObj.optDouble("quantity", 1.0).toFloat(),
                                unit = ingObj.optString("unit", "piece")
                            )
                        )
                    }
                }

                val cwArray = rObj.optJSONArray("cookware")
                val cwList = if (cwArray != null) {
                    (0 until cwArray.length()).map { cwArray.getString(it) }
                } else emptyList()

                val instArray = rObj.optJSONArray("instructions")
                val instList = if (instArray != null) {
                    (0 until instArray.length()).map { instArray.getString(it) }
                } else emptyList()

                val subsArray = rObj.optJSONArray("suggestedSubstitutions")
                val subsList = if (subsArray != null) {
                    (0 until subsArray.length()).map { subsArray.getString(it) }
                } else emptyList()

                resultList.add(
                    AiRecipeProposal(
                        name = name,
                        description = description,
                        ingredients = ingList,
                        cookware = cwList,
                        instructions = instList,
                        prepTimeMinutes = prepTime,
                        cookTimeMinutes = cookTime,
                        servings = servings,
                        regionalCuisine = regional,
                        spiceLevel = spice,
                        suggestedSubstitutions = subsList
                    )
                )
            }
            Result.success(resultList)
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing recipe JSON: $jsonText", e)
            Result.failure(Exception("Malformed AI recipe schema response: ${e.message}"))
        }
    }

    fun parseMealNutritionJson(jsonText: String, queryMealName: String): Result<AiMealNutritionEstimate> {
        return try {
            val sanitized = sanitizeJson(jsonText)
            val json = JSONObject(sanitized)
            val mealName = json.optString("mealName", queryMealName).ifBlank { queryMealName }
            val category = json.optString("category", "Main").ifBlank { "Main" }
            val caloriesPer100g = json.optDouble("caloriesPer100g", 145.0).toFloat().coerceIn(5f, 900f)
            val proteinPer100g = json.optDouble("proteinPer100g", 5.5).toFloat().coerceIn(0f, 100f)
            val carbsPer100g = json.optDouble("carbsPer100g", 18.0).toFloat().coerceIn(0f, 100f)
            val fatPer100g = json.optDouble("fatPer100g", 5.0).toFloat().coerceIn(0f, 100f)
            val fiberPer100g = json.optDouble("fiberPer100g", 2.5).toFloat().coerceIn(0f, 50f)
            val gramsPerDefaultUnit = json.optDouble("gramsPerDefaultUnit", 150.0).toFloat().coerceIn(5f, 500f)

            Result.success(
                AiMealNutritionEstimate(
                    mealName = mealName,
                    category = category,
                    caloriesPer100g = caloriesPer100g,
                    proteinPer100g = proteinPer100g,
                    carbsPer100g = carbsPer100g,
                    fatPer100g = fatPer100g,
                    fiberPer100g = fiberPer100g,
                    gramsPerDefaultUnit = gramsPerDefaultUnit,
                    isAiGenerated = true
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing meal nutrition JSON: $jsonText", e)
            Result.failure(Exception("Malformed AI meal nutrition response: ${e.message}"))
        }
    }
}

