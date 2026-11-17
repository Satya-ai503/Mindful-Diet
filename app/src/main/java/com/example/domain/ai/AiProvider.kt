package com.example.domain.ai

interface AiProvider {
    suspend fun proposeFoodFit(request: AiFoodFitRequest): Result<AiFoodFitProposal>
    suspend fun proposeRecipes(
        promptContext: String,
        count: Int = 3
    ): Result<List<AiRecipeProposal>>
    suspend fun sendConversationalMessage(
        history: List<ChatMessage>,
        prompt: String,
        context: String
    ): Result<String>
    suspend fun estimateMealNutrition(mealName: String): Result<AiMealNutritionEstimate> {
        return Result.failure(UnsupportedOperationException("Not implemented"))
    }
}

