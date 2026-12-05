package com.example.recipe_app_compose.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.example.recipe_app_compose.BuildConfig
import com.example.recipe_app_compose.core.navigation.RecipeNavigationSelection
import com.example.recipe_app_compose.features.categories.data.CuisineTrail
import com.example.recipe_app_compose.features.categories.data.datasources.local.db.buildRandomMealDatabase
import com.example.recipe_app_compose.features.categories.data.datasources.local.db.getRandomMealDatabaseBuilder
import com.example.recipe_app_compose.features.categories.data.datasources.local.db.RandomMealDatabase
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.DatabaseViewModel
import com.example.recipe_app_compose.features.categories.presentation.viewmodel.RecipeViewModel
import com.example.recipe_app_compose.features.location.data.preferences.DataStoreLocationPreferenceStore
import com.example.recipe_app_compose.features.location.data.preferences.locationPreferenceDataStore
import com.example.recipe_app_compose.features.location.data.remote.YelpApiConfiguration
import com.example.recipe_app_compose.features.location.domain.preferences.LocationPreferenceStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

private val Context.cuisineTrailDataStore by preferencesDataStore(name = "cuisine_trail")

/**
 * Provides the Android implementations of the shared dependencies used by the ViewModels.
 *
 * @author Stefan Bayne
 * @since 2026-08-22
 */
val androidAppModule = module {
    single { RecipeNavigationSelection() }
    single {
        buildRandomMealDatabase(getRandomMealDatabaseBuilder(androidContext()))
    }
    single { get<RandomMealDatabase>().randomMealDao() }

    single {
        YelpApiConfiguration(
            apiKey = BuildConfig.YELP_API_KEY,
            baseUrl = BuildConfig.YELP_BASE_URL,
        )
    }
    single<LocationPreferenceStore> {
        DataStoreLocationPreferenceStore(locationPreferenceDataStore(androidContext()))
    }

    single { CuisineTrail(androidContext().cuisineTrailDataStore) }
    viewModel { RecipeViewModel(get(), get()) }
    viewModel { DatabaseViewModel(get()) }
}
