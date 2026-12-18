package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.database.BookDao
import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.database.BookRow
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.BookMetadata
import java.util.UUID
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
        val dao = FakeBookDao()
        val source = BookLibraryLocalDataSource(directory, dao)
        val payload = "example".toByteArray()

        val rejected = source.importBook("Rejected.pdf", prepareBook = { null }) {
            payload.inputStream()
        }

        assertEquals(AppResult.Failure(LibraryError.INVALID_PDF), rejected)
        assertTrue(directory.listFiles().orEmpty().isEmpty())

        val accepted = source.importBook(
            "Accepted.pdf",
            prepareBook = { stagedFile ->
                if (stagedFile.readBytes().contentEquals(payload)) BookMetadata(7) else null
            },
        ) {
            payload.inputStream()
        }

        assertEquals(AppResult.Success(Unit), accepted)
        assertEquals(listOf("Accepted"), dao.rows.values.map { it.title })
        assertEquals(7, dao.rows.values.single().pageCount)
    }

    @Test
    fun legacyBooksKeepIdsAndIdenticalImportsAreRejectedUntilLastCopyIsDeleted() = runBlocking {
        val directory = temporaryFolder.newFolder()
        val ids = List(2) { UUID.randomUUID().toString() }
        ids.forEach { id ->
            val folder = directory.resolve(id)
            folder.mkdir()
            folder.resolve("old.pdf").writeText("abc")
        }
        val dao = FakeBookDao()
        val source = BookLibraryLocalDataSource(directory, dao)
        source.initialize()
        assertEquals(ids.toSet(), dao.rows.keys)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            dao.rows.getValue(ids.first()).sha256)
        source.deleteBook(ids.first())
        val duplicate = source.importBook("renamed.pdf", { error("Duplicate parsed twice") }) { "abc".byteInputStream() }
        assertEquals(AppResult.Failure(LibraryError.DUPLICATE), duplicate)
        assertEquals(listOf(ids.last()), directory.list()!!.toList())
        source.deleteBook(ids.last())
        val result = source.importBook("new.pdf", { BookMetadata(12, "Дюна", "Фрэнк Герберт", "Роман") }) { "abc".byteInputStream() }
        assertEquals(AppResult.Success(Unit), result)
        val book = dao.rows.values.single()
        assertEquals("Дюна", book.title)
        assertEquals("Фрэнк Герберт", book.author)
        assertEquals("Роман", book.description)
        assertEquals("abc", source.findBook(dao.rows.keys.single()).readText())
    }

    private class FakeBookDao : BookDao {
        val rows = mutableMapOf<String, BookEntity>()
        override fun observeBooks() = flowOf(rows.values.map { BookRow(it.id, it.title, it.author, it.pageCount, it.lastPageIndex, it.lastOpenedAt, it.isFavorite, it.addedAt, it.fileType, it.epubProgress) })
        override fun observeBook(id: String) = flowOf(rows[id])
        override suspend fun toggleFavorite(id: String) {
            rows[id]?.let { rows[id] = it.copy(isFavorite = !it.isFavorite) }
        }

        override suspend fun ids() = rows.keys.toList()
        override suspend fun containsHash(hash: String) = rows.values.any { it.sha256 == hash }

        override suspend fun lastPageIndex(id: String) = rows[id]?.lastPageIndex

        override suspend fun saveEpubPosition(id: String, locator: String, progress: Double?) {
            rows[id]?.let { rows[id] = it.copy(epubLocator = locator, epubProgress = progress) }
        }

        override suspend fun savePageIndex(id: String, pageIndex: Int) {
            rows[id]?.let { rows[id] = it.copy(lastPageIndex = pageIndex) }
        }

        override suspend fun missingMetadataIds() = rows.values.filter { it.pageCount == null }.map { it.id }

        override suspend fun updateMetadata(
            id: String, title: String?, author: String?, description: String?, pageCount: Int,
        ) {
            val book = rows[id] ?: return
            if (book.pageCount == null) {
                rows[id] = book.copy(title = title ?: book.title, author = author,
                    description = description, pageCount = pageCount)
            }
        }

        override suspend fun markOpened(id: String, time: Long) {
            rows[id]?.let { rows[id] = it.copy(lastOpenedAt = time, lastPageIndex = it.lastPageIndex ?: 0) }
        }

        override suspend fun insert(book: BookEntity) {
            check(rows.put(book.id, book) == null)
        }

        override suspend fun delete(id: String) {
            rows.remove(id)
        }
    }
}
