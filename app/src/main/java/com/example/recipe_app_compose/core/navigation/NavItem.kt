package com.example.recipe_app_compose.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Associates a primary destination with its label and icon in the Android navigation UI.
 *
 * @author Stefan Bayne
 * @since 2024-09-24
 */
data class NavigationItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)