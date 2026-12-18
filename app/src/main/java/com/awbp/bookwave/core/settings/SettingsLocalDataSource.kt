package com.awbp.bookwave.core.settings

import androidx.datastore.core.DataStore
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal val UserSettings.dynamicColorEnabled: Boolean
    get() = !hasIsDynamicColor() || isDynamicColor

class SettingsLocalDataSource @Inject constructor(
    private val dataStore: DataStore<UserSettings>,
) {
    val settings: Flow<UserSettings> = dataStore.data

    suspend fun updateReader(transform: (ReaderPreferences) -> ReaderPreferences) {
        dataStore.updateData { settings ->
            settings.toBuilder().setReader(transform(settings.reader)).build()
        }
    }

    suspend fun setThemeMode(mode: UserSettings.ThemeMode) {
        dataStore.updateData { settings ->
            settings.toBuilder().setThemeMode(mode).build()
        }
    }

    suspend fun setUseDocumentCovers(enabled: Boolean) {
        dataStore.updateData { it.toBuilder().setUseDocumentCovers(enabled).build() }
    }

    suspend fun setBookSortOrder(order: UserSettings.BookSortOrder) {
        dataStore.updateData { it.toBuilder().setBookSortOrder(order).build() }
    }

    suspend fun toggleShelfLayout() {
        dataStore.updateData { settings ->
            val next = when (settings.shelfLayout) {
                UserSettings.ShelfLayout.SHELF_LAYOUT_LIST -> UserSettings.ShelfLayout.SHELF_LAYOUT_GRID
                else -> UserSettings.ShelfLayout.SHELF_LAYOUT_LIST
            }
            settings.toBuilder().setShelfLayout(next).build()
        }
    }

    suspend fun toggleOledMode() {
        dataStore.updateData { settings ->
            settings.toBuilder().setIsOledMode(!settings.isOledMode).build()
        }
    }

    suspend fun toggleDynamicColor() {
        dataStore.updateData { settings ->
            settings.toBuilder().setIsDynamicColor(!settings.dynamicColorEnabled).build()
        }
    }
}
