package com.example.recipe_app_compose.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.recipe_app_compose.R
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.domain.repository.RecipeRepository
import com.example.recipe_app_compose.features.categories.presentation.view.OriginRecipesScreen
import com.example.recipe_app_compose.features.categories.presentation.view.CountriesScreen
import com.example.recipe_app_compose.features.categories.presentation.view.FavoritesScreen
import com.example.recipe_app_compose.features.categories.presentation.view.IngredientDetailScreen
import com.example.recipe_app_compose.features.categories.presentation.view.IngredientScreen
import com.example.recipe_app_compose.features.categories.presentation.view.RandomMealPage
import com.example.recipe_app_compose.features.categories.presentation.view.RecipeScreen
import com.example.recipe_app_compose.features.categories.presentation.view.SavedMealDetailScreen
import com.example.recipe_app_compose.features.categories.presentation.view.TrailStampBanner
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.RecipeViewModel
import com.example.recipe_app_compose.features.location.domain.model.location.LocationData
import com.example.recipe_app_compose.features.location.presentation.SharedNearbyScreen
import com.example.recipe_app_compose.features.location.presentation.map.MapDestination
import com.example.recipe_app_compose.features.location.presentation.map.SharedLocationSelectionScreen
import org.koin.compose.koinInject

/*
File for Navigation.
 */
/**
 * Connects Android recipe destinations to shared state and passes selected recipes between screens.
 *
 * @author Stefan Bayne
 * @since 2024-09-23
 */
@Composable
fun RecipeApp(
    navController: NavHostController,
    recipeViewModel: RecipeViewModel,
    modifier: Modifier,
    toolbarPadding: PaddingValues,
) {
    val selection: RecipeNavigationSelection = koinInject()
    val origins by recipeViewModel.origins.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val featuredMealState by recipeViewModel.randUiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val exploredCountries by recipeViewModel.exploredCountries.collectAsStateWithLifecycle(initialValue = null)
    val topContentPadding by rememberUpdatedState(toolbarPadding.calculateTopPadding())
    val bottomContentPadding by rememberUpdatedState(toolbarPadding.calculateBottomPadding())

    NavHost(
        navController = navController,
        startDestination = CategoryScreen.RecipeScreen.route,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(durationMillis = 220)) },
        exitTransition = { fadeOut(animationSpec = tween(durationMillis = 120)) },
        popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 220)) },
        popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 120)) },
    ) {
        composable(
            route = CategoryScreen.RecipeScreen.route
        ) {
            RecipeScreen(
                origins = origins,
                exploredCountries = exploredCountries,
                featuredMealState = featuredMealState,
                onOriginSelected = { origin ->
                    navController.navigate(
                        CategoryScreen.OriginRecipes.createRoute(origin)
                    ) {
                        launchSingleTop = true
                    }
                },
                onShowAllCountries = {
                    navController.navigate(CategoryScreen.AllCountries.route) { launchSingleTop = true }
                },
                onFeaturedDish = {
                    navController.navigate(CategoryScreen.RandomMealScreen.route) {
                        launchSingleTop = true
                    }
                },
                onRetry = recipeViewModel::fetchOrigins,
                onRefreshFeatured = { recipeViewModel.fetchRandomMeal() },
                topContentPadding = topContentPadding,
                bottomContentPadding = bottomContentPadding,
            )
        }
        listOf(CategoryScreen.AllCountries, CategoryScreen.VisitedCountries).forEach { screen ->
            composable(route = screen.route) {
                CountriesScreen(
                    origins = origins,
                    exploredCountries = exploredCountries,
                    visitedOnly = screen == CategoryScreen.VisitedCountries,
                    onSelect = { origin ->
                        navController.navigate(CategoryScreen.OriginRecipes.createRoute(origin)) { launchSingleTop = true }
                    },
                    onRetry = recipeViewModel::fetchOrigins,
                    topContentPadding = topContentPadding,
                )
            }
        }
        composable(
            route = CategoryScreen.OriginRecipes.route,
            arguments = listOf(navArgument(CategoryScreen.OriginRecipes.ARGUMENT) { type = NavType.StringType }),
        ) { entry ->
            val name = entry.arguments?.getString(CategoryScreen.OriginRecipes.ARGUMENT).orEmpty()
            val repository: RecipeRepository = koinInject()
            RecipeRequest(name, { repository.getOriginMeals(name) }) { meals, retry ->
                OriginRecipesScreen(
                    meals = meals,
                    onMealSelected = { meal ->
                        navController.navigate(CategoryScreen.OriginRecipe.createRoute(meal.id, name)) {
                            launchSingleTop = true
                        }
                    },
                    onRetry = retry,
                    topContentPadding = topContentPadding,
                )
            }
        }
        composable(
            route = CategoryScreen.OriginRecipe.route,
            arguments = listOf(
                navArgument(CategoryScreen.OriginRecipe.ARGUMENT) { type = NavType.StringType },
                navArgument(CategoryScreen.OriginRecipe.ORIGIN_ARGUMENT) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val mealId = entry.arguments?.getString(CategoryScreen.OriginRecipe.ARGUMENT).orEmpty()
            val origin = entry.arguments?.getString(CategoryScreen.OriginRecipe.ORIGIN_ARGUMENT).orEmpty()
            val repository: RecipeRepository = koinInject()
            RecipeRequest(mealId, { repository.getMealById(mealId) }) { result, retry ->
                val meal = result.data
                if (meal != null) {
                    LaunchedEffect(origin, mealId) { recipeViewModel.stampCountry(origin) }
                    IngredientDetailScreen(
                        ingredient = meal,
                        topContentPadding = topContentPadding,
                        trailAction = if (origin in exploredCountries.orEmpty()) {
                            { TrailStampBanner(origin) { navController.popBackStack(CategoryScreen.RecipeScreen.route, false) } }
                        } else null,
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(top = topContentPadding),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (result is Resource.Loading) {
                            AppLoadingIndicator()
                        } else {
                            Text(stringResource(R.string.origin_recipe_unavailable))
                            TextButton(onClick = retry) { Text(stringResource(R.string.try_again)) }
                        }
                    }
                }
            }
        }
        composable(
            route = CategoryScreen.IngredientScreen.route
        ) {
            // Keep the search field above its independently scrolling results.
            IngredientScreen(
                modifier = Modifier.padding(top = topContentPadding),
                bottomContentPadding = bottomContentPadding,
                onIngredientSelected = { ingredient ->
                    selection.ingredient = ingredient
                    navController.navigate(CategoryScreen.IngredientDetailScreen.route) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            route = CategoryScreen.IngredientDetailScreen.route
        ) {
            val ingredient = selection.ingredient

            if (ingredient != null) {
                IngredientDetailScreen(
                    ingredient = ingredient,
                    topContentPadding = topContentPadding,
                )
            }
        }
        composable(
            route = CategoryScreen.RandomMealScreen.route
        ) {
            val origin = featuredMealState.item.firstOrNull()?.origin
            val country = origins.data.orEmpty().firstOrNull { it.equals(origin, ignoreCase = true) }
            if (country != null) LaunchedEffect(country) { recipeViewModel.stampCountry(country) }
            RandomMealPage(
                viewModel = recipeViewModel,
                topContentPadding = topContentPadding,
                trailAction = if (country != null && country in exploredCountries.orEmpty()) {
                    { TrailStampBanner(country) { navController.popBackStack(CategoryScreen.RecipeScreen.route, false) } }
                } else null,
            )
        }
        composable(
            route = CategoryScreen.FavoriteScreen.route
        ) {
            FavoritesScreen(
                onMealSelected = { meal ->
                    selection.savedMeal = meal
                    navController.navigate(CategoryScreen.FavoriteDetailScreen.route) {
                        launchSingleTop = true
                    }
                },
                topContentPadding = topContentPadding,
                bottomContentPadding = bottomContentPadding,
            )
        }
        composable(
            route = CategoryScreen.FavoriteDetailScreen.route
        ) {
            val meal = selection.savedMeal

            if (meal != null) {
                SavedMealDetailScreen(
                    meal = meal,
                    onDeleted = navController::popBackStack,
                    topContentPadding = topContentPadding,
                )
            }
        }
        composable(
            route = CategoryScreen.NearbyScreen.route
        ) {
            // Keep location controls clear of the toolbar while results scroll below them.
            SharedNearbyScreen(
                modifier = Modifier.padding(top = topContentPadding),
                bottomContentPadding = bottomContentPadding,
                onShopSelected = { shop ->
                    navController.navigate(
                        CategoryScreen.MapScreen.createRoute(
                            latitude = shop.coordinates.latitude,
                            longitude = shop.coordinates.longitude,
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            route = CategoryScreen.MapScreen.route,
            arguments = listOf(
                navArgument(CategoryScreen.MapScreen.LATITUDE_ARGUMENT) {
                    type = NavType.StringType
                },
                navArgument(CategoryScreen.MapScreen.LONGITUDE_ARGUMENT) {
                    type = NavType.StringType
                },
            ),
        ) { backStackEntry ->
            val latitude = backStackEntry.arguments
                ?.getString(CategoryScreen.MapScreen.LATITUDE_ARGUMENT)
                ?.toDoubleOrNull()
            val longitude = backStackEntry.arguments
                ?.getString(CategoryScreen.MapScreen.LONGITUDE_ARGUMENT)
                ?.toDoubleOrNull()

            if (latitude != null && longitude != null) {
                SharedLocationSelectionScreen(
                    destination = MapDestination(
                        location = LocationData(latitude, longitude),
                        title = "",
                        subtitle = "",
                    ),
                    onBack = navController::popBackStack,
                    modifier = Modifier.padding(top = topContentPadding),
                    showTopAppBar = false,
                )
            }
        }
    }
}

@Composable
private fun <T> RecipeRequest(
    key: String,
    load: suspend () -> Resource<T>,
    content: @Composable (Resource<T>, () -> Unit) -> Unit,
) {
    val attempt = remember(key) { mutableIntStateOf(0) }
    val result by produceState<Resource<T>>(Resource.Loading(), key, attempt.intValue) {
        value = Resource.Loading()
        value = load()
    }
    content(result) { attempt.intValue++ }
}
