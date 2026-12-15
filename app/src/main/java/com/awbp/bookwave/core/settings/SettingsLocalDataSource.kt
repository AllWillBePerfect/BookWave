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

    suspend fun setThemeMode(mode: UserSettings.ThemeMode) {
        dataStore.updateData { settings ->
            settings.toBuilder().setThemeMode(mode).build()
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
