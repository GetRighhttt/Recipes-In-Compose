package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.data.CuisineTrail
import com.example.recipe_app_compose.features.categories.domain.model.randommeal.RandomMeal
import com.example.recipe_app_compose.features.categories.domain.states.RandomMealUiState
import com.example.recipe_app_compose.features.categories.presentation.RecipeStore
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.action_check
import com.example.recipe_app_compose.shared.generated.resources.action_chevron_forward
import com.example.recipe_app_compose.shared.generated.resources.action_refresh
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail_catalog_complete
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail_complete
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail_hint
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail_progress
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail_stamp_collected
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail_next_stop
import com.example.recipe_app_compose.shared.generated.resources.cuisines_explored
import com.example.recipe_app_compose.shared.generated.resources.featured_recipe_unavailable
import com.example.recipe_app_compose.shared.generated.resources.metadata_public
import com.example.recipe_app_compose.shared.generated.resources.nav_restaurant
import com.example.recipe_app_compose.shared.generated.resources.recipe_inspiration
import com.example.recipe_app_compose.shared.generated.resources.surprise_me
import com.example.recipe_app_compose.shared.generated.resources.try_again
import com.example.recipe_app_compose.shared.generated.resources.unknown
import com.example.recipe_app_compose.shared.generated.resources.view_recipe
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing
import com.example.recipe_app_compose.ui.theme.exploreTypography
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Shared Explore home screen. Hosts supply navigation and platform-only actions. */
@Composable
fun RecipeScreen(
    origins: Resource<List<String>>,
    exploredCountries: List<String>?,
    featuredMealState: RandomMealUiState,
    onOriginSelected: (String) -> Unit,
    onShowAllCountries: () -> Unit,
    onFeaturedDish: () -> Unit,
    onRetry: () -> Unit,
    onRefreshFeatured: () -> Unit,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
    initialLoadEnabled: Boolean = true,
) {
    var initialLoadComplete by rememberSaveable { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (initialLoadComplete) 1f else 0f,
        animationSpec = tween(180),
        label = "Explore entrance",
    )
    LaunchedEffect(initialLoadEnabled) {
        if (initialLoadEnabled && !initialLoadComplete) {
            delay(1_200)
            initialLoadComplete = true
        }
    }
    val catalog = origins.data.orEmpty()
    val collected = exploredCountries.orEmpty()
    val goal = CuisineTrail.STAMPS_PER_ROUND
    val completedRounds = collected.size / goal
    val catalogComplete = catalog.isNotEmpty() && catalog.all { it in collected }
    var seenRounds by rememberSaveable { mutableIntStateOf(-1) }
    val trailOpacity = remember { Animatable(1f) }
    val showingMilestone = seenRounds in 0 until completedRounds
    val roundSize = if (showingMilestone || (catalogComplete && collected.size % goal == 0)) {
        goal
    } else {
        collected.size % goal
    }
    val roundStamps = collected.takeLast(roundSize)
    val stops = RecipeStore.trailStops(catalog, collected, roundStamps)
    val nextCountry = stops.firstOrNull { it.country !in collected }?.country

    LaunchedEffect(exploredCountries, completedRounds) {
        if (exploredCountries == null) return@LaunchedEffect
        if (showingMilestone) {
            val motionEnabled = coroutineContext[MotionDurationScale]?.scaleFactor != 0f
            if (motionEnabled && !catalogComplete) {
                delay(650)
                trailOpacity.animateTo(0.15f, tween(160))
            }
            seenRounds = completedRounds
            trailOpacity.animateTo(1f, tween(220))
        } else if (seenRounds == -1) {
            seenRounds = completedRounds
        }
    }

    MaterialTheme(typography = exploreTypography()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = AppSizes.MaximumReadableWidth).fillMaxWidth()
                    .graphicsLayer { alpha = contentAlpha }
                    .then(if (!initialLoadComplete) Modifier.clearAndSetSemantics {} else Modifier),
                userScrollEnabled = initialLoadComplete,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = topContentPadding + 12.dp,
                    end = 16.dp,
                    bottom = bottomContentPadding + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item {
                    Box(Modifier.graphicsLayer { alpha = trailOpacity.value }) {
                        CuisineTrailCard(
                            collected = collected.size,
                            roundSize = roundSize,
                            showingMilestone = showingMilestone,
                            catalogComplete = catalogComplete,
                            nextCountry = nextCountry,
                            onOriginSelected = onOriginSelected,
                        )
                    }
                }
                item {
                    Box(Modifier.graphicsLayer { alpha = trailOpacity.value }) {
                        OriginBrowser(origins, stops, roundStamps.toSet(), onOriginSelected, onShowAllCountries, onRetry)
                    }
                }
                item { FeaturedSection(featuredMealState, onFeaturedDish, onRefreshFeatured) }
            }
            if (contentAlpha < 1f) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer { alpha = 1f - contentAlpha }
                        .background(MaterialTheme.colorScheme.background)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AppLoadingIndicator(size = 44.dp)
                }
            }
        }
    }
}

@Composable
fun TrailStampBanner(country: String) {
    val colors = MaterialTheme.colorScheme
    val typography = exploreTypography()
    var visible by rememberSaveable(country) { mutableStateOf(false) }
    var shown by rememberSaveable(country) { mutableStateOf(false) }
    LaunchedEffect(country) {
        if (shown) return@LaunchedEffect
        visible = true
        delay(3_200)
        shown = true
        visible = false
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.94f),
        exit = fadeOut(tween(320)) + shrinkVertically(tween(320)),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            contentColor = colors.primary,
            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(painterResource(Res.drawable.action_check), null, Modifier.size(20.dp))
                Text(
                    stringResource(Res.string.cuisine_trail_stamp_collected, country),
                    modifier = Modifier.weight(1f),
                    style = typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun CuisineTrailCard(
    collected: Int,
    roundSize: Int,
    showingMilestone: Boolean,
    catalogComplete: Boolean,
    nextCountry: String?,
    onOriginSelected: (String) -> Unit,
) {
    val goal = CuisineTrail.STAMPS_PER_ROUND
    val complete = showingMilestone || catalogComplete
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val paper = if (dark) Color(0xFF36291A) else Color(0xFFF6E4BF)
    val ink = if (dark) Color(0xFFFFE2B0) else Color(0xFF3E2816)
    val accent = if (dark) Color(0xFFFFB477) else Color(0xFF98421F)
    val onAccent = if (dark) Color(0xFF361802) else Color.White

    Surface(shape = RoundedCornerShape(20.dp), color = paper, contentColor = ink) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(Res.string.cuisine_trail),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Box(Modifier.size(44.dp).background(accent.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(if (complete) Res.drawable.action_check else Res.drawable.metadata_public),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = accent,
                    )
                }
            }
            Text(
                text = stringResource(
                    when {
                        catalogComplete -> Res.string.cuisine_trail_catalog_complete
                        showingMilestone -> Res.string.cuisine_trail_complete
                        else -> Res.string.cuisine_trail_hint
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(goal) { step ->
                    Box(Modifier.weight(1f).height(6.dp).background(if (complete || step < roundSize) accent else ink.copy(alpha = 0.18f), CircleShape))
                }
            }
            Text(
                text = if (catalogComplete) stringResource(Res.string.cuisines_explored, collected)
                else stringResource(Res.string.cuisine_trail_progress, roundSize, goal, collected),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
            if (nextCountry != null) {
                Button(
                    onClick = { onOriginSelected(nextCountry) },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                ) {
                    Text(
                        stringResource(Res.string.cuisine_trail_next_stop, nextCountry),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Icon(painterResource(Res.drawable.action_chevron_forward), null, Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun FeaturedSection(state: RandomMealUiState, onOpen: () -> Unit, onRefresh: () -> Unit) {
    val meal = state.item.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val heading: @Composable (Modifier) -> Unit = { modifier ->
            Text(
                stringResource(Res.string.recipe_inspiration),
                modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        val refresh: @Composable () -> Unit = {
            if (meal != null || state.loading) {
                TextButton(onClick = onRefresh, enabled = !state.loading) {
                    if (state.loading) {
                        AppLoadingIndicator()
                    } else {
                        Icon(painterResource(Res.drawable.action_refresh), null, Modifier.size(16.dp))
                        Text(stringResource(Res.string.surprise_me), Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
        if (LocalDensity.current.fontScale >= 1.3f) {
            heading(Modifier)
            refresh()
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                heading(Modifier.weight(1f))
                refresh()
            }
        }

        if (meal != null) FeaturedMealCard(meal, state.loading, onOpen)
        if (!state.loading && (meal == null || state.error != null)) {
            Text(
                stringResource(Res.string.featured_recipe_unavailable),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (meal == null) TextButton(onClick = onRefresh) { Text(stringResource(Res.string.try_again)) }
        }
    }
}

@Composable
private fun FeaturedMealCard(meal: RandomMeal, loading: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val metadata = listOfNotNull(meal.strCategory, meal.origin)
        .map(String::trim).filter(String::isNotEmpty).distinct().joinToString(" · ")

    Surface(onClick = onClick, enabled = !loading, shape = RoundedCornerShape(18.dp), color = colors.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9).background(colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(Res.drawable.nav_restaurant), null, tint = colors.onSurfaceVariant)
                AsyncImage(meal.strMealThumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    meal.strMeal?.takeIf(String::isNotBlank) ?: stringResource(Res.string.unknown),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (metadata.isNotEmpty()) {
                    Text(metadata, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(Res.string.view_recipe), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    Icon(painterResource(Res.drawable.action_chevron_forward), null, Modifier.size(14.dp), tint = colors.primary)
                }
            }
        }
    }
}

@Composable
internal fun BrowseRecipeRow(
    name: String,
    imageUrl: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.Medium, vertical = AppSpacing.Small),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = rememberAsyncImagePainter(imageUrl),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
            )
            Text(
                text = name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Icon(
                painter = painterResource(Res.drawable.action_chevron_forward),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
