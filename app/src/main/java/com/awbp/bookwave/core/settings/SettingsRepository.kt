package com.awbp.bookwave.core.settings

import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ThemeMode
import com.awbp.bookwave.core.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val userSettings: Flow<UserSettings>
    val readerSettings: Flow<ReaderSettings>

    suspend fun updateReaderSettings(
        transform: (ReaderSettings) -> ReaderSettings,
    ): AppResult<Unit, SettingsError>

    suspend fun setThemeMode(mode: ThemeMode): AppResult<Unit, SettingsError>
    suspend fun setUseDocumentCovers(enabled: Boolean): AppResult<Unit, SettingsError>
    suspend fun setBookSortOrder(order: BookSortOrder): AppResult<Unit, SettingsError>
    suspend fun toggleShelfLayout(): AppResult<Unit, SettingsError>
    suspend fun toggleOledMode(): AppResult<Unit, SettingsError>
    suspend fun toggleDynamicColor(): AppResult<Unit, SettingsError>
}

enum class SettingsError {
    WRITE_FAILED,
}
