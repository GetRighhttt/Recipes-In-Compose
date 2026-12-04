package com.example.recipe_app_compose.features.categories.presentation

import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.domain.repository.DatabaseRepository
import com.example.recipe_app_compose.features.categories.domain.states.DatabaseUiState
import com.example.recipe_app_compose.features.categories.domain.states.SavedMealChange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** Shared state holder for saved recipes. */
class FavoritesStore(
    private val repository: DatabaseRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val mutableUiState = MutableStateFlow(DatabaseUiState())
    val uiState: StateFlow<DatabaseUiState> = mutableUiState
    private var mealsJob: Job? = null

    fun saveMeal(
        meal: RandomMeal,
        onSuccess: () -> Unit = {},
        onFailure: () -> Unit = {},
    ) = changeMeal(meal, SavedMealChange.Save, onSuccess, onFailure) { repository.saveMeal(meal) }

    fun deleteMealWithFeedback(
        meal: RandomMeal,
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
    ) = changeMeal(meal, SavedMealChange.Remove, onSuccess, onFailure) { repository.deleteMeal(meal) }

    private fun changeMeal(
        meal: RandomMeal,
        change: SavedMealChange,
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
        operation: suspend () -> Unit,
    ) {
        val mealId = meal.idMeal?.trim()?.takeIf(String::isNotEmpty) ?: return
        val previous = mutableUiState.getAndUpdate { state ->
            if (state.loading || mealId in state.pendingMealChanges) state
            else state.copy(pendingMealChanges = state.pendingMealChanges + (mealId to change), error = null)
        }
        if (previous.loading || mealId in previous.pendingMealChanges) return

        scope.launch {
            val started = TimeSource.Monotonic.markNow()
            try {
                operation()
                // Persist immediately, then leave enough time for the pending feedback to register.
                delay(MINIMUM_MEAL_FEEDBACK - started.elapsedNow())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                updateError(error)
                onFailure()
                return@launch
            } finally {
                mutableUiState.update { it.copy(pendingMealChanges = it.pendingMealChanges - mealId) }
            }
            onSuccess()
        }
    }

    fun deleteMeal(meal: RandomMeal, onSuccess: () -> Unit = {}) =
        launchOperation(onSuccess) { repository.deleteMeal(meal) }

    fun deleteAllMeals(onSuccess: () -> Unit = {}) =
        launchOperation(onSuccess, repository::deleteAllMeals)

    fun retry() = observeMeals()

    fun close() = scope.cancel()

    private fun observeMeals() {
        mealsJob?.cancel()
        mealsJob = scope.launch {
            repository.getMeals()
                .catch { error -> updateError(error) }
                .collectLatest { meals ->
                    mutableUiState.update { it.copy(loading = false, list = meals, error = null) }
                }
        }
    }

    private fun launchOperation(onSuccess: () -> Unit, operation: suspend () -> Unit): Job = scope.launch {
        try {
            operation()
            onSuccess()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            updateError(error)
        }
    }

    private fun updateError(error: Throwable) {
        mutableUiState.update {
            it.copy(loading = false, error = error.message ?: DEFAULT_DATABASE_ERROR)
        }
    }

    init {
        observeMeals()
    }

    private companion object {
        const val DEFAULT_DATABASE_ERROR = "Unable to update saved dishes."
        val MINIMUM_MEAL_FEEDBACK = 440.milliseconds
    }
}
