package com.example.recipe_app_compose.core.onboarding

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

private const val ONBOARDING_DATA_STORE_NAME = "onboarding_preferences"
private val Context.onboardingDataStore by preferencesDataStore(
    name = ONBOARDING_DATA_STORE_NAME,
)

/**
 * Uses the Android onboarding DataStore with the shared completion-store contract.
 *
 * @author Stefan Bayne
 * @since 2026-08-21
 */
class OnboardingPreferences(context: Context) : OnboardingCompletionStore by
    DataStoreOnboardingCompletionStore(context.applicationContext.onboardingDataStore)
