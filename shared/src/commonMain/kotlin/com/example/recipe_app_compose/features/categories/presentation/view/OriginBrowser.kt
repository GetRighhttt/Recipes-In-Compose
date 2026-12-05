package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.components.CompactSearchField
import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.data.CuisineTrail
import com.example.recipe_app_compose.features.categories.presentation.OriginShortcut
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.action_check
import com.example.recipe_app_compose.shared.generated.resources.action_chevron_forward
import com.example.recipe_app_compose.shared.generated.resources.all_crumbs
import com.example.recipe_app_compose.shared.generated.resources.cuisine_explored
import com.example.recipe_app_compose.shared.generated.resources.browse_crumbs_from
import com.example.recipe_app_compose.shared.generated.resources.crumbs_unavailable
import com.example.recipe_app_compose.shared.generated.resources.metadata_public
import com.example.recipe_app_compose.shared.generated.resources.no_crumbs_found
import com.example.recipe_app_compose.shared.generated.resources.no_visited_countries
import com.example.recipe_app_compose.shared.generated.resources.search_crumbs_by_country
import com.example.recipe_app_compose.shared.generated.resources.try_again
import com.example.recipe_app_compose.ui.theme.AppSpacing
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.exploreTypography
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shows a compact group of cuisine shortcuts and a searchable list of the full catalog.
 * @author Stefan Bayne
 * @since 2026-12-04
 */
@Composable
internal fun OriginBrowser(
    origins: Resource<List<String>>,
    shortcuts: List<OriginShortcut>,
    exploredCountries: Set<String>,
    onSelect: (String) -> Unit,
    onShowAll: () -> Unit,
    onRetry: () -> Unit,
) {
    val countries = origins.data.orEmpty()
    val exploredLabel = stringResource(Res.string.cuisine_explored)

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Small)) {
        val title: @Composable (Modifier) -> Unit = { modifier ->
            Text(
                text = stringResource(Res.string.browse_crumbs_from),
                modifier = modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        val allCrumbs: @Composable () -> Unit = {
            if (countries.isNotEmpty() && origins !is Resource.Loading) {
                TextButton(onClick = onShowAll) {
                    Text(stringResource(Res.string.all_crumbs), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (LocalDensity.current.fontScale >= 1.3f) {
            title(Modifier)
            allCrumbs()
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                title(Modifier.weight(1f))
                allCrumbs()
            }
        }
        when {
            origins is Resource.Loading -> AppLoadingIndicator()
            countries.isEmpty() -> {
                Text(stringResource(Res.string.crumbs_unavailable))
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.try_again)) }
            }
            else -> {
                val fontScale = LocalDensity.current.fontScale
                val columns = when {
                    fontScale >= 1.8f -> 1
                    fontScale >= 1.3f -> 2
                    else -> 3
                }
                shortcuts.chunked(columns).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
                    ) {
                        row.forEach { shortcut ->
                            val explored = shortcut.country in exploredCountries
                            val colors = MaterialTheme.colorScheme
                            Surface(
                                onClick = { onSelect(shortcut.country) },
                                modifier = Modifier.weight(1f).fillMaxHeight().semantics {
                                    if (explored) stateDescription = exploredLabel
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (explored) colors.primary.copy(alpha = 0.15f).compositeOver(colors.background)
                                    else colors.surfaceContainerLow,
                                contentColor = colors.onSurface,
                            ) {
                                Box(Modifier.heightIn(min = 76.dp)) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                    ) {
                                        if (shortcut.flag.isEmpty()) {
                                            Icon(
                                                painterResource(Res.drawable.metadata_public), null,
                                                Modifier.size(28.dp), tint = colors.primary,
                                            )
                                        } else {
                                            Text(
                                                text = shortcut.flag,
                                                modifier = Modifier.clearAndSetSemantics { },
                                                fontSize = 24.sp,
                                                lineHeight = 28.sp,
                                            )
                                        }
                                        Text(
                                            text = shortcut.country,
                                            style = MaterialTheme.typography.labelLarge,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                    if (explored) {
                                        Box(
                                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                                                .size(16.dp).background(colors.primary, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painterResource(Res.drawable.action_check), null,
                                                Modifier.size(11.dp),
                                                tint = if (colors.background.luminance() < 0.5f) Color.Black else Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

}

/** Searchable country catalog shown as a regular navigation destination. */
@Composable
fun CountriesScreen(
    origins: Resource<List<String>>,
    exploredCountries: List<String>?,
    visitedOnly: Boolean,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit,
    topContentPadding: Dp,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val exploredLabel = stringResource(Res.string.cuisine_explored)
    val collected = exploredCountries.orEmpty()
    val countries = if (visitedOnly) collected.asReversed() else origins.data.orEmpty()
    val loading = if (visitedOnly) exploredCountries == null else origins is Resource.Loading
    val search = query.trim()
    val matches = countries.filter { it.contains(search, ignoreCase = true) }
    val roundSize = collected.size % CuisineTrail.STAMPS_PER_ROUND
    val roundStamps = collected.takeLast(roundSize).toSet()

    MaterialTheme(typography = exploreTypography()) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = AppSizes.MaximumReadableWidth).fillMaxSize()
                    .imePadding()
                    .padding(top = topContentPadding + AppSpacing.Small)
                    .padding(horizontal = AppSpacing.Large),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Small),
            ) {
                when {
                    loading -> AppLoadingIndicator()
                    visitedOnly && countries.isEmpty() -> Text(stringResource(Res.string.no_visited_countries))
                    countries.isEmpty() -> {
                        Text(stringResource(Res.string.crumbs_unavailable))
                        TextButton(onClick = onRetry) { Text(stringResource(Res.string.try_again)) }
                    }
                    else -> {
                        CompactSearchField(
                            value = query,
                            placeholder = stringResource(Res.string.search_crumbs_by_country),
                            onValueChange = { query = it },
                            onSearch = { focusManager.clearFocus() },
                        )
                        if (matches.isEmpty()) Text(stringResource(Res.string.no_crumbs_found))
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = AppSpacing.Medium),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.Small),
                        ) {
                            items(matches, key = { it }) { country ->
                                val explored = visitedOnly || country in roundStamps
                                val colors = MaterialTheme.colorScheme
                                Surface(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSelect(country)
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics {
                                        if (explored) stateDescription = exploredLabel
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (explored) colors.primary.copy(alpha = 0.15f).compositeOver(colors.background)
                                        else colors.surfaceContainerLow,
                                    contentColor = colors.onSurface,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(country, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                        if (explored) {
                                            Icon(painterResource(Res.drawable.action_check), null, Modifier.size(16.dp), tint = colors.primary)
                                        }
                                        Icon(
                                            painterResource(Res.drawable.action_chevron_forward), null,
                                            Modifier.size(16.dp), tint = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
