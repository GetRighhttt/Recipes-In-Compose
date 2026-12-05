package com.example.recipe_app_compose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.core.components.NetworkUnavailableScreen
import com.example.recipe_app_compose.core.navigation.CategoryScreen
import com.example.recipe_app_compose.core.navigation.NavigationItem
import com.example.recipe_app_compose.core.navigation.RecipeApp
import com.example.recipe_app_compose.core.navigation.navigateToPrimaryDestination
import com.example.recipe_app_compose.core.onboarding.OnboardingPreferences
import com.example.recipe_app_compose.core.util.connectivity.ConnectivityStatus
import com.example.recipe_app_compose.core.util.connectivity.openNetworkSettings
import com.example.recipe_app_compose.core.util.connectivity.rememberConnectivityMonitor
import com.example.recipe_app_compose.features.categories.presentation.view.ScreenInfoPage
import com.example.recipe_app_compose.features.categories.presentation.view.ScreenInfoSheet
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.DatabaseViewModel
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.RecipeViewModel
import com.example.recipe_app_compose.features.onboarding.presentation.OnboardingCompletionOverlay
import com.example.recipe_app_compose.ui.theme.AppSpacing
import com.example.recipe_app_compose.ui.theme.CHROME_CONTAINER_ALPHA
import com.example.recipe_app_compose.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * Hosts the Android recipe flow and observes network availability for offline recovery.
 *
 * @author Stefan Bayne
 * @since 2024-09-20
 */
class MainActivity : ComponentActivity() {
    companion object {
        internal const val EXTRA_SHOW_ONBOARDING_COMPLETION =
            "com.example.recipe_app_compose.extra.SHOW_ONBOARDING_COMPLETION"
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current

            val connectivityMonitor = rememberConnectivityMonitor()
            val connectionState by connectivityMonitor.status.collectAsStateWithLifecycle(
                minActiveState = Lifecycle.State.RESUMED,
            )
            val isConnected = connectionState == ConnectivityStatus.Available

            val navController = rememberNavController()
            var openInfoPage by rememberSaveable { mutableStateOf<ScreenInfoPage?>(null) }
            var showOnboardingCompletion by rememberSaveable {
                mutableStateOf(
                    intent.getBooleanExtra(EXTRA_SHOW_ONBOARDING_COMPLETION, false)
                )
            }

            if (!isConnected) {
                AppTheme {
                    NetworkUnavailableScreen(
                        onRetry = connectivityMonitor::refresh,
                        onOpenNetworkSettings = context::openNetworkSettings,
                    )
                }
            } else {
                AppTheme {
                    val recipeViewModel: RecipeViewModel = koinViewModel()
                    val currentBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = currentBackStackEntry?.destination?.route
                    val primaryRoutes = setOf(
                        CategoryScreen.IngredientScreen.route,
                        CategoryScreen.NearbyScreen.route,
                        CategoryScreen.FavoriteScreen.route,
                    )
                    val isExplore = currentRoute == null || currentRoute == CategoryScreen.RecipeScreen.route
                    val isPrimaryDestination = isExplore || currentRoute in primaryRoutes
                    val compactTopBar = currentRoute == CategoryScreen.IngredientScreen.route ||
                        currentRoute == CategoryScreen.NearbyScreen.route
                    val scrollsBehindTopBar = when (currentRoute) {
                        CategoryScreen.AllCountries.route,
                        CategoryScreen.VisitedCountries.route,
                        CategoryScreen.IngredientScreen.route,
                        CategoryScreen.NearbyScreen.route,
                        CategoryScreen.MapScreen.route -> false
                        else -> true
                    }
                    val infoPage = when {
                        isExplore -> ScreenInfoPage.Explore
                        currentRoute == CategoryScreen.IngredientScreen.route -> ScreenInfoPage.Search
                        currentRoute == CategoryScreen.NearbyScreen.route -> ScreenInfoPage.Nearby
                        currentRoute == CategoryScreen.FavoriteScreen.route -> ScreenInfoPage.Saved
                        else -> null
                    }
                    val originTitle = currentBackStackEntry?.arguments?.getString(CategoryScreen.OriginRecipes.ARGUMENT)
                    val screenTitle = originTitle ?: stringResource(when (currentRoute) {
                        CategoryScreen.AllCountries.route -> R.string.all_countries
                        CategoryScreen.VisitedCountries.route -> R.string.visited_countries
                        CategoryScreen.OriginRecipes.route -> R.string.crumbs
                        CategoryScreen.RandomMealScreen.route -> R.string.featured_dish
                        CategoryScreen.IngredientScreen.route -> R.string.search
                        CategoryScreen.IngredientDetailScreen.route -> R.string.recipe_details
                        CategoryScreen.OriginRecipe.route -> R.string.recipe_details
                        CategoryScreen.FavoriteDetailScreen.route -> R.string.recipe_details
                        CategoryScreen.FavoriteScreen.route -> R.string.saved
                        CategoryScreen.NearbyScreen.route -> R.string.nearby
                        CategoryScreen.MapScreen.route -> R.string.shop_location
                        else -> R.string.explore
                    })
                    val centerTopBar = isExplore || when (currentRoute) {
                        CategoryScreen.AllCountries.route,
                        CategoryScreen.VisitedCountries.route,
                        CategoryScreen.OriginRecipes.route,
                        CategoryScreen.RandomMealScreen.route,
                        CategoryScreen.IngredientDetailScreen.route,
                        CategoryScreen.OriginRecipe.route,
                        CategoryScreen.FavoriteDetailScreen.route -> true
                        else -> false
                    }

                    val primaryItems = listOf(
                        CategoryScreen.RecipeScreen.route to NavigationItem(
                            title = stringResource(R.string.explore),
                            selectedIcon = Icons.Filled.Home,
                            unselectedIcon = Icons.Outlined.Home,
                        ),
                        CategoryScreen.IngredientScreen.route to NavigationItem(
                            title = stringResource(R.string.search),
                            selectedIcon = Icons.Outlined.Search,
                            unselectedIcon = Icons.Outlined.Search,
                        ),
                        CategoryScreen.NearbyScreen.route to NavigationItem(
                            title = stringResource(R.string.nearby),
                            selectedIcon = Icons.Filled.Storefront,
                            unselectedIcon = Icons.Outlined.Storefront,
                        ),
                        CategoryScreen.FavoriteScreen.route to NavigationItem(
                            title = stringResource(R.string.saved),
                            selectedIcon = Icons.Filled.Favorite,
                            unselectedIcon = Icons.Outlined.FavoriteBorder,
                        ),
                    )
                    val scrollBehavior = if (scrollsBehindTopBar) {
                        val topBarState = key(currentBackStackEntry?.id) { rememberTopAppBarState() }
                        TopAppBarDefaults.pinnedScrollBehavior(topBarState)
                    } else {
                        null
                    }
                    val toolbarSurface = MaterialTheme.colorScheme.surface
                    val topBarColors = TopAppBarDefaults.topAppBarColors(
                        containerColor = toolbarSurface.copy(alpha = CHROME_CONTAINER_ALPHA),
                        scrolledContainerColor = toolbarSurface.copy(alpha = 0.86f),
                    )
                    val scrollModifier = scrollBehavior?.let {
                        Modifier.nestedScroll(it.nestedScrollConnection)
                    } ?: Modifier
                    val contentUnderlapsTopBar by remember(scrollBehavior) {
                        derivedStateOf { (scrollBehavior?.state?.overlappedFraction ?: 0f) > 0.01f }
                    }
                    val topBarElevation by animateDpAsState(
                        targetValue = if (contentUnderlapsTopBar) 4.dp else 0.dp,
                        animationSpec = tween(durationMillis = 180),
                        label = "Top bar elevation",
                    )
                    val topBarModifier = if (scrollsBehindTopBar) {
                        Modifier.graphicsLayer {
                            shadowElevation = topBarElevation.toPx()
                        }
                    } else {
                        Modifier
                    }
                    Scaffold(
                        modifier = Modifier.fillMaxSize().then(scrollModifier),
                        topBar = {
                            val navigationIcon: @Composable () -> Unit = {
                                if (isExplore) {
                                    IconButton(onClick = {
                                        navController.navigate(CategoryScreen.VisitedCountries.route) { launchSingleTop = true }
                                    }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                            contentDescription = stringResource(R.string.visited_countries),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else if (!isPrimaryDestination) {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.back),
                                        )
                                    }
                                }
                            }
                            val actions: @Composable RowScope.() -> Unit = {
                                if (infoPage != null) {
                                    ScreenInfoButton(infoPage) { openInfoPage = infoPage }
                                }
                                if (currentRoute == CategoryScreen.RandomMealScreen.route) {
                                    FeaturedDishRefreshAction(recipeViewModel)
                                }
                            }
                            if (centerTopBar) {
                                CenterAlignedTopAppBar(
                                    modifier = topBarModifier,
                                    colors = topBarColors,
                                    scrollBehavior = scrollBehavior,
                                    title = {
                                        Text(
                                            text = screenTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    navigationIcon = navigationIcon,
                                    actions = actions,
                                )
                            } else {
                                TopAppBar(
                                    modifier = topBarModifier,
                                    expandedHeight = if (compactTopBar) 56.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                                    colors = topBarColors,
                                    scrollBehavior = scrollBehavior,
                                    title = {
                                        Text(
                                            text = screenTitle,
                                            style = if (compactTopBar) {
                                                MaterialTheme.typography.titleMedium
                                            } else {
                                                MaterialTheme.typography.titleLarge
                                            },
                                        )
                                    },
                                    navigationIcon = navigationIcon,
                                    actions = actions,
                                )
                            }
                        },
                        bottomBar = {
                            if (isPrimaryDestination) {
                                RecipeBottomBar(
                                    items = primaryItems,
                                    selectedRoute = currentRoute ?: CategoryScreen.RecipeScreen.route,
                                    onSelect = navController::navigateToPrimaryDestination,
                                )
                            }
                        },
                    ) { innerPadding ->
                        val layoutDirection = LocalLayoutDirection.current
                        RecipeApp(
                            navController = navController,
                            recipeViewModel = recipeViewModel,
                            modifier = Modifier
                                .padding(
                                    start = innerPadding.calculateStartPadding(layoutDirection),
                                    end = innerPadding.calculateEndPadding(layoutDirection),
                                    bottom = if (isPrimaryDestination) 0.dp else innerPadding.calculateBottomPadding(),
                                )
                                .consumeWindowInsets(innerPadding),
                            toolbarPadding = innerPadding,
                            initialLoadEnabled = !showOnboardingCompletion,
                        )
                    }
                    openInfoPage?.let { page ->
                        val savedEntry = currentBackStackEntry?.takeIf {
                            page == ScreenInfoPage.Saved &&
                                it.destination.route == CategoryScreen.FavoriteScreen.route
                        }
                        ScreenInfoSheet(
                            page = page,
                            onDismiss = { openInfoPage = null },
                            savedViewModel = savedEntry?.let {
                                koinViewModel<DatabaseViewModel>(viewModelStoreOwner = it)
                            },
                        )
                    }
                }
            }

            if (showOnboardingCompletion) {
                AppTheme {
                    OnboardingCompletionOverlay(
                        onFinished = {
                            lifecycleScope.launch {
                                runCatching {
                                    OnboardingPreferences(this@MainActivity).markCompleted()
                                }
                                intent.removeExtra(EXTRA_SHOW_ONBOARDING_COMPLETION)
                                showOnboardingCompletion = false
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeBottomBar(
    items: List<Pair<String, NavigationItem>>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val barSurface = if (dark) colors.surfaceContainerLow else colors.surface
    val barRim = if (dark) colors.onSurface.copy(alpha = 0.14f)
        else colors.surfaceContainerLowest.copy(alpha = 0.75f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = AppSpacing.Medium,
                top = 2.dp,
                end = AppSpacing.Medium,
                bottom = AppSpacing.ExtraSmall,
            ),
        shape = RoundedCornerShape(50),
        color = barSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, barRim),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup()
                .padding(horizontal = AppSpacing.ExtraSmall, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { (route, item) ->
                val selected = selectedRoute == route
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val focused by interactionSource.collectIsFocusedAsState()
                val plateOpacity = when {
                    selected && (pressed || focused) -> if (dark) 0.14f else 0.10f
                    pressed || focused -> 0.18f
                    selected -> if (dark) 0.12f else 0.08f
                    else -> 0f
                }
                val foreground = if (selected) colors.primary else colors.onSurface
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelect(route) },
                        )
                        .padding(horizontal = 2.dp)
                        .background(colors.onSurface.copy(alpha = plateOpacity), CircleShape),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                ) {
                    Box(
                        modifier = Modifier.size(width = 52.dp, height = 30.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = foreground,
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                        ),
                        color = foreground,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedDishRefreshAction(viewModel: RecipeViewModel) {
    val state by viewModel.randUiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val label = stringResource(R.string.another_dish)
    IconButton(
        onClick = viewModel::fetchRandomMeal,
        enabled = !state.loading,
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        if (state.loading && state.item.isNotEmpty()) {
            AppLoadingIndicator(size = 16.dp)
        } else {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ScreenInfoButton(page: ScreenInfoPage, onClick: () -> Unit) {
    val scope = rememberCoroutineScope()
    val shadowPulse = remember { Animatable(0f) }
    val shadowColor = MaterialTheme.colorScheme.scrim

    IconButton(
        onClick = {
            scope.launch {
                shadowPulse.animateTo(1f, tween(durationMillis = 75))
                shadowPulse.animateTo(0f, tween(durationMillis = 220))
            }
            onClick()
        },
        modifier = Modifier.padding(end = AppSpacing.Small),
    ) {
        Surface(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    val progress = shadowPulse.value
                    val color = shadowColor.copy(alpha = 0.65f + 0.35f * progress)
                    shape = CircleShape
                    shadowElevation = (3.dp + 5.dp * progress).toPx()
                    ambientShadowColor = color
                    spotShadowColor = color
                },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(page.label),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
