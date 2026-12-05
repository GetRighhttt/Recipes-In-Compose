package com.example.recipe_app_compose.features.categories.domain.model.randommeal

import kotlinx.serialization.Serializable

/** A recipe domain model kept separate from the shared Room entity. */
@Serializable
data class RandomMeal(
    val id: Int = 0,
    val idMeal: String? = null,
    val strMeal: String? = null,
    val strCategory: String? = null,
    val strArea: String? = null,
    val strInstructions: String? = null,
    val strMealThumb: String? = null,
    val strYoutube: String? = null,
    val strIngredient1: String? = null,
    val strIngredient2: String? = null,
    val strIngredient3: String? = null,
    val strIngredient4: String? = null,
    val strIngredient5: String? = null,
    val strIngredient6: String? = null,
    val strIngredient7: String? = null,
    val strIngredient8: String? = null,
    val strIngredient9: String? = null,
    val strSource: String? = null,
    val strCountry: String? = null,
) {
    val origin: String
        get() = strCountry.orEmpty().trim().ifEmpty { strArea.orEmpty().trim() }
}
