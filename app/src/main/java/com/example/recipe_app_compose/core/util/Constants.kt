package com.example.recipe_app_compose.core.util

import com.example.recipe_app_compose.BuildConfig

/**
 * Collects BuildConfig values and endpoint paths used by the Android recipe app.
 *
 * @author Stefan Bayne
 * @since 2024-09-20
 */
object Constants {
    const val BASE_URL = BuildConfig.BASE_URL
    const val CATEGORY_ENDPOINT = "categories.php"
    const val RANDOM_MEAL_ENDPOINT = "random.php"
    const val INGREDIENT_ENDPOINT = "search.php"
    const val YELP_API_KEY = BuildConfig.YELP_API_KEY
    const val YELP_BASE_URL = BuildConfig.YELP_BASE_URL
    const val YELP_DEFAULT_SEARCH_TERM = "restaurants"
}
