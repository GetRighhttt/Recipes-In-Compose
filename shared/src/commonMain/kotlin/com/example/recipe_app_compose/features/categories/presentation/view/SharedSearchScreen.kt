package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.components.CompactSearchField
import com.example.recipe_app_compose.features.categories.domain.model.ingredient.Ingredient
import com.example.recipe_app_compose.features.categories.presentation.RecipeStore
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.no_crumb_search_results
import com.example.recipe_app_compose.shared.generated.resources.search_dishes_by_name
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing
import org.jetbrains.compose.resources.stringResource

/** Shared compact, image-first dish search used by both platform hosts. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SharedSearchScreen(
    store: RecipeStore,
    query: String,
    results: List<Ingredient>,
    isLoading: Boolean,
    onDishSelected: (Ingredient) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = AppSizes.MaximumReadableWidth)
                .fillMaxSize()
                .padding(horizontal = AppSpacing.Large),
        ) {
            CompactSearchField(
                value = query,
                placeholder = stringResource(Res.string.search_dishes_by_name),
                onValueChange = store::onSearchTextChange,
                onSearch = focusManager::clearFocus,
                modifier = Modifier.padding(bottom = AppSpacing.Medium),
            )

            when {
                isLoading -> Box(Modifier.fillMaxSize()) {
                    AppLoadingIndicator(Modifier.align(Alignment.Center))
                }

                results.isEmpty() -> Box(Modifier.fillMaxSize()) {
                    Text(
                        text = stringResource(Res.string.no_crumb_search_results),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                else -> DishSearchGrid(
                    meals = results,
                    onDishSelected = onDishSelected,
                )
            }
        }
    }
}

@Composable
private fun DishSearchGrid(
    meals: List<Ingredient>,
    onDishSelected: (Ingredient) -> Unit,
) {
    val minimumTileWidth = if (LocalDensity.current.fontScale >= 1.3f) {
        AppSizes.MinimumGridCardWidth
    } else {
        AppSizes.MinimumCompactGridCardWidth
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minimumTileWidth),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = AppSpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Large),
    ) {
        items(meals, key = { it.idMeal ?: it.strMeal.orEmpty() }) { meal ->
            DishSearchItem(
                meal = meal,
                onClick = { onDishSelected(meal) },
            )
        }
    }
}

@Composable
private fun DishSearchItem(
    meal: Ingredient,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.background,
    ) {
        Column {
            Image(
                painter = rememberAsyncImagePainter(meal.strMealThumb.orEmpty()),
                contentDescription = meal.strMeal,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(AppCardShape),
            )
            Text(
                text = meal.strMeal.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(
                    start = AppSpacing.ExtraSmall,
                    top = AppSpacing.Small,
                    end = AppSpacing.ExtraSmall,
                ),
            )
        }
    }
}
