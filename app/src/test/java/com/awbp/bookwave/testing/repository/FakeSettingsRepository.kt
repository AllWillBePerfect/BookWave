package com.awbp.bookwave.testing.repository

import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ShelfLayout
import com.awbp.bookwave.core.model.ThemeMode
import com.awbp.bookwave.core.model.UserSettings
import com.awbp.bookwave.core.settings.SettingsError
import com.awbp.bookwave.core.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository(
    initialSettings: UserSettings = UserSettings.default(),
    initialReaderSettings: ReaderSettings = ReaderSettings(),
) : SettingsRepository {
    private val user = MutableStateFlow(initialSettings)
    private val reader = MutableStateFlow(initialReaderSettings)
    override val userSettings = user.asStateFlow()
    override val readerSettings = reader.asStateFlow()

    var failWrites = false

    override suspend fun setThemeMode(mode: ThemeMode) = write {
        user.update { it.copy(themeMode = mode) }
    }

    override suspend fun toggleOledMode() = write {
        user.update { it.copy(isOledMode = !it.isOledMode) }
    }

    override suspend fun toggleDynamicColor() = write {
        user.update { it.copy(isDynamicColor = !it.isDynamicColor) }
    }

    override suspend fun setUseDocumentCovers(enabled: Boolean) = write {
        user.update { it.copy(useDocumentCovers = enabled) }
    }

    override suspend fun setBookSortOrder(order: BookSortOrder) = write {
        user.update { it.copy(bookSortOrder = order) }
    }

    override suspend fun toggleShelfLayout() = write {
        user.update {
            val layout = if (it.shelfLayout == ShelfLayout.GRID) ShelfLayout.LIST else ShelfLayout.GRID
            it.copy(shelfLayout = layout)
        }
    }

    override suspend fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings) =
        write { reader.update(transform) }

    private fun write(update: () -> Unit): AppResult<Unit, SettingsError> {
        if (failWrites) return AppResult.Failure(SettingsError.WRITE_FAILED)
        update()
        return AppResult.Success(Unit)
    }
}
