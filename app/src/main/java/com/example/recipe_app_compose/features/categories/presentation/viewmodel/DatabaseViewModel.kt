package com.example.recipe_app_compose.features.categories.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.domain.repository.DatabaseRepository
import com.example.recipe_app_compose.features.categories.presentation.FavoritesStore

/**
 * Observes saved meals and reports errors from save and delete operations.
 *
 * @author Stefan Bayne
 * @since 2024-09-26
 */
class DatabaseViewModel(
    repository: DatabaseRepository,
) : ViewModel() {
    private val store = FavoritesStore(repository, viewModelScope)
    val uiState = store.uiState

    internal fun deleteAllMeals(onSuccess: () -> Unit = {}) = store.deleteAllMeals(onSuccess)

    internal fun saveMeal(
        meal: RandomMeal,
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
    ) = store.saveMeal(meal, onSuccess, onFailure)

    internal fun deleteMeal(meal: RandomMeal, onSuccess: () -> Unit = {}) =
        store.deleteMeal(meal, onSuccess)

    internal fun deleteMealWithFeedback(meal: RandomMeal, onSuccess: () -> Unit, onFailure: () -> Unit) =
        store.deleteMealWithFeedback(meal, onSuccess, onFailure)

    internal fun retryLoadingMeals() = store.retry()
}
