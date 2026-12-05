package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import coil3.compose.rememberAsyncImagePainter
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.R
import com.example.recipe_app_compose.core.components.CompactSearchField
import com.example.recipe_app_compose.core.components.ConfirmationDialog
import com.example.recipe_app_compose.features.categories.domain.model.ingredient.Ingredient
import com.example.recipe_app_compose.features.categories.domain.model.details.toMealDetails
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.RecipeViewModel
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppSpacing
import org.koin.compose.viewmodel.koinViewModel

/**
 * Displays dish search results from shared recipe state and passes the selected dish to its detail route.
 *
 * @author Stefan Bayne
 * @since 2024-09-22
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun IngredientScreen(
    modifier: Modifier = Modifier,
    onIngredientSelected: (Ingredient) -> Unit,
    bottomContentPadding: Dp = 0.dp,
) {
    val viewModel: RecipeViewModel = koinViewModel()
    val uiState by viewModel.ingUiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val searchText by viewModel.searchQuery.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val searchResults by viewModel.ingredientsList.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    var showErrorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.error) {
        showErrorDialog = uiState.error != null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        when {
            uiState.loading -> AppLoadingIndicator(
                modifier = Modifier.align(Alignment.Center).padding(bottom = bottomContentPadding),
            )

            uiState.error != null && showErrorDialog -> ConfirmationDialog(
                title = stringResource(R.string.error),
                message = stringResource(R.string.error_occurred, uiState.error ?: ""),
                onDismiss = { showErrorDialog = false },
                onConfirm = {
                    showErrorDialog = false
                    viewModel.fetchIngredients(
                        searchText.ifBlank { RecipeViewModel.SEARCH_DEFAULT }
                    )
                },
                confirmLabel = stringResource(R.string.try_again),
            )

            else -> IngredientSearchContent(
                searchText = searchText,
                isSearching = isSearching,
                searchResults = searchResults,
                onSearchTextChange = viewModel::onSearchTextChange,
                onIngredientSelected = onIngredientSelected,
                bottomContentPadding = bottomContentPadding,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun IngredientSearchContent(
    searchText: String,
    isSearching: Boolean,
    searchResults: List<Ingredient>,
    onSearchTextChange: (String) -> Unit,
    onIngredientSelected: (Ingredient) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier.fillMaxSize()) {
        CompactSearchField(
            value = searchText,
            placeholder = stringResource(R.string.search_dishes_by_name),
            onValueChange = onSearchTextChange,
            onSearch = { focusManager.clearFocus() },
            modifier = Modifier.padding(bottom = AppSpacing.Small),
        )

        when {
            isSearching -> Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomContentPadding)) {
                AppLoadingIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            searchResults.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomContentPadding)) {
                Text(
                    text = stringResource(R.string.no_results_found),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            else -> DishSearchGrid(
                meals = searchResults,
                onIngredientSelected = onIngredientSelected,
                bottomContentPadding = bottomContentPadding,
            )
        }
    }
}

@Composable
private fun DishSearchGrid(
    meals: List<Ingredient>,
    onIngredientSelected: (Ingredient) -> Unit,
    bottomContentPadding: Dp,
) {
    val fontScale = LocalDensity.current.fontScale
    val minimumTileWidth = if (fontScale >= 1.3f) {
        AppSizes.MinimumGridCardWidth
    } else {
        AppSizes.MinimumCompactGridCardWidth
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minimumTileWidth),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = AppSpacing.Small,
            bottom = AppSpacing.Small + bottomContentPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Large),
    ) {
        items(meals, key = { it.idMeal ?: it.strMeal.orEmpty() }) { meal ->
            DishSearchItem(
                meal = meal,
                onClick = { onIngredientSelected(meal) },
            )
        }
    }
}

@Composable
private fun DishSearchItem(
    meal: Ingredient,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Image(
            painter = rememberAsyncImagePainter(meal.strMealThumb.orEmpty()),
            contentDescription = null,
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

@Composable
fun IngredientDetailScreen(
    ingredient: Ingredient,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    trailAction: (@Composable () -> Unit)? = null,
) {
    IngredientDetailContent(
        ingredient = ingredient,
        modifier = modifier,
        topContentPadding = topContentPadding,
        headerAction = { RecipeSaveAction(ingredient.toRandomMeal()) },
        trailAction = trailAction,
    )
}

@Composable
internal fun IngredientDetailContent(
    ingredient: Ingredient,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    headerAction: @Composable () -> Unit,
    trailAction: (@Composable () -> Unit)? = null,
) {
    MealDetailsPage(
        meal = ingredient.toMealDetails(),
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        topContentPadding = topContentPadding,
        headerAction = headerAction,
        trailAction = trailAction,
    )
}

private fun Ingredient.toRandomMeal() = RandomMeal(
    id = 0,
    idMeal = idMeal,
    strMeal = strMeal,
    strCategory = strCategory,
    strArea = strArea,
    strInstructions = strInstructions,
    strMealThumb = strMealThumb,
    strYoutube = strYoutube,
    strIngredient1 = strIngredient1,
    strIngredient2 = strIngredient2,
    strIngredient3 = strIngredient3,
    strIngredient4 = strIngredient4,
    strIngredient5 = strIngredient5,
    strIngredient6 = strIngredient6,
    strIngredient7 = strIngredient7,
    strIngredient8 = strIngredient8,
    strIngredient9 = strIngredient9,
    strSource = strSource,
)
