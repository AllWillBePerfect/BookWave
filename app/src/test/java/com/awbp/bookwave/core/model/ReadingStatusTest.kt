package com.awbp.bookwave.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingStatusTest {
    @Test
    fun pdfUsesZeroBasedPageAndRequiresKnownPageCountToFinish() {
        val pdf = Book("1", "Дюна", pageCount = 3)
        assertEquals(ReadingStatus.NOT_STARTED, pdf.readingStatus)
        assertEquals(ReadingStatus.READING, pdf.copy(lastPageIndex = 0).readingStatus)
        assertEquals(ReadingStatus.READING, pdf.copy(lastPageIndex = 1).readingStatus)
        assertEquals(ReadingStatus.FINISHED, pdf.copy(lastPageIndex = 2).readingStatus)
        assertEquals(ReadingStatus.READING, pdf.copy(lastPageIndex = 2, pageCount = null).readingStatus)
    }

    @Test
    fun epubUsesProgressEvenWhenPageCountIsUnknown() {
        val epub = Book("2", "Море", fileType = FileType.EPUB)
        assertEquals(ReadingStatus.NOT_STARTED, epub.readingStatus)
        assertEquals(ReadingStatus.READING, epub.copy(lastOpenedAt = 1).readingStatus)
        assertEquals(ReadingStatus.READING, epub.copy(epubProgress = 0.99).readingStatus)
        assertEquals(ReadingStatus.FINISHED, epub.copy(epubProgress = 1.0).readingStatus)
    }
}
