package com.awbp.bookwave.core.library

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BookLibraryLocalDataSourceTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun rejectedPdfIsRemovedAndAcceptedPdfAppearsOnShelf() = runBlocking {
        val directory = temporaryFolder.newFolder()
        val source = BookLibraryLocalDataSource(directory)
        val payload = "example".toByteArray()

        val rejected = source.importPdf("Rejected.pdf", canOpenPdf = { false }) {
            payload.inputStream()
        }

        assertFalse(rejected)
        assertTrue(directory.listFiles().orEmpty().isEmpty())

        val accepted = source.importPdf(
            "Accepted.pdf",
            canOpenPdf = { stagedFile -> stagedFile.readBytes().contentEquals(payload) },
        ) {
            payload.inputStream()
        }

        assertTrue(accepted)
        assertEquals(listOf("Accepted"), source.listBooks().map { it.title })
    }
}
