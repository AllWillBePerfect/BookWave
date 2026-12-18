package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.database.BookRow
import com.awbp.bookwave.core.database.BookmarkEntity
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.model.PdfBookmark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryMappersTest {
    @Test
    fun shelfAndDetailsExposeTheSameBook() {
        val row = BookRow("id", "Дюна", "Фрэнк Герберт", 349, 41, 123L, true, addedAt = 100L)
        val details = BookEntity(
            id = "id", title = "Дюна", author = "Фрэнк Герберт", sha256 = "hash",
            addedAt = 100L, fileSize = 1024L, description = "Роман", pageCount = 349,
            lastPageIndex = 41, lastOpenedAt = 123L, isFavorite = true,
        ).asDetails()

        assertEquals(Book("id", "Дюна", "Фрэнк Герберт", 349, 41, 123L, true, FileType.PDF, addedAt = 100L), row.asExternalModel())
        assertEquals(row.asExternalModel(), details.book)
        assertEquals("Роман", details.description)
        assertEquals(1024L, details.fileSize)
        assertEquals(100L, details.book.addedAt)
    }

    @Test
    fun bookmarkKeepsZeroBasedPageAndNote() {
        assertEquals("pdf:0", pdfLocation(0))
        val row = BookmarkEntity("id", "pdf:0", "Начало")
        assertEquals(PdfBookmark(0, "Начало"), row.asPdfBookmark())
    }

    @Test
    fun ignoresInvalidOrNonPdfLocations() {
        for (location in listOf("epub:12", "pdf:-1", "pdf:", "pdf:abc", "12")) {
            assertNull(BookmarkEntity("id", location).asPdfBookmark())
        }
    }
}
