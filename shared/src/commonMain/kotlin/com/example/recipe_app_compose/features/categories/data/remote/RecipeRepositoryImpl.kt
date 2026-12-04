package com.example.recipe_app_compose.features.categories.data.remote

import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.domain.model.details.MealSummary
import com.example.recipe_app_compose.features.categories.domain.model.ingredient.Ingredient
import com.example.recipe_app_compose.features.categories.domain.model.ingredient.IngredientResponse
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMealResponse
import com.example.recipe_app_compose.features.categories.domain.repository.RecipeRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val BASE_URL = "https://www.themealdb.com/api/json/v1/1/"

/** Ktor implementation shared by Android and iOS. Each host supplies its engine. */
class RecipeRepositoryImpl(
    private val client: HttpClient = createRecipeHttpClient(),
) : RecipeRepository {
    override suspend fun getOrigins(): Resource<List<String>> {
        val response = request<OriginResponse>("list.php", "Couldn't load crumbs.") { parameter("a", "list") }
        return when (response) {
            is Resource.Success -> Resource.Success(
                response.data?.meals.orEmpty().mapNotNull { origin ->
                    val label = origin.strCountry?.trim().orEmpty().ifEmpty { origin.strArea?.trim().orEmpty() }
                    label.takeUnless { it.isEmpty() || it.equals("Unknown", ignoreCase = true) }
                }.distinct().sorted(),
            )
            is Resource.Error -> Resource.Error("Couldn't load crumbs.")
            is Resource.Loading -> Resource.Loading()
        }
    }

    override suspend fun getOriginMeals(origin: String): Resource<List<MealSummary>> {
        val response = request<MealSummaryResponse>("filter.php", "Couldn't load recipes from this country.") {
            parameter("a", origin)
        }
        return when (response) {
            is Resource.Success -> Resource.Success(
                response.data?.meals.orEmpty().mapNotNull { meal ->
                    val id = meal.idMeal.orEmpty().trim()
                    val name = meal.strMeal.orEmpty().trim()
                    if (id.isEmpty() || name.isEmpty()) null else MealSummary(id, name, meal.strMealThumb.orEmpty())
                }.distinctBy(MealSummary::id),
            )
            is Resource.Error -> Resource.Error("Couldn't load recipes from this country.")
            is Resource.Loading -> Resource.Loading()
        }
    }

    override suspend fun getMealById(id: String): Resource<Ingredient> {
        val response = request<IngredientResponse>("lookup.php", "Couldn't load this recipe.") {
            parameter("i", id)
        }
        return when (response) {
            is Resource.Success -> response.data?.meals.orEmpty()
                .firstOrNull { it.idMeal == id }
                ?.let { Resource.Success(it) }
                ?: Resource.Error("This recipe is unavailable.")
            is Resource.Error -> Resource.Error("Couldn't load this recipe.")
            is Resource.Loading -> Resource.Loading()
        }
    }

    override suspend fun getRandomMeal(): Resource<RandomMealResponse> =
        request("random.php", "Unable to retrieve random meal.")

    override suspend fun getIngredient(ingredient: String): Resource<IngredientResponse> =
        request("search.php", "Unable to retrieve ingredient.") { parameter("s", ingredient) }

    private suspend inline fun <reified T> request(
        path: String,
        defaultError: String,
        crossinline configure: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {},
    ): Resource<T> = try {
        Resource.Success(client.get("$BASE_URL$path") { configure() }.body())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        Resource.Error(throwable.message ?: defaultError)
    }
}

@Serializable
private data class OriginResponse(val meals: List<OriginRecord>? = null)

@Serializable
private data class OriginRecord(val strCountry: String? = null, val strArea: String? = null)

@Serializable
private data class MealSummaryResponse(val meals: List<MealSummaryRecord>? = null)

@Serializable
private data class MealSummaryRecord(
    val idMeal: String? = null,
    val strMeal: String? = null,
    val strMealThumb: String? = null,
)

private fun createRecipeHttpClient(): HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 10_000
        socketTimeoutMillis = 10_000
    }
}
