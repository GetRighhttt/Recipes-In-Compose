package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.R
import com.example.recipe_app_compose.core.components.ConfirmationDialog
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.domain.model.details.toMealDetails
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.RecipeViewModel
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing

/**
 * Shows the featured meal, lets the user request another one, and reflects whether it is saved.
 *
 * @author Stefan Bayne
 * @since 2024-09-21
 */
@Composable
fun RandomMealPage(
    viewModel: RecipeViewModel,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    trailAction: (@Composable () -> Unit)? = null,
) {
    val uiState by viewModel.randUiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    var showErrorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.error) {
        showErrorDialog = uiState.error != null
    }

    val currentMeal = uiState.item.firstOrNull()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            uiState.loading && currentMeal == null -> AppLoadingIndicator(
                modifier = Modifier.align(Alignment.Center).padding(top = topContentPadding),
            )

            uiState.error != null && showErrorDialog -> ConfirmationDialog(
                title = stringResource(R.string.error),
                message = stringResource(
                    R.string.error_occurred,
                    uiState.error ?: ""
                ),
                onDismiss = { showErrorDialog = false },
                onConfirm = {
                    showErrorDialog = false
                    viewModel.fetchRandomMeal()
                },
                confirmLabel = stringResource(R.string.try_again),
            )

            else -> RandomCategoryScreen(
                categories = uiState.item,
                topContentPadding = topContentPadding,
                headerAction = { meal -> RecipeSaveAction(meal, enabled = !uiState.loading) },
                trailAction = trailAction,
            )
        }
    }
}

@Composable
fun RandomCategoryScreen(
    categories: List<RandomMeal>,
    topContentPadding: Dp = 0.dp,
    headerAction: @Composable (RandomMeal) -> Unit,
    trailAction: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = AppSizes.MaximumReadableWidth)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = AppSpacing.Medium,
                top = topContentPadding + AppSpacing.Small,
                end = AppSpacing.Medium,
                bottom = 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Large),
        ) {
            if (trailAction != null) item { trailAction() }
            items(
                items = categories,
                key = { it.idMeal ?: "local:${it.id}" },
            ) { category ->
                MealDetailsContent(
                    meal = category.toMealDetails(),
                    headerAction = { headerAction(category) },
                )
            }
        }
    }
}
