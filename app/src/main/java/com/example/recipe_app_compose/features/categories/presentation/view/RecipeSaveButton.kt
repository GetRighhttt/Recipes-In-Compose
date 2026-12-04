package com.example.recipe_app_compose.features.categories.presentation.view

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recipe_app_compose.R
import com.example.recipe_app_compose.features.categories.domain.model.details.containsSavedMeal
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.DatabaseViewModel
import com.example.recipe_app_compose.ui.theme.AppSizes
import org.koin.compose.viewmodel.koinViewModel

/**
 * Saves the displayed recipe and shows feedback while its local write completes.
 *
 * @author Stefan Bayne
 * @since 2026-12-04
 */
@Composable
internal fun RecipeSaveAction(meal: RandomMeal, enabled: Boolean = true) {
    val viewModel: DatabaseViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val mealId = meal.idMeal?.trim().orEmpty()
    val saved = state.list.containsSavedMeal(mealId)
    val context = LocalContext.current
    val name = meal.strMeal ?: stringResource(R.string.unknown)
    val savedMessage = stringResource(R.string.dish_saved_message, name)
    val alreadySavedMessage = stringResource(R.string.dish_already_saved_message, name)
    val saveFailedMessage = stringResource(R.string.dish_save_failed)

    if (mealId in state.savingMealIds) {
        RecipeChangeLabel(stringResource(R.string.saving_dish))
    } else {
        RecipeSaveButton(
            saved = saved,
            enabled = enabled && !state.loading && mealId.isNotEmpty(),
            onClick = {
                if (saved) {
                    Toast.makeText(context, alreadySavedMessage, Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.saveMeal(
                        meal,
                        onSuccess = { Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show() },
                        onFailure = { Toast.makeText(context, saveFailedMessage, Toast.LENGTH_SHORT).show() },
                    )
                }
            },
        )
    }
}

@Composable
internal fun RecipeSaveButton(saved: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Icon(
            imageVector = if (saved) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(if (saved) R.string.saved else R.string.save),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun RecipeChangeLabel(label: String, color: Color = MaterialTheme.colorScheme.primary) {
    val phase by rememberInfiniteTransition(label = "Pending dots").animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 390, easing = LinearEasing)),
        label = "Active dot",
    )
    Box(
        modifier = Modifier.heightIn(min = AppSizes.MinimumTouchTarget),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = buildAnnotatedString {
                append(label)
                repeat(3) { dot ->
                    val opacity = if (dot == phase.toInt()) 1f else 0.36f
                    withStyle(SpanStyle(color = color.copy(alpha = opacity))) {
                        append('.')
                    }
                }
            },
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Polite
            },
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
        )
    }
}
