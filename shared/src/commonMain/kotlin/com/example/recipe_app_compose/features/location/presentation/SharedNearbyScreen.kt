package com.example.recipe_app_compose.features.location.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import com.example.recipe_app_compose.features.location.domain.location.rememberLocationAccess
import com.example.recipe_app_compose.features.location.domain.model.yelp.YelpShop
import com.example.recipe_app_compose.features.location.domain.preferences.LocationPreferenceStore
import com.example.recipe_app_compose.features.location.domain.repo.YelpRepository
import com.example.recipe_app_compose.features.location.domain.states.YelpSearchArea
import com.example.recipe_app_compose.features.location.domain.states.YelpUiState
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.choose_another_location
import com.example.recipe_app_compose.shared.generated.resources.choose_shop_location_message
import com.example.recipe_app_compose.shared.generated.resources.city_or_zip_code
import com.example.recipe_app_compose.shared.generated.resources.find_shops_near_you
import com.example.recipe_app_compose.shared.generated.resources.finding_nearby_shops
import com.example.recipe_app_compose.shared.generated.resources.location_permission_explanation
import com.example.recipe_app_compose.shared.generated.resources.location_unavailable
import com.example.recipe_app_compose.shared.generated.resources.location_unavailable_message
import com.example.recipe_app_compose.shared.generated.resources.nav_storefront
import com.example.recipe_app_compose.shared.generated.resources.nav_search
import com.example.recipe_app_compose.shared.generated.resources.onboarding_nearby
import com.example.recipe_app_compose.shared.generated.resources.near_your_location
import com.example.recipe_app_compose.shared.generated.resources.no_results_found
import com.example.recipe_app_compose.shared.generated.resources.open_app_settings
import com.example.recipe_app_compose.shared.generated.resources.or_enter_location_manually
import com.example.recipe_app_compose.shared.generated.resources.search_nearby_shops
import com.example.recipe_app_compose.shared.generated.resources.search_this_area
import com.example.recipe_app_compose.shared.generated.resources.searching_near_location
import com.example.recipe_app_compose.shared.generated.resources.try_another_nearby_search
import com.example.recipe_app_compose.shared.generated.resources.try_again
import com.example.recipe_app_compose.shared.generated.resources.unable_to_load_shops
import com.example.recipe_app_compose.shared.generated.resources.use_my_location
import com.example.recipe_app_compose.ui.theme.AppSizes
import com.example.recipe_app_compose.ui.theme.AppCardShape
import com.example.recipe_app_compose.ui.theme.AppControlShape
import com.example.recipe_app_compose.ui.theme.AppSpacing
import com.example.recipe_app_compose.ui.theme.CHROME_CONTAINER_ALPHA
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Shared restaurant search, location-choice, and result-list experience. */
@Composable
fun SharedNearbyScreen(
    onShopSelected: (YelpShop) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val repository: YelpRepository = koinInject()
    val preferences: LocationPreferenceStore = koinInject()
    val locationAccess = rememberLocationAccess()
    val store = remember(repository, preferences, locationAccess) {
        NearbyStore(repository, preferences, locationAccess)
    }
    val uiState by store.uiState.collectAsState()
    val searchQuery by store.searchQuery.collectAsState()
    val manualLocationQuery by store.manualLocationQuery.collectAsState()

    LaunchedEffect(store) {
        store.restoreLocationPreference()
    }
    LaunchedEffect(store, locationAccess) {
        locationAccess.authorization.collect(store::onAuthorizationChanged)
    }
    DisposableEffect(store) {
        onDispose(store::close)
    }

    NearbyContent(
        uiState = uiState,
        searchQuery = searchQuery,
        manualLocationQuery = manualLocationQuery,
        onSearchQueryChange = store::onSearchTextChange,
        onManualLocationChange = store::onManualLocationChange,
        onSearchManualLocation = store::searchManualLocation,
        onUseCurrentLocation = store::useCurrentLocation,
        onOpenAppSettings = locationAccess::openAppSettings,
        onChooseAnotherLocation = store::chooseAnotherLocation,
        onRetry = store::retry,
        onShopSelected = onShopSelected,
        modifier = modifier,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
private fun NearbyContent(
    uiState: YelpUiState,
    searchQuery: String,
    manualLocationQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onManualLocationChange: (String) -> Unit,
    onSearchManualLocation: () -> Unit,
    onUseCurrentLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onChooseAnotherLocation: () -> Unit,
    onRetry: () -> Unit,
    onShopSelected: (YelpShop) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val hasSearchOrigin = uiState.searchArea == YelpSearchArea.CurrentLocation ||
        uiState.searchArea is YelpSearchArea.NamedLocation
    val showsResults = hasSearchOrigin && !uiState.loading &&
        uiState.error == null && uiState.list.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = AppSpacing.Medium),
    ) {
        if (hasSearchOrigin) {
            NearbySearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
            )
            SearchAreaHeader(
                searchArea = uiState.searchArea,
                onChooseAnotherLocation = onChooseAnotherLocation,
            )
            Spacer(Modifier.height(AppSpacing.ExtraSmall))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = if (showsResults) 0.dp else bottomContentPadding),
        ) {
            when {
                uiState.searchArea == YelpSearchArea.RestoringPreference ->
                    AppLoadingIndicator(Modifier.align(Alignment.Center))

                uiState.searchArea == YelpSearchArea.LocationChoiceRequired ->
                    LocationFallbackContent(
                        title = stringResource(Res.string.find_shops_near_you),
                        message = stringResource(Res.string.choose_shop_location_message),
                        primaryLabel = stringResource(Res.string.use_my_location),
                        manualLocationQuery = manualLocationQuery,
                        onManualLocationChange = onManualLocationChange,
                        onSearchManualLocation = onSearchManualLocation,
                        onPrimaryAction = onUseCurrentLocation,
                        modifier = Modifier.align(Alignment.Center),
                    )

                uiState.searchArea == YelpSearchArea.PermissionRequired ->
                    LocationFallbackContent(
                        title = stringResource(Res.string.find_shops_near_you),
                        message = stringResource(Res.string.location_permission_explanation),
                        primaryLabel = stringResource(Res.string.open_app_settings),
                        manualLocationQuery = manualLocationQuery,
                        onManualLocationChange = onManualLocationChange,
                        onSearchManualLocation = onSearchManualLocation,
                        onPrimaryAction = onOpenAppSettings,
                        modifier = Modifier.align(Alignment.Center),
                    )

                uiState.searchArea == YelpSearchArea.ResolvingCurrentLocation ->
                    LocationLoadingContent(Modifier.align(Alignment.Center))

                uiState.searchArea == YelpSearchArea.LocationUnavailable ->
                    LocationFallbackContent(
                        title = stringResource(Res.string.location_unavailable),
                        message = stringResource(Res.string.location_unavailable_message),
                        primaryLabel = stringResource(Res.string.try_again),
                        manualLocationQuery = manualLocationQuery,
                        onManualLocationChange = onManualLocationChange,
                        onSearchManualLocation = onSearchManualLocation,
                        onPrimaryAction = onUseCurrentLocation,
                        modifier = Modifier.align(Alignment.Center),
                    )

                uiState.loading -> AppLoadingIndicator(Modifier.align(Alignment.Center))

                uiState.error != null -> SearchErrorContent(
                    message = uiState.error.orEmpty(),
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center),
                )

                uiState.list.isEmpty() -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(AppSpacing.Large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Small),
                ) {
                    Icon(
                        painterResource(Res.drawable.nav_storefront),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(AppSpacing.ExtraExtraLarge),
                    )
                    Text(
                        stringResource(Res.string.no_results_found),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(Res.string.try_another_nearby_search),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                else -> NearbyShopList(uiState.list, onShopSelected, bottomContentPadding)
            }
        }
    }
}

@Composable
private fun SearchAreaHeader(
    searchArea: YelpSearchArea,
    onChooseAnotherLocation: () -> Unit,
) {
    val label = when (searchArea) {
        YelpSearchArea.CurrentLocation -> stringResource(Res.string.near_your_location)
        is YelpSearchArea.NamedLocation ->
            stringResource(Res.string.searching_near_location, searchArea.value)
        else -> return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(vertical = AppSpacing.ExtraSmall),
        )
        TextButton(onClick = onChooseAnotherLocation) {
            Text(stringResource(Res.string.choose_another_location))
        }
    }
}

@Composable
private fun NearbySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = CHROME_CONTAINER_ALPHA)
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(Res.string.search_nearby_shops)) },
        leadingIcon = {
            Icon(painterResource(Res.drawable.nav_search), contentDescription = null)
        },
        singleLine = true,
        shape = AppControlShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LocationLoadingContent(modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AppLoadingIndicator()
        Spacer(Modifier.height(AppSpacing.Medium))
        Text(
            text = stringResource(Res.string.finding_nearby_shops),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun LocationFallbackContent(
    title: String,
    message: String,
    primaryLabel: String,
    manualLocationQuery: String,
    onManualLocationChange: (String) -> Unit,
    onSearchManualLocation: () -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Surface(
        modifier = modifier.widthIn(max = 480.dp).fillMaxWidth(),
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(Res.drawable.onboarding_nearby),
                contentDescription = null,
                modifier = Modifier.size(AppSpacing.ExtraExtraLarge),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(AppSpacing.Medium))
            Text(
                text = title,
                modifier = Modifier.align(Alignment.Start),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(AppSpacing.ExtraSmall))
            Text(
                text = message,
                modifier = Modifier.align(Alignment.Start),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(AppSpacing.Large))
            Button(onClick = onPrimaryAction) {
                Text(primaryLabel)
            }
            Spacer(Modifier.height(AppSpacing.Medium))
            Text(
                text = stringResource(Res.string.or_enter_location_manually),
                modifier = Modifier.align(Alignment.Start),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(AppSpacing.Small))
            ManualLocationField(
                value = manualLocationQuery,
                onValueChange = onManualLocationChange,
                onSearch = onSearchManualLocation,
                focusManager = focusManager,
            )
        }
    }
}

@Composable
private fun ManualLocationField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    focusManager: FocusManager,
) {
    fun submit() {
        if (value.isNotBlank()) {
            focusManager.clearFocus()
            onSearch()
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(stringResource(Res.string.city_or_zip_code)) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        singleLine = true,
        shape = AppControlShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(AppSpacing.Small))
    TextButton(
        onClick = ::submit,
        enabled = value.isNotBlank(),
    ) {
        Text(stringResource(Res.string.search_this_area))
    }
}

@Composable
private fun SearchErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(AppSpacing.Large),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.unable_to_load_shops),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(AppSpacing.Small))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(AppSpacing.Large))
        Button(onClick = onRetry) { Text(stringResource(Res.string.try_again)) }
    }
}

@Composable
private fun NearbyShopList(
    shops: List<YelpShop>,
    onShopSelected: (YelpShop) -> Unit,
    bottomContentPadding: Dp,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = AppSpacing.Small,
            bottom = AppSpacing.Small + bottomContentPadding,
        ),
    ) {
        itemsIndexed(shops, key = { _, shop -> shop.id }) { index, shop ->
            val shape = when {
                shops.size == 1 -> AppCardShape
                index == 0 -> RoundedCornerShape(topStart = AppSpacing.Large, topEnd = AppSpacing.Large)
                index == shops.lastIndex -> RoundedCornerShape(bottomStart = AppSpacing.Large, bottomEnd = AppSpacing.Large)
                else -> RectangleShape
            }
            val restaurantStyle = shop.displayRestaurantStyle()
            val phoneNumber = shop.displayPhoneNumber()
            val address = listOf(shop.location.address1, shop.location.city, shop.location.state)
                .filter(String::isNotBlank)
                .joinToString()

            Surface(
                onClick = { onShopSelected(shop) },
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(AppSpacing.Medium),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Medium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(shop.imageUrl),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(AppSizes.RestaurantCardImage)
                                .clip(RoundedCornerShape(AppSpacing.Medium)),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.ExtraSmall)) {
                            Text(
                                text = shop.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (restaurantStyle.isNotBlank()) {
                                Text(restaurantStyle, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                text = "★ ${shop.displayRating()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (address.isNotBlank()) {
                                Text(
                                    text = address,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (phoneNumber.isNotBlank()) {
                                Text(
                                    text = phoneNumber,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (index != shops.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(start = AppSpacing.Medium))
                    }
                }
            }
        }
    }
}
