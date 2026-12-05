package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.example.recipe_app_compose.R
import com.example.recipe_app_compose.features.categories.domain.model.details.MealDetails
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing

@Composable
internal fun MealDetailsPage(
    meal: MealDetails,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    headerAction: (@Composable () -> Unit)? = null,
    trailAction: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxSize(),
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
        ) {
            if (trailAction != null) item { trailAction() }
            item {
                MealDetailsContent(
                    meal = meal,
                    headerAction = headerAction,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MealDetailsContent(
    meal: MealDetails,
    modifier: Modifier = Modifier,
    headerAction: (@Composable () -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    val category = meal.category.ifBlank { stringResource(R.string.unknown) }
    val cuisine = meal.cuisine.ifBlank { stringResource(R.string.unknown) }
    val hasIngredients = meal.ingredients.isNotEmpty()
    val hasInstructions = meal.instructions.isNotBlank()
    val hasSource = meal.sourceUrl.isNotBlank()
    val hasVideo = meal.youtubeUrl.isNotBlank()

    Column(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy((-18).dp)) {
            Image(
                painter = rememberAsyncImagePainter(meal.imageUrl),
                contentDescription = meal.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.64f)
                    .clip(AppCardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = AppSpacing.Small)
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.background,
                        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    )
                    .padding(start = 12.dp, top = 10.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.ExtraSmall),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = meal.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    headerAction?.invoke()
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Large),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.ExtraSmall),
                ) {
                    MealFact(stringResource(R.string.category), category, Icons.Default.Restaurant)
                    MealFact(stringResource(R.string.cuisine), cuisine, Icons.Default.Public)
                }
            }
        }

        if (hasIngredients || hasInstructions) {
            RecipeGroup(modifier = Modifier.padding(top = 18.dp)) {
                if (hasIngredients) {
                    RecipeSection(
                        mealId = meal.id,
                        title = stringResource(R.string.ingredients_title),
                        icon = Icons.Default.FormatListNumbered,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            meal.ingredients.forEachIndexed { index, ingredient ->
                                IngredientRow(number = index + 1, ingredient = ingredient)
                            }
                        }
                    }
                }
                if (hasIngredients && hasInstructions) RecipeDivider()
                if (hasInstructions) {
                    RecipeSection(
                        mealId = meal.id,
                        title = stringResource(R.string.cooking_instructions),
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                    ) {
                        Text(text = meal.instructions, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        if (hasSource || hasVideo) {
            Text(
                text = stringResource(R.string.resources),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(start = 4.dp, top = 16.dp, bottom = 6.dp)
                    .semantics { heading() },
            )
            RecipeGroup {
                if (hasSource) {
                    RecipeResource(
                        title = stringResource(R.string.view_original_recipe),
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        onClick = { uriHandler.openUri(meal.sourceUrl) },
                    )
                }
                if (hasSource && hasVideo) RecipeDivider()
                if (hasVideo) {
                    RecipeResource(
                        title = stringResource(R.string.watch_video_instructions),
                        icon = Icons.Default.PlayArrow,
                        onClick = { uriHandler.openUri(meal.youtubeUrl) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(horizontal = AppSpacing.Medium), content = content)
    }
}

@Composable
private fun RecipeDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun RecipeSection(
    mealId: String,
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable(mealId) { mutableStateOf(false) }
    val expansionState = stringResource(if (expanded) R.string.section_expanded else R.string.section_collapsed)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "Recipe section chevron",
    )

    RecipeDetailRow(
        title = title,
        icon = icon,
        modifier = Modifier.semantics { stateDescription = expansionState },
        onClick = { expanded = !expanded },
        emphasized = true,
    ) {
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(20.dp).rotate(rotation),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (expanded) {
        Column(
            modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = AppSpacing.Medium),
            content = content,
        )
    }
}

@Composable
private fun RecipeResource(title: String, icon: ImageVector, onClick: () -> Unit) {
    RecipeDetailRow(title = title, icon = icon, onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RecipeDetailRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = AppSizes.MinimumTouchTarget)
            .padding(vertical = AppSpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
        )
        trailing()
    }
}

@Composable
private fun MealFact(label: String, value: String, icon: ImageVector) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

@Composable
private fun IngredientRow(number: Int, ingredient: String) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
    ) {
        Text(
            text = stringResource(R.string.ingredient_number, number),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = ingredient,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
    }
}
