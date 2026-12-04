package com.example.recipe_app_compose.features.categories.domain.repository

import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.domain.model.details.MealSummary
import com.example.recipe_app_compose.features.categories.domain.model.ingredient.Ingredient
import com.example.recipe_app_compose.features.categories.domain.model.ingredient.IngredientResponse
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMealResponse

/** Platform-neutral gateway for MealDB recipe data. */
interface RecipeRepository {
    suspend fun getOrigins(): Resource<List<String>>
    suspend fun getOriginMeals(origin: String): Resource<List<MealSummary>>
    suspend fun getMealById(id: String): Resource<Ingredient>
    suspend fun getRandomMeal(): Resource<RandomMealResponse>
    suspend fun getIngredient(ingredient: String): Resource<IngredientResponse>
}
