package com.example.recipe_app_compose.features.categories.domain.model.details

/**
 * Identifies a recipe in cuisine results before its full details are loaded.
 *
 * @author Stefan Bayne
 * @since 2026-12-04
 */
data class MealSummary(val id: String, val name: String, val imageUrl: String)
