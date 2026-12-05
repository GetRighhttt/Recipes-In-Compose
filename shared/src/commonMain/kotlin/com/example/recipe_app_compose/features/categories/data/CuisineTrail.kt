package com.example.recipe_app_compose.features.categories.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** Stores one stamp per country, independent of recipe saves. */
class CuisineTrail(private val dataStore: DataStore<Preferences>) {
    val countries: Flow<List<String>> = dataStore.data.map(::stamps)

    suspend fun stamp(country: String) {
        val name = country.trim()
        if (name.isEmpty()) return
        dataStore.edit { preferences ->
            val collected = stamps(preferences)
            if (name !in collected) preferences[STAMP_ORDER] = Json.encodeToString(collected + name)
        }
    }

    private fun stamps(preferences: Preferences): List<String> =
        preferences[STAMP_ORDER]?.let { Json.decodeFromString<List<String>>(it) }
            ?: preferences[COUNTRIES].orEmpty().sorted()

    companion object {
        const val STAMPS_PER_ROUND = 6
        private val STAMP_ORDER = stringPreferencesKey("country_stamp_order")
        private val COUNTRIES = stringSetPreferencesKey("explored_countries")
    }
}
