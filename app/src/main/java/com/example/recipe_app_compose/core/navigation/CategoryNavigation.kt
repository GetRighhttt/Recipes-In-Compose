package com.example.recipe_app_compose.core.navigation

import android.net.Uri
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination

/**
 * Defines the destinations in the Android recipe navigation graph.
 *
 * @author Stefan Bayne
 * @since 2024-09-21
 */
sealed class CategoryScreen(val route: String) {
    data object RecipeScreen : CategoryScreen("recipe_screen")
    data object AllCountries : CategoryScreen("all_countries")
    data object VisitedCountries : CategoryScreen("visited_countries")
    data object OriginRecipes : CategoryScreen("origin_recipes/{origin}") {
        const val ARGUMENT = "origin"
        fun createRoute(origin: String) = "origin_recipes/${Uri.encode(origin)}"
    }
    data object OriginRecipe : CategoryScreen("origin_recipe/{mealId}?origin={origin}") {
        const val ARGUMENT = "mealId"
        const val ORIGIN_ARGUMENT = "origin"
        fun createRoute(mealId: String, origin: String) = "origin_recipe/${Uri.encode(mealId)}?origin=${Uri.encode(origin)}"
    }
    data object RandomMealScreen : CategoryScreen("random_meal_screen")
    data object IngredientScreen : CategoryScreen("ingredient_screen")
    data object IngredientDetailScreen : CategoryScreen("ingredient_detail_screen")
    data object FavoriteScreen : CategoryScreen("favorite_screen")
    data object FavoriteDetailScreen : CategoryScreen("favorite_detail_screen")
    data object NearbyScreen : CategoryScreen("nearby_screen")
    data object MapScreen : CategoryScreen(
        "map_screen?latitude={latitude}&longitude={longitude}"
    ) {
        const val LATITUDE_ARGUMENT = "latitude"
        const val LONGITUDE_ARGUMENT = "longitude"

        fun createRoute(latitude: Double, longitude: Double): String =
            "map_screen?latitude=$latitude&longitude=$longitude"
    }
}

fun NavHostController.navigateToPrimaryDestination(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
