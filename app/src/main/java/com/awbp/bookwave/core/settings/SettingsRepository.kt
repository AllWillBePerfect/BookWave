package com.awbp.bookwave.core.settings

import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.UserSettings
import com.awbp.bookwave.core.settings.UserSettings.ShelfLayout as ProtoShelfLayout
import com.awbp.bookwave.core.settings.UserSettings.ThemeMode as ProtoThemeMode
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class SettingsRepository @Inject constructor(
    private val localDataSource: SettingsLocalDataSource,
) {
    val userSettings: Flow<UserSettings> = localDataSource.settings
        .map { settings ->
            val mode = when (settings.themeMode) {
                ProtoThemeMode.THEME_MODE_LIGHT -> ThemeMode.LIGHT
                ProtoThemeMode.THEME_MODE_DARK -> ThemeMode.DARK
                ProtoThemeMode.THEME_MODE_SYSTEM, ProtoThemeMode.UNRECOGNIZED -> ThemeMode.SYSTEM
            }
            UserSettings(
                themeMode = mode,
                isOledMode = settings.isOledMode,
                isDynamicColor = settings.dynamicColorEnabled,
                shelfLayout = when (settings.shelfLayout) {
                    ProtoShelfLayout.SHELF_LAYOUT_LIST -> ShelfLayout.LIST
                    ProtoShelfLayout.SHELF_LAYOUT_GRID, ProtoShelfLayout.UNRECOGNIZED -> ShelfLayout.GRID
                },
            )
        }
        .catch { exception ->
            if (exception !is IOException) throw exception
            emit(UserSettings.default())
        }

    suspend fun setThemeMode(mode: ThemeMode): AppResult<Unit, SettingsError> {
        val protoMode = when (mode) {
            ThemeMode.SYSTEM -> ProtoThemeMode.THEME_MODE_SYSTEM
            ThemeMode.LIGHT -> ProtoThemeMode.THEME_MODE_LIGHT
            ThemeMode.DARK -> ProtoThemeMode.THEME_MODE_DARK
        }
        return write { localDataSource.setThemeMode(protoMode) }
    }

    suspend fun toggleShelfLayout(): AppResult<Unit, SettingsError> =
        write { localDataSource.toggleShelfLayout() }

    suspend fun toggleOledMode(): AppResult<Unit, SettingsError> =
        write { localDataSource.toggleOledMode() }

    suspend fun toggleDynamicColor(): AppResult<Unit, SettingsError> =
        write { localDataSource.toggleDynamicColor() }

    private suspend fun write(update: suspend () -> Unit): AppResult<Unit, SettingsError> {
        return try {
            update()
            AppResult.Success(Unit)
        } catch (_: IOException) {
            AppResult.Failure(SettingsError.WRITE_FAILED)
        }
    }
}

enum class SettingsError {
    WRITE_FAILED,
}
