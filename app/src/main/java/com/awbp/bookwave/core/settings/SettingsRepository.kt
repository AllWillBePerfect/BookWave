package com.awbp.bookwave.core.settings

import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.settings.UserSettings.ThemeMode as ProtoThemeMode
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class SettingsRepository @Inject constructor(
    private val localDataSource: SettingsLocalDataSource,
) {
    val themeMode: Flow<ThemeMode> = localDataSource.settings
        .map { settings ->
            when (settings.themeMode) {
                ProtoThemeMode.THEME_MODE_LIGHT -> ThemeMode.LIGHT
                ProtoThemeMode.THEME_MODE_DARK -> ThemeMode.DARK
                ProtoThemeMode.THEME_MODE_SYSTEM, ProtoThemeMode.UNRECOGNIZED -> ThemeMode.SYSTEM
            }
        }
        .catch { exception ->
            if (exception !is IOException) throw exception
            emit(ThemeMode.SYSTEM)
        }

    suspend fun setThemeMode(mode: ThemeMode): AppResult<Unit, SettingsError> {
        val protoMode = when (mode) {
            ThemeMode.SYSTEM -> ProtoThemeMode.THEME_MODE_SYSTEM
            ThemeMode.LIGHT -> ProtoThemeMode.THEME_MODE_LIGHT
            ThemeMode.DARK -> ProtoThemeMode.THEME_MODE_DARK
        }
        return try {
            localDataSource.setThemeMode(protoMode)
            AppResult.Success(Unit)
        } catch (_: IOException) {
            AppResult.Failure(SettingsError.WRITE_FAILED)
        }
    }
}

enum class SettingsError {
    WRITE_FAILED,
}
