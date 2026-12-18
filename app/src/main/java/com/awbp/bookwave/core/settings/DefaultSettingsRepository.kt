package com.awbp.bookwave.core.settings

import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ThemeMode
import com.awbp.bookwave.core.model.UserSettings
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DefaultSettingsRepository @Inject constructor(
    private val localDataSource: SettingsLocalDataSource,
) : SettingsRepository {
    override val userSettings: Flow<UserSettings> = localDataSource.settings
        .map { it.asExternalModel() }
        .distinctUntilChanged()
        .catch { exception ->
            if (exception !is IOException) throw exception
            emit(UserSettings.default())
        }

    override val readerSettings: Flow<ReaderSettings> = localDataSource.settings
        .map { it.reader.asExternalModel() }
        .distinctUntilChanged()
        .catch { error ->
            if (error !is IOException) throw error
            emit(ReaderSettings())
        }

    override suspend fun updateReaderSettings(
        transform: (ReaderSettings) -> ReaderSettings,
    ): AppResult<Unit, SettingsError> = write {
        localDataSource.updateReader { current ->
            transform(current.asExternalModel()).asProto(current)
        }
    }

    override suspend fun setThemeMode(mode: ThemeMode): AppResult<Unit, SettingsError> =
        write { localDataSource.setThemeMode(mode.asProto()) }

    override suspend fun setUseDocumentCovers(enabled: Boolean): AppResult<Unit, SettingsError> =
        write { localDataSource.setUseDocumentCovers(enabled) }

    override suspend fun setBookSortOrder(order: BookSortOrder): AppResult<Unit, SettingsError> =
        write { localDataSource.setBookSortOrder(order.asProto()) }

    override suspend fun toggleShelfLayout(): AppResult<Unit, SettingsError> =
        write { localDataSource.toggleShelfLayout() }

    override suspend fun toggleOledMode(): AppResult<Unit, SettingsError> =
        write { localDataSource.toggleOledMode() }

    override suspend fun toggleDynamicColor(): AppResult<Unit, SettingsError> =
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
