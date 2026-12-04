package com.example.recipe_app_compose.features.categories.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.components.CompactSearchField
import com.example.recipe_app_compose.core.util.Resource
import com.example.recipe_app_compose.features.categories.presentation.RecipeStore
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.all_crumbs
import com.example.recipe_app_compose.shared.generated.resources.browse_crumbs_from
import com.example.recipe_app_compose.shared.generated.resources.crumbs
import com.example.recipe_app_compose.shared.generated.resources.crumbs_unavailable
import com.example.recipe_app_compose.shared.generated.resources.no_crumbs_found
import com.example.recipe_app_compose.shared.generated.resources.search_crumbs_by_country
import com.example.recipe_app_compose.shared.generated.resources.try_again
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * Shows a compact group of cuisine shortcuts and a searchable list of the full catalog.
 * @author Stefan Bayne
 * @since 2026-12-04
 */
@Composable
internal fun OriginBrowser(origins: Resource<List<String>>, onSelect: (String) -> Unit, onRetry: () -> Unit) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val countries = origins.data.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Small)) {
        Text(
            text = stringResource(Res.string.browse_crumbs_from),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            origins is Resource.Loading -> AppLoadingIndicator()
            countries.isEmpty() -> {
                Text(stringResource(Res.string.crumbs_unavailable))
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.try_again)) }
            }
            else -> {
                val shortcuts = (RecipeStore.featuredOrigins.filter(countries::contains) + countries).distinct().take(3)
                Surface(shape = AppCardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        shortcuts.forEachIndexed { index, country ->
                            if (index > 0) VerticalDivider(Modifier.fillMaxHeight())
                            TextButton(
                                onClick = { onSelect(country) },
                                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 52.dp),
                            ) {
                                Text(country, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                if (countries.size > shortcuts.size) {
                    TextButton(onClick = { showAll = true }) { Text(stringResource(Res.string.all_crumbs)) }
                }
            }
        }
    }

    if (showAll && countries.isNotEmpty()) {
        OriginPicker(countries, onDismiss = { showAll = false }) { country ->
            showAll = false
            onSelect(country)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OriginPicker(countries: List<String>, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val matches = countries.filter { it.contains(query.trim(), ignoreCase = true) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxHeight(0.88f).padding(horizontal = AppSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Small),
        ) {
            Text(
                text = stringResource(Res.string.crumbs),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            CompactSearchField(
                value = query,
                placeholder = stringResource(Res.string.search_crumbs_by_country),
                onValueChange = { query = it },
                onSearch = { focusManager.clearFocus() },
            )
            if (matches.isEmpty()) Text(stringResource(Res.string.no_crumbs_found))
            LazyColumn {
                items(matches, key = { it }) { country ->
                    ListItem(
                        headlineContent = { Text(country) },
                        modifier = Modifier.clickable(role = Role.Button) { onSelect(country) },
                    )
                }
            }
        }
    }
}
