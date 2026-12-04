package com.example.recipe_app_compose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.recipe_app_compose.core.components.NetworkUnavailableScreen
import com.example.recipe_app_compose.core.navigation.CategoryScreen
import com.example.recipe_app_compose.core.navigation.NavigationItem
import com.example.recipe_app_compose.core.navigation.RecipeApp
import com.example.recipe_app_compose.core.navigation.navigateToPrimaryDestination
import com.example.recipe_app_compose.core.onboarding.OnboardingPreferences
import com.example.recipe_app_compose.core.util.connectivity.ConnectivityStatus
import com.example.recipe_app_compose.core.util.connectivity.openNetworkSettings
import com.example.recipe_app_compose.core.util.connectivity.rememberConnectivityMonitor
import com.example.recipe_app_compose.features.onboarding.presentation.OnboardingCompletionOverlay
import com.example.recipe_app_compose.ui.theme.AppTheme
import kotlinx.coroutines.launch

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
                    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                    val scope = rememberCoroutineScope()
                    val currentBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = currentBackStackEntry?.destination?.route
                    val selectedItemIndex = when (currentRoute) {
                        CategoryScreen.InfoScreen.route -> 1
                        else -> 0
                    }
                    val drawerRoutes = setOf(
                        CategoryScreen.RecipeScreen.route,
                        CategoryScreen.InfoScreen.route,
                    )
                    val primaryRoutes = setOf(
                        CategoryScreen.RecipeScreen.route,
                        CategoryScreen.IngredientScreen.route,
                        CategoryScreen.NearbyScreen.route,
                        CategoryScreen.FavoriteScreen.route,
                    )
                    val isDrawerDestination = currentRoute == null || currentRoute in drawerRoutes
                    val isPrimaryDestination = currentRoute in primaryRoutes
                    val screenTitle = when (currentRoute) {
                        CategoryScreen.DetailScreen.route -> R.string.category_details
                        CategoryScreen.RandomMealScreen.route -> R.string.featured_dish
                        CategoryScreen.IngredientScreen.route -> R.string.search
                        CategoryScreen.IngredientDetailScreen.route -> R.string.recipe_details
                        CategoryScreen.FavoriteDetailScreen.route -> R.string.recipe_details
                        CategoryScreen.FavoriteScreen.route -> R.string.saved
                        CategoryScreen.InfoScreen.route -> R.string.info
                        CategoryScreen.NearbyScreen.route -> R.string.nearby
                        CategoryScreen.MapScreen.route -> R.string.shop_location
                        else -> R.string.explore
                    }

                    val items = listOf(
                        NavigationItem(
                            title = stringResource(R.string.home),
                            selectedIcon = Icons.Filled.Home,
                            unselectedIcon = Icons.Outlined.Home,
                        ), NavigationItem(
                            title = stringResource(R.string.info),
                            selectedIcon = Icons.Filled.Info,
                            unselectedIcon = Icons.Outlined.Info
                        )
                    )
                    val primaryItems = listOf(
                        CategoryScreen.RecipeScreen.route to NavigationItem(
                            title = stringResource(R.string.explore),
                            selectedIcon = Icons.Filled.Home,
                            unselectedIcon = Icons.Outlined.Home,
                        ),
                        CategoryScreen.IngredientScreen.route to NavigationItem(
                            title = stringResource(R.string.search_dishes),
                            selectedIcon = Icons.Filled.Search,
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
                    ModalNavigationDrawer(
                        drawerContent = {
                            ModalDrawerSheet {
                                Spacer(modifier = Modifier.height(16.dp))
                                items.forEachIndexed { index, item ->
                                    NavigationDrawerItem(
                                        label = {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        },
                                        selected = index == selectedItemIndex,
                                        onClick = {
                                            scope.launch {
                                                drawerState.close()
                                            }
                                            val route = when (index) {
                                                1 -> CategoryScreen.InfoScreen.route
                                                else -> CategoryScreen.RecipeScreen.route
                                            }
                                            navController.navigate(route) {
                                                popUpTo(CategoryScreen.RecipeScreen.route) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (index == selectedItemIndex) {
                                                    item.selectedIcon
                                                } else item.unselectedIcon,
                                                contentDescription = item.title
                                            )
                                        },
                                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                    )
                                }
                            }
                        },
                        drawerState = drawerState,
                        gesturesEnabled = isDrawerDestination,
                    ) {
                        Scaffold(modifier = Modifier.fillMaxSize(), topBar = {
                            TopAppBar(
                                title = {
                                    if (currentRoute != CategoryScreen.RecipeScreen.route) {
                                        Text(
                                            stringResource(screenTitle),
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                    }
                                },
                                navigationIcon = {
                                    when {
                                        isDrawerDestination -> IconButton(onClick = {
                                            scope.launch {
                                                if (drawerState.isClosed) {
                                                    drawerState.open()
                                                } else {
                                                    drawerState.close()
                                                }
                                            }
                                        }) {
                                            Icon(
                                                imageVector = Icons.Default.Menu,
                                                contentDescription = stringResource(R.string.menu),
                                            )
                                        }

                                        !isPrimaryDestination -> IconButton(onClick = {
                                            navController.popBackStack()
                                        }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = stringResource(R.string.back),
                                            )
                                        }
                                    }
                                },
                            )
                        }, bottomBar = {
                            if (isPrimaryDestination) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    primaryItems.forEach { (route, item) ->
                                        val selected = currentRoute == route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigateToPrimaryDestination(route)
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) {
                                                        item.selectedIcon
                                                    } else {
                                                        item.unselectedIcon
                                                    },
                                                    contentDescription = item.title,
                                                )
                                            },
                                            label = { Text(item.title) },
                                        )
                                    }
                                }
                            }
                        }) { innerPadding ->
                            RecipeApp(
                                navController = navController,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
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
