package com.example.recipe_app_compose.features.categories.presentation.view

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recipe_app_compose.BuildConfig
import com.example.recipe_app_compose.R
import com.example.recipe_app_compose.OnboardingActivity
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.DatabaseViewModel
import com.example.recipe_app_compose.ui.theme.AppControlShape
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppSpacing

/**
 * Presents app information and guidance for the main recipe screens.
 *
 * @author Stefan Bayne
 * @since 2024-09-23
 */
internal enum class ScreenInfoPage(val label: Int) {
    Explore(R.string.about_app),
    Search(R.string.search_help),
    Nearby(R.string.nearby_help),
    Saved(R.string.saved_help),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScreenInfoSheet(
    page: ScreenInfoPage,
    onDismiss: () -> Unit,
    savedViewModel: DatabaseViewModel?,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets.safeDrawing },
    ) {
        ScreenInfoSheetContent(page = page, onDone = onDismiss, savedViewModel = savedViewModel)
    }
}

@Composable
internal fun AboutSheetContent(onDone: () -> Unit) {
    ScreenInfoSheetContent(page = ScreenInfoPage.Explore, onDone = onDone)
}

@Composable
private fun ScreenInfoSheetContent(
    page: ScreenInfoPage,
    onDone: () -> Unit,
    savedViewModel: DatabaseViewModel? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        TextButton(
            onClick = onDone,
            modifier = Modifier.align(Alignment.End).padding(end = AppSpacing.Small),
        ) {
            Text(stringResource(R.string.about_done))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = AppSpacing.Large, end = AppSpacing.Large, bottom = AppSpacing.ExtraLarge),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.ExtraLarge),
        ) {
            Text(
                text = stringResource(if (page == ScreenInfoPage.Explore) R.string.about_title else page.label),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            when (page) {
                ScreenInfoPage.Explore -> AboutSections()
                ScreenInfoPage.Search -> {
                    HelpSection(R.string.help_find_recipe_title, R.string.help_find_recipe_message)
                    HelpSection(R.string.help_open_recipe_title, R.string.help_open_recipe_message)
                }
                ScreenInfoPage.Nearby -> {
                    HelpSection(R.string.help_choose_area_title, R.string.help_choose_area_message)
                    HelpSection(R.string.help_find_place_title, R.string.help_find_place_message)
                }
                ScreenInfoPage.Saved -> {
                    HelpSection(R.string.help_keep_recipes_title, R.string.help_keep_recipes_message)
                    HelpSection(R.string.help_remove_recipe_title, R.string.help_remove_recipe_message)
                    if (savedViewModel != null) {
                        RemoveAllSavedDishesAction(viewModel = savedViewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoveAllSavedDishesAction(viewModel: DatabaseViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    if (state.list.isEmpty()) return

    val context = LocalContext.current
    val removedMessage = stringResource(R.string.all_saved_dishes_removed)
    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    val destructiveColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)

    TextButton(
        onClick = { showConfirmation = true },
        colors = destructiveColors,
    ) {
        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
        Text(
            text = stringResource(R.string.remove_all_saved_dishes),
            modifier = Modifier.padding(start = AppSpacing.Small),
        )
    }
    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text(stringResource(R.string.remove_all_saved_dishes_title)) },
            text = { Text(stringResource(R.string.remove_all_saved_dishes_message)) },
            dismissButton = {
                TextButton(onClick = { showConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false
                        viewModel.deleteAllMeals {
                            Toast.makeText(context, removedMessage, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = destructiveColors,
                ) {
                    Text(stringResource(R.string.remove_all))
                }
            },
        )
    }
}

@Composable
private fun AboutSections() {
    val context = LocalContext.current
    AboutSection(title = stringResource(R.string.app_name)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppSizes.MinimumTouchTarget)
                .padding(horizontal = AppSpacing.Large, vertical = AppSpacing.Small),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.app_version_label),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    AboutSection(title = stringResource(R.string.about_demo)) {
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(context, OnboardingActivity::class.java)
                        .putExtra("replay_onboarding", true),
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = AppSizes.MinimumTouchTarget),
        ) {
            Text(stringResource(R.string.about_reinstall), modifier = Modifier.weight(1f))
        }
    }
    AboutSection(title = stringResource(R.string.about_data_and_source)) {
        AboutLink(
            title = stringResource(R.string.the_mealdb),
            url = stringResource(R.string.https_www_themealdb_com_api_php),
        )
        AboutDivider()
        AboutLink(
            title = stringResource(R.string.about_yelp),
            url = stringResource(R.string.https_docs_developer_yelp_com_reference_v3_business_search),
        )
        AboutDivider()
        AboutLink(
            title = stringResource(R.string.github),
            url = stringResource(R.string.https_github_com_getrighhttt_recipecompose),
        )
    }
}

@Composable
private fun HelpSection(title: Int, message: Int) {
    AboutSection(title = stringResource(title)) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(AppSpacing.Large),
        )
    }
}

@Composable
private fun AboutSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Small)) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = AppSpacing.Large).semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AppControlShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun AboutLink(title: String, url: String) {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSizes.MinimumTouchTarget)
            .clickable { uriHandler.openUri(url) }
            .padding(horizontal = AppSpacing.Large, vertical = AppSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun AboutDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = AppSpacing.Large))
}
