package com.example.recipe_app_compose.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.recipe_app_compose.features.categories.presentation.view.DetailScreen
import com.example.recipe_app_compose.features.categories.presentation.view.FavoritesScreen
import com.example.recipe_app_compose.features.categories.presentation.view.IngredientDetailScreen
import com.example.recipe_app_compose.features.categories.presentation.view.IngredientScreen
import com.example.recipe_app_compose.features.categories.presentation.view.RandomMealPage
import com.example.recipe_app_compose.features.categories.presentation.view.RecipeScreen
import com.example.recipe_app_compose.features.categories.presentation.view.SavedMealDetailScreen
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
    val navState by recipeViewModel.uiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val featuredMealState by recipeViewModel.randUiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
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
                uiState = navState,
                featuredMealState = featuredMealState,
                navigateToDetail = {
                    selection.category = it
                    navController.navigate(
                        CategoryScreen.DetailScreen.route
                    ) {
                        launchSingleTop = true
                    }
                },
                onSearch = {
                    navController.navigateToPrimaryDestination(
                        CategoryScreen.IngredientScreen.route
                    )
                },
                onNearbyShops = {
                    navController.navigateToPrimaryDestination(CategoryScreen.NearbyScreen.route)
                },
                onFavorites = {
                    navController.navigateToPrimaryDestination(
                        CategoryScreen.FavoriteScreen.route
                    )
                },
                onFeaturedDish = {
                    navController.navigate(CategoryScreen.RandomMealScreen.route) {
                        launchSingleTop = true
                    }
                },
                onRetry = recipeViewModel::fetchCategories,
                topContentPadding = topContentPadding,
                bottomContentPadding = bottomContentPadding,
            )
        }
        composable(
            route = CategoryScreen.DetailScreen.route
        ) {
            selection.category?.let { category ->
                DetailScreen(category = category, topContentPadding = topContentPadding)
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
            RandomMealPage(
                viewModel = recipeViewModel,
                topContentPadding = topContentPadding,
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
