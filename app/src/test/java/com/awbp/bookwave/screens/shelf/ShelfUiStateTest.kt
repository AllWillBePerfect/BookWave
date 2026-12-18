package com.awbp.bookwave.screens.shelf

import com.awbp.bookwave.core.library.LibraryError
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.ShelfFilters
import com.awbp.bookwave.domain.library.FilterAndSortBooksUseCase
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfUiStateTest {
    @Test
    fun emptySearchResultsKeepContinueReadingAndDifferFromEmptyLibrary() {
        val book = Book("1", "Дюна", lastOpenedAt = 30)
        val library = ShelfUiState.Success(books = listOf(book), lastOpenedBook = book)
        fun search(state: ShelfUiState.Success) = state.withResults(
            FilterAndSortBooksUseCase(), "Море", ShelfFilters(), BookSortOrder.NEWEST_FIRST,
        )

        val results = search(library)
        assertTrue(results.books.isEmpty())
        assertTrue(results.hasNoMatches)
        assertEquals(book, results.lastOpenedBook)
        assertFalse(search(ShelfUiState.Success()).hasNoMatches)
    }

    @Test
    fun keepsLastSuccessfulLibraryOnErrorAndClearsItOnEmptyResult() = runBlocking {
        val recent = Book("1", "Дюна", lastOpenedAt = 30)
        val books = listOf(Book("2", "Море", addedAt = 40), recent, Book("3", "Лес", lastOpenedAt = 10))
        val states = flowOf(
            AppResult.Success(books),
            AppResult.Failure(LibraryError.IO),
            AppResult.Success(emptyList<Book>()),
        ).shelfStates().toList()

        assertEquals(ShelfUiState.Loading, states.first())
        val ready = ShelfUiState.Success(books = books, lastOpenedBook = recent)
        assertEquals(ready, states[1])
        assertEquals(ready.copy(hasLoadError = true), states[2])
        assertEquals(ShelfUiState.Success(), states.last())
    }

    @Test
    fun firstLoadFailureDoesNotCreateAnEmptyGrid() = runBlocking {
        val states = flowOf(AppResult.Failure(LibraryError.IO)).shelfStates().toList()
        assertEquals(listOf(ShelfUiState.Loading, ShelfUiState.Error(LibraryError.IO)), states)
    }

    @Test
    fun unopenedBooksDoNotCreateContinueReadingSection() = runBlocking {
        val states = flowOf(AppResult.Success(listOf(Book("1", "Дюна", addedAt = 5))))
            .shelfStates().toList()
        assertNull((states.last() as ShelfUiState.Success).lastOpenedBook)
    }
}
