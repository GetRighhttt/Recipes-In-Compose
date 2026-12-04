package com.example.recipe_app_compose.features.categories.presentation.view

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.sharp.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import coil3.compose.rememberAsyncImagePainter
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.R
import com.example.recipe_app_compose.core.components.ConfirmationDialog
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.domain.model.details.toMealDetails
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.DatabaseViewModel
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing
import org.koin.compose.viewmodel.koinViewModel

/**
 * Shows locally saved meals and connects selection and deletion to the database ViewModel.
 *
 * @author Stefan Bayne
 * @since 2024-09-23
 */
@Composable
fun FavoritesScreen(
    onMealSelected: (RandomMeal) -> Unit,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
) {
    val viewModel: DatabaseViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    var showErrorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.error) {
        showErrorDialog = uiState.error != null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        when {
            uiState.loading -> Box(
                modifier = Modifier.fillMaxSize()
                    .padding(top = topContentPadding, bottom = bottomContentPadding),
                contentAlignment = Alignment.Center,
            ) {
                AppLoadingIndicator()
            }
            uiState.error != null && showErrorDialog -> ConfirmationDialog(
                title = stringResource(R.string.error),
                message = stringResource(R.string.error_occurred, uiState.error ?: ""),
                onDismiss = { showErrorDialog = false },
                onConfirm = {
                    showErrorDialog = false
                    viewModel.retryLoadingMeals()
                },
                confirmLabel = stringResource(R.string.try_again),
            )

            else -> {
                MealDBScreen(
                    meals = uiState.list,
                    onDeleteMeal = viewModel::deleteMeal,
                    onMealSelected = onMealSelected,
                    topContentPadding = topContentPadding,
                    bottomContentPadding = bottomContentPadding,
                )
            }
        }
    }

}


@Composable
fun MealDBScreen(
    meals: List<RandomMeal>,
    onDeleteMeal: (RandomMeal) -> Unit,
    onMealSelected: (RandomMeal) -> Unit,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
) {
    if (meals.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize()
                .padding(top = topContentPadding, bottom = bottomContentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Small),
                modifier = Modifier.padding(AppSpacing.ExtraLarge),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Text(
                    text = stringResource(R.string.no_saved_dishes),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.no_saved_dishes_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppSpacing.Large,
            top = topContentPadding + AppSpacing.Small,
            end = AppSpacing.Large,
            bottom = AppSpacing.Small + bottomContentPadding,
        ),
    ) {
        itemsIndexed(meals, key = { _, meal -> meal.id }) { index, meal ->
            val rowShape = when {
                meals.size == 1 -> AppCardShape
                index == 0 -> AppCardShape.copy(
                    bottomStart = CornerSize(0.dp),
                    bottomEnd = CornerSize(0.dp),
                )
                index == meals.lastIndex -> AppCardShape.copy(
                    topStart = CornerSize(0.dp),
                    topEnd = CornerSize(0.dp),
                )
                else -> RectangleShape
            }
            MealDBItem(
                meal = meal,
                shape = rowShape,
                showDivider = index < meals.lastIndex,
                onDeleteMeal = onDeleteMeal,
                onClick = { onMealSelected(meal) },
            )
        }
    }
}

@Composable
private fun MealDBItem(
    meal: RandomMeal,
    shape: Shape,
    showDivider: Boolean,
    onDeleteMeal: (RandomMeal) -> Unit,
    onClick: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val subtitle = listOfNotNull(meal.strArea, meal.strCategory)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .joinToString(" · ")

    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.clip(shape),
        enableDismissFromStartToEnd = false,
        onDismiss = { onDeleteMeal(meal) },
        backgroundContent = { DismissBackground(dismissState) },
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column {
                Row(
                    modifier = Modifier.padding(horizontal = AppSpacing.Medium, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Medium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = rememberAsyncImagePainter(meal.strMealThumb),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(AppSizes.SavedDishCardImage)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = meal.strMeal?.takeIf(String::isNotBlank) ?: stringResource(R.string.unknown),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (showDivider) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = AppSizes.SavedDishCardImage + AppSpacing.ExtraLarge),
                    )
                }
            }
        }
    }
}

@Composable
fun SavedMealDetailScreen(
    meal: RandomMeal,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
) {
    val viewModel: DatabaseViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val context = LocalContext.current
    val mealId = meal.idMeal?.trim().orEmpty()
    val removedMessage = stringResource(R.string.dish_removed)
    val failedMessage = stringResource(R.string.dish_remove_failed)

    SavedMealDetailContent(
        meal = meal,
        removing = mealId in state.removingMealIds,
        removeEnabled = mealId.isNotEmpty() && !state.loading,
        onRemove = {
            viewModel.deleteMealWithFeedback(
                meal,
                onSuccess = {
                    Toast.makeText(context, removedMessage, Toast.LENGTH_SHORT).show()
                    onDeleted()
                },
                onFailure = { Toast.makeText(context, failedMessage, Toast.LENGTH_SHORT).show() },
            )
        },
        modifier = modifier,
        topContentPadding = topContentPadding,
    )
}

@Composable
internal fun SavedMealDetailContent(
    meal: RandomMeal,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    removing: Boolean = false,
    removeEnabled: Boolean = true,
) {
    val color = MaterialTheme.colorScheme.error
    MealDetailsPage(
        meal = meal.toMealDetails(),
        modifier = modifier,
        topContentPadding = topContentPadding,
        headerAction = {
            if (removing) {
                RecipeChangeLabel(stringResource(R.string.removing_dish), color)
            } else {
                OutlinedIconButton(
                    onClick = onRemove,
                    enabled = removeEnabled,
                    colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = color),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.remove_from_saved),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    )
}

@Composable
fun DismissBackground(dismissState: SwipeToDismissBoxState) {
    val showDeleteAction = dismissState.targetValue != SwipeToDismissBoxValue.Settled

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (showDeleteAction) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(44.dp)
                    .width(38.dp)
                    .clip(RoundedCornerShape(25))
                    .background(MaterialTheme.colorScheme.errorContainer),
            ) {
                Icon(
                    imageVector = Icons.Sharp.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}
