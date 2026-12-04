package com.example.recipe_app_compose.features.categories.domain.states

import com.example.recipe_app_compose.features.categories.domain.model.ingredient.Ingredient
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal

data class RandomMealUiState(
    val loading: Boolean = true,
    val item: List<RandomMeal> = emptyList(),
    val error: String? = null,
)

data class IngredientUiState(
    val loading: Boolean = true,
    val list: List<Ingredient> = emptyList(),
    val error: String? = null,
)
