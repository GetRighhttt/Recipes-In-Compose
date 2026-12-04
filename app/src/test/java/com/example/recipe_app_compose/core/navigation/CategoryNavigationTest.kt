package com.example.recipe_app_compose.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Checks that the map route carries the selected destination coordinates.
 *
 * @author Stefan Bayne
 * @since 2026-08-15
 */
class CategoryNavigationTest {
    @Test
    fun mapRouteContainsDestinationCoordinates() {
        val route = CategoryScreen.MapScreen.createRoute(
            latitude = 28.2397,
            longitude = -82.3279,
        )

        assertEquals(
            "map_screen?latitude=28.2397&longitude=-82.3279",
            route,
        )
    }
}
