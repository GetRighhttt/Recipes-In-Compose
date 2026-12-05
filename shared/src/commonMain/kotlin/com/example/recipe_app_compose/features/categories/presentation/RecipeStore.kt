package com.example.recipe_app_compose.features.categories.presentation

import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.data.CuisineTrail
import com.example.recipe_app_compose.features.categories.domain.repository.RecipeRepository
import com.example.recipe_app_compose.features.categories.domain.states.IngredientUiState
import com.example.recipe_app_compose.features.categories.domain.states.RandomMealUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

/** Shared recipe state and actions; each platform owns this store's lifecycle. */
class RecipeStore(
    private val repository: RecipeRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val mutableSearchQuery = MutableStateFlow("")
    private val mutableIsSearching = MutableStateFlow(false)
    private val mutableOrigins = MutableStateFlow<Resource<List<String>>>(Resource.Loading())
    private val mutableIngredientUiState = MutableStateFlow(IngredientUiState())
    private val mutableRandomMealUiState = MutableStateFlow(RandomMealUiState())

    val searchQuery: StateFlow<String> = mutableSearchQuery
    val isSearching: StateFlow<Boolean> = mutableIsSearching
    val origins: StateFlow<Resource<List<String>>> = mutableOrigins
    val ingredientUiState: StateFlow<IngredientUiState> = mutableIngredientUiState
    val randomMealUiState: StateFlow<RandomMealUiState> = mutableRandomMealUiState
    private var ingredientSearchJob: Job? = null
    private val randomMealRequest = Mutex()

    val ingredients = combine(searchQuery, ingredientUiState.map { it.list }) { text, meals ->
        if (text.isBlank()) meals else meals.filter { it.doesMatchSearchQuery(text) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onSearchTextChange(text: String) {
        mutableSearchQuery.value = text
        ingredientSearchJob?.cancel()
        if (text.isBlank()) {
            mutableIsSearching.value = false
            return
        }
        ingredientSearchJob = scope.launch {
            mutableIsSearching.value = true
            delay(SEARCH_DEBOUNCE_MILLIS)
            loadIngredients(text)
            mutableIsSearching.value = false
        }
    }

    fun fetchOrigins() = scope.launch {
        mutableOrigins.value = Resource.Loading()
        mutableOrigins.value = repository.getOrigins()
    }

    fun fetchRandomMeal() = scope.launch {
        if (!randomMealRequest.tryLock()) return@launch
        try {
            mutableRandomMealUiState.update { it.copy(loading = true, error = null) }
            val meals = repository.getRandomMeal().data?.meals.orEmpty()
            mutableRandomMealUiState.update { state ->
                if (meals.isEmpty()) state.copy(loading = false, error = "Couldn’t find a new recipe.")
                else state.copy(loading = false, item = meals, error = null)
            }
        } finally {
            randomMealRequest.unlock()
        }
    }

    fun fetchIngredients(query: String = SEARCH_DEFAULT) = scope.launch { loadIngredients(query) }

    fun close() = scope.cancel()

    private suspend fun loadIngredients(query: String) {
        mutableIngredientUiState.update { it.copy(loading = true, error = null) }
        when (val response = repository.getIngredient(query)) {
            is Resource.Success -> mutableIngredientUiState.update { it.copy(loading = false, list = response.data?.meals.orEmpty(), error = null) }
            is Resource.Error -> mutableIngredientUiState.update { it.copy(loading = false, error = "Error fetching ingredients.") }
            is Resource.Loading -> Unit
        }
    }

    init {
        fetchOrigins()
        fetchRandomMeal()
        fetchIngredients()
    }

    companion object {
        const val SEARCH_DEFAULT = "A"
        val featuredOrigins = listOf(
            OriginShortcut("Italy", "🇮🇹"),
            OriginShortcut("Mexico", "🇲🇽"),
            OriginShortcut("Japan", "🇯🇵"),
            OriginShortcut("India", "🇮🇳"),
            OriginShortcut("Thailand", "🇹🇭"),
            OriginShortcut("Morocco", "🇲🇦"),
            OriginShortcut("Greece", "🇬🇷"),
            OriginShortcut("France", "🇫🇷"),
            OriginShortcut("Jamaica", "🇯🇲"),
            OriginShortcut("Spain", "🇪🇸"),
            OriginShortcut("China", "🇨🇳"),
            OriginShortcut("Brazil", "🇧🇷"),
            OriginShortcut("Canada", "🇨🇦"),
            OriginShortcut("Portugal", "🇵🇹"),
            OriginShortcut("Vietnam", "🇻🇳"),
        )

        fun trailStops(countries: List<String>, explored: List<String>, round: List<String>): List<OriginShortcut> {
            val featured = featuredOrigins.associateBy { it.country }
            val available = round + featured.keys.filter { it in countries && it !in explored } +
                countries.filter { it !in featured && it !in explored }
            return available.take(CuisineTrail.STAMPS_PER_ROUND).map { featured[it] ?: OriginShortcut(it, "") }
        }

        private const val SEARCH_DEBOUNCE_MILLIS = 500L
    }
}

data class OriginShortcut(val country: String, val flag: String)
