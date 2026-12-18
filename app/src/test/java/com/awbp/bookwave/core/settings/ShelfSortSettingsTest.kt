package com.awbp.bookwave.core.settings

import androidx.datastore.core.DataStoreFactory
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.BookSortOrder
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ShelfSortSettingsTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun restoresOrderAfterReopeningOldSettingsFile() = runBlocking {
        val file = folder.newFile("settings.pb")
        file.writeBytes(UserSettings.newBuilder().setIsOledMode(true).build().toByteArray())
        open(file) {
            assertEquals(BookSortOrder.NEWEST_FIRST, userSettings.first().bookSortOrder)
            for (order in BookSortOrder.entries) {
                assertTrue(setBookSortOrder(order) is AppResult.Success)
                assertEquals(order, userSettings.first().bookSortOrder)
            }
        }
        open(file) {
            val restored = userSettings.first()
            assertEquals(BookSortOrder.entries.last(), restored.bookSortOrder)
            assertTrue(restored.isOledMode)
        }
    }

    @Test
    fun coverPreferenceSurvivesReopening() = runBlocking {
        val file = folder.newFile("covers.pb")
        file.writeBytes(UserSettings.newBuilder().setIsOledMode(true).build().toByteArray())
        open(file) {
            assertEquals(false, userSettings.first().useDocumentCovers)
            assertTrue(setUseDocumentCovers(true) is AppResult.Success)
        }
        open(file) {
            assertTrue(userSettings.first().useDocumentCovers)
            assertTrue(setUseDocumentCovers(false) is AppResult.Success)
        }
        open(file) {
            assertEquals(false, userSettings.first().useDocumentCovers)
            assertTrue(userSettings.first().isOledMode)
        }
    }

    @Test
    fun unknownOrderUsesDefault() {
        val proto = UserSettings.newBuilder().setBookSortOrderValue(999).build()
        assertEquals(BookSortOrder.NEWEST_FIRST, proto.asExternalModel().bookSortOrder)
    }

    private suspend fun open(file: File, check: suspend SettingsRepository.() -> Unit) {
        val job = SupervisorJob()
        try {
            val store = DataStoreFactory.create(
                serializer = UserSettingsSerializer,
                scope = CoroutineScope(job + Dispatchers.IO),
                produceFile = { file },
            )
            DefaultSettingsRepository(SettingsLocalDataSource(store)).check()
        } finally {
            job.cancelAndJoin()
        }
    }
}
