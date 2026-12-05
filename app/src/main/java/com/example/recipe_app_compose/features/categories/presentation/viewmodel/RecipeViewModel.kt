package com.example.recipe_app_compose.features.categories.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recipe_app_compose.features.categories.data.CuisineTrail
import com.example.recipe_app_compose.features.categories.presentation.RecipeStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Android lifecycle adapter around the shared recipe state holder.
 *
 * @author Stefan Bayne
 * @since 2024-09-20
 */
class RecipeViewModel(
    private val store: RecipeStore,
    private val cuisineTrail: CuisineTrail,
) : ViewModel() {
    val searchQuery = store.searchQuery
    val isSearching = store.isSearching
    val origins = store.origins
    val ingUiState = store.ingredientUiState
    val randUiState = store.randomMealUiState
    val exploredCountries = cuisineTrail.countries.catch { failure ->
        if (failure !is IOException) throw failure
        emit(emptyList())
    }
    internal val ingredientsList = store.ingredients

    internal fun onSearchTextChange(text: String) = store.onSearchTextChange(text)
    internal fun fetchOrigins() = store.fetchOrigins()
    internal fun fetchRandomMeal() = store.fetchRandomMeal()
    internal fun fetchIngredients(query: String = SEARCH_DEFAULT) = store.fetchIngredients(query)

    internal fun stampCountry(country: String) {
        viewModelScope.launch {
            try {
                cuisineTrail.stamp(country)
            } catch (failure: IOException) {
                android.util.Log.w("CuisineTrail", "Could not save cuisine progress", failure)
            }
        }
    }

    override fun onCleared() {
        store.close()
    }

    internal companion object {
        const val SEARCH_DEFAULT = RecipeStore.SEARCH_DEFAULT
    }
}
