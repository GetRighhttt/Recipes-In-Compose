package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.example.recipe_app_compose.core.components.AppMediaCard
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.components.ConfirmationDialog
import com.example.recipe_app_compose.features.categories.domain.model.category.Category
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.domain.states.RandomMealUiState
import com.example.recipe_app_compose.features.categories.domain.states.UiState
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.browse_by_cuisine
import com.example.recipe_app_compose.shared.generated.resources.discover_your_next_meal
import com.example.recipe_app_compose.shared.generated.resources.error
import com.example.recipe_app_compose.shared.generated.resources.featured_for_you
import com.example.recipe_app_compose.shared.generated.resources.image
import com.example.recipe_app_compose.shared.generated.resources.nav_favorite_outline
import com.example.recipe_app_compose.shared.generated.resources.nav_restaurant
import com.example.recipe_app_compose.shared.generated.resources.nav_search
import com.example.recipe_app_compose.shared.generated.resources.nav_storefront
import com.example.recipe_app_compose.shared.generated.resources.nearby
import com.example.recipe_app_compose.shared.generated.resources.recipe_error_occurred
import com.example.recipe_app_compose.shared.generated.resources.saved
import com.example.recipe_app_compose.shared.generated.resources.search
import com.example.recipe_app_compose.shared.generated.resources.try_again
import com.example.recipe_app_compose.shared.generated.resources.unknown
import com.example.recipe_app_compose.shared.generated.resources.what_would_you_like_to_do
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Shared Explore home screen. Hosts supply navigation and platform-only actions. */
@Composable
fun RecipeScreen(
    uiState: UiState,
    featuredMealState: RandomMealUiState,
    navigateToDetail: (Category) -> Unit,
    onSearch: () -> Unit,
    onNearbyShops: () -> Unit,
    onFavorites: () -> Unit,
    onFeaturedDish: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
) {
    Box(modifier.fillMaxSize()) {
        when {
            uiState.loading -> AppLoadingIndicator(
                Modifier.align(Alignment.Center)
                    .padding(top = topContentPadding, bottom = bottomContentPadding),
            )
            uiState.error != null -> ConfirmationDialog(
                title = stringResource(Res.string.error),
                message = stringResource(Res.string.recipe_error_occurred, uiState.error.orEmpty()),
                onDismiss = onRetry,
                onConfirm = onRetry,
                confirmLabel = stringResource(Res.string.try_again),
            )
            else -> ExploreContent(
                categories = uiState.list,
                featuredMeal = featuredMealState.item.firstOrNull(),
                navigateToDetail = navigateToDetail,
                onSearch = onSearch,
                onNearbyShops = onNearbyShops,
                onFavorites = onFavorites,
                onFeaturedDish = onFeaturedDish,
                topContentPadding = topContentPadding,
                bottomContentPadding = bottomContentPadding,
            )
        }
    }
}

@Composable
private fun ExploreContent(
    categories: List<Category>,
    featuredMeal: RandomMeal?,
    navigateToDetail: (Category) -> Unit,
    onSearch: () -> Unit,
    onNearbyShops: () -> Unit,
    onFavorites: () -> Unit,
    onFeaturedDish: () -> Unit,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.widthIn(max = AppSizes.MaximumReadableWidth).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = AppSpacing.Large,
                top = topContentPadding + AppSpacing.Small,
                end = AppSpacing.Large,
                bottom = bottomContentPadding + AppSpacing.Small,
            ),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Medium),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(Res.string.discover_your_next_meal),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Medium)) {
                    SectionTitle(stringResource(Res.string.what_would_you_like_to_do))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small)) {
                        ExploreAction(
                            label = stringResource(Res.string.search),
                            icon = Res.drawable.nav_search,
                            onClick = onSearch,
                            modifier = Modifier.weight(1f),
                        )
                        ExploreAction(
                            label = stringResource(Res.string.nearby),
                            icon = Res.drawable.nav_storefront,
                            onClick = onNearbyShops,
                            modifier = Modifier.weight(1f),
                        )
                        ExploreAction(
                            label = stringResource(Res.string.saved),
                            icon = Res.drawable.nav_favorite_outline,
                            onClick = onFavorites,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            featuredMeal?.let { meal ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Medium)) {
                        SectionTitle(stringResource(Res.string.featured_for_you))
                        FeaturedMealCard(meal, onFeaturedDish)
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(Res.string.browse_by_cuisine))
            }
            items(categories, key = { it.idCategory.value }) { category ->
                CategoryItem(category, navigateToDetail, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ExploreAction(
    label: String,
    icon: DrawableResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp),
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.Small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.ExtraSmall, Alignment.CenterVertically),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FeaturedMealCard(meal: RandomMeal, onClick: () -> Unit) {
    AppMediaCard(
        painter = rememberAsyncImagePainter(meal.strMealThumb.orEmpty()),
        imageDescription = meal.strMeal,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        imageAspectRatio = 16f / 9f,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meal.strMeal ?: stringResource(Res.string.unknown),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 19.sp,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val metadata = listOfNotNull(meal.strArea, meal.strCategory)
                    .filter(String::isNotBlank)
                    .joinToString(" · ")
                if (metadata.isNotBlank()) {
                    Spacer(Modifier.height(AppSpacing.ExtraSmall))
                    Text(
                        text = metadata,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(AppSpacing.Medium))
            Icon(
                painter = painterResource(Res.drawable.nav_restaurant),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

@Composable
fun CategoryItem(category: Category, navigateToDetail: (Category) -> Unit, modifier: Modifier = Modifier) {
    AppMediaCard(
        painter = rememberAsyncImagePainter(category.strCategoryThumb.value),
        imageDescription = stringResource(Res.string.image),
        onClick = { navigateToDetail(category) },
        modifier = modifier,
        imageAspectRatio = 16f / 9f,
    ) {
        Text(category.strCategory.value, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
