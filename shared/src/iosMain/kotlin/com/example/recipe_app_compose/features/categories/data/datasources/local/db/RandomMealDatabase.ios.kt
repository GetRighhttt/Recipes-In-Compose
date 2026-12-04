package com.example.recipe_app_compose.features.categories.data.datasources.local.db

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * Opens the Room database in the iOS app's documents directory.
 *
 * @author Stefan Bayne
 * @since 2026-08-22
 */
fun getRandomMealDatabaseBuilder(): RoomDatabase.Builder<RandomMealDatabase> =
    Room.databaseBuilder(
        name = "${documentDirectory()}/randomMeal.db",
    )

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(directory?.path)
}
