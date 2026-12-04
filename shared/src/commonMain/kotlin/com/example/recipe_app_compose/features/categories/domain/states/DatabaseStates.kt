package com.example.recipe_app_compose.features.categories.domain.states

import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal

data class DatabaseUiState(
    val loading: Boolean = true,
    val list: List<RandomMeal> = emptyList(),
    val error: String? = null,
    val pendingMealChanges: Map<String, SavedMealChange> = emptyMap(),
) {
    val savingMealIds: Set<String>
        get() = pendingMealChanges.filterValues { it == SavedMealChange.Save }.keys

    val removingMealIds: Set<String>
        get() = pendingMealChanges.filterValues { it == SavedMealChange.Remove }.keys
}

enum class SavedMealChange { Save, Remove }
