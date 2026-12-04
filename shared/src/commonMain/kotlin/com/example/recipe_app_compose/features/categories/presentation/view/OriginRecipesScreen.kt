package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.domain.model.details.MealSummary
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.origin_recipes_unavailable
import com.example.recipe_app_compose.shared.generated.resources.no_origin_recipes
import com.example.recipe_app_compose.shared.generated.resources.try_again
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * Displays recipes from the selected cuisine before opening the full recipe.
 * @author Stefan Bayne
 * @since 2026-12-04
 */
@Composable
fun OriginRecipesScreen(
    meals: Resource<List<MealSummary>>,
    onMealSelected: (MealSummary) -> Unit,
    onRetry: () -> Unit,
    topContentPadding: Dp,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = AppSizes.MaximumReadableWidth).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = AppSpacing.Large,
                top = topContentPadding + AppSpacing.Medium,
                end = AppSpacing.Large,
                bottom = AppSpacing.Large,
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Small),
        ) {
            when (meals) {
                is Resource.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(AppSpacing.Large), contentAlignment = Alignment.Center) {
                        AppLoadingIndicator()
                    }
                }
                is Resource.Error -> item {
                    Column {
                        Text(stringResource(Res.string.origin_recipes_unavailable))
                        TextButton(onClick = onRetry) { Text(stringResource(Res.string.try_again)) }
                    }
                }
                is Resource.Success -> {
                    val matches = meals.data.orEmpty()
                    if (matches.isEmpty()) {
                        item { Text(stringResource(Res.string.no_origin_recipes)) }
                    }
                    items(matches, key = MealSummary::id) { meal ->
                        BrowseRecipeRow(meal.name, meal.imageUrl, onClick = { onMealSelected(meal) })
                    }
                }
            }
        }
    }
}
