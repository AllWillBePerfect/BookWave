package com.awbp.bookwave.domain.library

import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.model.ReadingStatus
import com.awbp.bookwave.core.model.ShelfFilters
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterAndSortBooksUseCaseTest {
    private val select = FilterAndSortBooksUseCase()
    private val dune = Book("b", "Дюна", "Фрэнк Герберт", lastOpenedAt = 30, addedAt = 1)
    private val hedgehog = Book(
        "a", "Ёжик", fileType = FileType.EPUB, isFavorite = true,
        epubProgress = 1.0, addedAt = 1, lastOpenedAt = 20,
    )
    private val atlas = Book("c", "атлас", addedAt = 2)
    private val books = listOf(dune, hedgehog, atlas)

    @Test
    fun matchesAllWordsAcrossAuthorAndTitle() {
        assertEquals(listOf(dune), select(books, "  ГЕРБЕРТ\tдюн "))
        assertEquals(listOf(hedgehog), select(books, "ежик"))
        assertEquals(emptyList<Book>(), select(books, "герберт атлас"))
        assertEquals(listOf(atlas, hedgehog, dune), select(books, "   "))
    }

    @Test
    fun combinesQueryFormatStatusAndFavorite() {
        val filters = ShelfFilters(FileType.EPUB, ReadingStatus.FINISHED, favoritesOnly = true)
        val variants = listOf(
            hedgehog, hedgehog.copy(id = "x", isFavorite = false),
            hedgehog.copy(id = "y", epubProgress = 0.2),
            hedgehog.copy(id = "z", fileType = FileType.PDF, lastPageIndex = 0, pageCount = 1),
        )
        assertEquals(listOf(hedgehog), select(variants, "ёж", filters))
        assertEquals(emptyList<Book>(), select(variants, "луна", filters))
    }

    @Test
    fun ordersDatesWithStableIdsAndUnopenedBooksLast() {
        fun sorted(order: BookSortOrder) = select(books, sortOrder = order)
        assertEquals(listOf(atlas, hedgehog, dune), sorted(BookSortOrder.NEWEST_FIRST))
        assertEquals(listOf(hedgehog, dune, atlas), sorted(BookSortOrder.OLDEST_FIRST))
        assertEquals(listOf(dune, hedgehog, atlas), sorted(BookSortOrder.RECENTLY_OPENED))
        assertEquals(listOf(hedgehog, dune, atlas), sorted(BookSortOrder.LEAST_RECENTLY_OPENED))
    }

    @Test
    fun sortsRussianTitlesInBothDirections() {
        assertEquals(listOf(atlas, dune, hedgehog), select(books, sortOrder = BookSortOrder.TITLE_ASC))
        assertEquals(listOf(hedgehog, dune, atlas), select(books, sortOrder = BookSortOrder.TITLE_DESC))
    }
}
