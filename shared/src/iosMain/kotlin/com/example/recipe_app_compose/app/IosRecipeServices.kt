package com.example.recipe_app_compose.app

import com.example.recipe_app_compose.core.onboarding.CURRENT_ONBOARDING_VERSION
import com.example.recipe_app_compose.core.onboarding.OnboardingCompletionStore
import com.example.recipe_app_compose.core.persistence.iosPersistenceModule
import com.example.recipe_app_compose.di.sharedAppModule
import com.example.recipe_app_compose.features.categories.domain.model.category.Category
import com.example.recipe_app_compose.features.categories.domain.model.details.MealDetails
import com.example.recipe_app_compose.features.categories.domain.model.details.toMealDetails
import com.example.recipe_app_compose.features.categories.domain.model.details.toRandomMeal
import com.example.recipe_app_compose.features.categories.presentation.FavoritesStore
import com.example.recipe_app_compose.features.categories.presentation.RecipeStore
import com.example.recipe_app_compose.features.location.domain.location.IosLocationAccess
import com.example.recipe_app_compose.features.location.domain.states.YelpUiState
import com.example.recipe_app_compose.features.location.presentation.NearbyStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.dsl.koinApplication

/**
 * Connects the SwiftUI host to the shared stores. Store updates arrive on the
 * main thread, and the host closes this instance when its model is released.
 *
 * @author Stefan Bayne
 * @since 2026-12-04
 */
class IosRecipeServices {
    private val container = koinApplication { modules(sharedAppModule, iosPersistenceModule) }
    private val observers = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val recipes = lazy { container.koin.get<RecipeStore>() }
    private val favorites = lazy { container.koin.get<FavoritesStore>() }
    private val location = lazy { IosLocationAccess() }
    private val nearby = lazy {
        NearbyStore(container.koin.get(), container.koin.get(), location.value)
    }
    private val onboarding = container.koin.get<OnboardingCompletionStore>()

    fun checkOnboarding(onResult: (Boolean) -> Unit) {
        observers.launch {
            val version = try {
                onboarding.completedVersion()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                0
            }
            onResult(version >= CURRENT_ONBOARDING_VERSION)
        }
    }

    fun completeOnboarding() {
        observers.launch {
            try {
                onboarding.markCompleted()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // The host can continue. DataStore will prompt again on the next launch.
            }
        }
    }

    fun observeExplore(
        onCategories: (List<IosRecipeCategory>, Boolean, String?) -> Unit,
        onFeatured: (MealDetails?, Boolean, String?) -> Unit,
    ) {
        observers.launch {
            recipes.value.uiState.collect { state ->
                onCategories(state.list.map(::IosRecipeCategory), state.loading, state.error)
            }
        }
        observers.launch {
            recipes.value.randomMealUiState.collect { state ->
                onFeatured(state.item.firstOrNull()?.toMealDetails(), state.loading, state.error)
            }
        }
    }

    fun observeSearch(onChange: (List<MealDetails>, Boolean, String?) -> Unit) {
        observers.launch {
            combine(recipes.value.ingredients, recipes.value.ingredientUiState) { results, state ->
                Triple(results.map { it.toMealDetails() }, state.loading, state.error)
            }.collect { (meals, loading, error) -> onChange(meals, loading, error) }
        }
    }

    fun observeSaved(onChange: (List<MealDetails>, Boolean, String?, List<String>, List<String>) -> Unit) {
        observers.launch {
            favorites.value.uiState.collect { state ->
                onChange(
                    state.list.map { it.toMealDetails() },
                    state.loading,
                    state.error,
                    state.savingMealIds.toList(),
                    state.removingMealIds.toList(),
                )
            }
        }
    }

    fun observeNearby(onChange: (YelpUiState) -> Unit) {
        val store = nearby.value
        observers.launch { store.uiState.collect { onChange(it) } }
        observers.launch { location.value.authorization.collect(store::onAuthorizationChanged) }
        store.restoreLocationPreference()
    }

    fun retryCategories() { recipes.value.fetchCategories() }
    fun refreshFeatured() { recipes.value.fetchRandomMeal() }
    fun searchDishes(query: String) { recipes.value.onSearchTextChange(query) }
    fun retrySearch() {
        val query = recipes.value.searchQuery.value.trim()
        recipes.value.fetchIngredients(query.ifBlank { RecipeStore.SEARCH_DEFAULT })
    }
    fun saveDish(meal: MealDetails) { favorites.value.saveMeal(meal.toRandomMeal()) }
    fun removeDish(meal: MealDetails) { favorites.value.deleteMeal(meal.toRandomMeal()) }
    fun removeDishWithFeedback(meal: MealDetails, onComplete: (Boolean) -> Unit) {
        favorites.value.deleteMealWithFeedback(
            meal = meal.toRandomMeal(),
            onSuccess = { observers.launch { onComplete(true) } },
            onFailure = { observers.launch { onComplete(false) } },
        )
    }
    fun removeAllDishes() { favorites.value.deleteAllMeals() }
    fun retrySaved() { favorites.value.retry() }
    fun useCurrentLocation() { nearby.value.useCurrentLocation() }
    fun searchLocation(query: String) {
        nearby.value.onManualLocationChange(query)
        nearby.value.searchManualLocation()
    }
    fun searchRestaurants(query: String) { nearby.value.onSearchTextChange(query) }
    fun chooseAnotherLocation() { nearby.value.chooseAnotherLocation() }
    fun retryNearby() { nearby.value.retry() }
    fun openLocationSettings() { location.value.openAppSettings() }

    fun close() {
        observers.cancel()
        if (recipes.isInitialized()) recipes.value.close()
        if (favorites.isInitialized()) favorites.value.close()
        if (nearby.isInitialized()) nearby.value.close()
        if (location.isInitialized()) location.value.close()
        container.close()
    }
}

/**
 * Exposes category value classes as strings for Swift.
 *
 * @author Stefan Bayne
 * @since 2026-12-04
 */
class IosRecipeCategory internal constructor(category: Category) {
    val id = category.idCategory.value
    val name = category.strCategory.value
    val imageUrl = category.strCategoryThumb.value
    val description = category.strCategoryDescription.value
}
