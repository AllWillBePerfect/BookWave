package com.awbp.bookwave.core.settings

import androidx.datastore.core.DataStore
import com.awbp.bookwave.core.model.PageTheme
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ReadingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderSettingsTest {
    private val store = object : DataStore<UserSettings> {
        override val data = MutableStateFlow(UserSettings.newBuilder().setIsOledMode(true).build())

        override suspend fun updateData(transform: suspend (UserSettings) -> UserSettings): UserSettings {
            val next = transform(data.value)
            return UserSettings.parseFrom(next.toByteArray()).also { data.value = it }
        }
    }

    private fun repository() = DefaultSettingsRepository(SettingsLocalDataSource(store))

    @Test
    fun oldSettingsUseSystemDefaults() = runBlocking {
        assertFalse(store.data.value.hasReader())
        assertEquals(ReaderSettings(), repository().readerSettings.first())
    }

    @Test
    fun readingModeAndSpacingSurviveReopening() = runBlocking {
        val repo = repository()
        assertEquals(8, repo.readerSettings.first().pageSpacingDp)
        ReadingMode.entries.forEach { mode ->
            repo.updateReaderSettings { it.copy(readingMode = mode, pageSpacingDp = 0) }
            val saved = repository().readerSettings.first()
            assertEquals(mode, saved.readingMode)
            assertEquals(0, saved.pageSpacingDp)
        }
        repo.updateReaderSettings { it.copy(pageSpacingDp = 100) }
        assertEquals(32, repository().readerSettings.first().pageSpacingDp)
    }

    @Test
    fun readerChangesRoundTripWithoutChangingAppTheme() = runBlocking {
        val repo = repository()
        repo.updateReaderSettings { it.copy(brightness = 0.4f, keepScreenOn = true, startFullscreen = true) }
        PageTheme.entries.forEach { theme ->
            repo.updateReaderSettings { it.copy(theme = theme) }
            assertEquals(ReaderSettings(theme, 0.4f, true, true), repository().readerSettings.first())
        }
        repo.updateReaderSettings { it.copy(brightness = null) }
        assertFalse(store.data.value.reader.hasBrightness())
        assertTrue(store.data.value.isOledMode)
    }
}
