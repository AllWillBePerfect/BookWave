package com.awbp.bookwave.screens.search

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.theme.BookWaveTheme
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.model.ShelfFilters
import com.awbp.bookwave.domain.library.FilterAndSortBooksUseCase
import com.awbp.bookwave.screens.shelf.ShelfContent
import com.awbp.bookwave.screens.shelf.ShelfUiState
import org.junit.Rule
import org.junit.Test

class SearchNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun searchFiltersResultsAndReturnsToUnfilteredShelf() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val books = listOf(Book("1", "Dune"), Book("2", "Solaris", fileType = FileType.EPUB))
        val select = FilterAndSortBooksUseCase()
        compose.setContent {
            BookWaveTheme {
                var searching by remember { mutableStateOf(false) }
                var query by remember { mutableStateOf("") }
                var filters by remember { mutableStateOf(ShelfFilters()) }
                if (!searching) {
                    ShelfContent(ShelfUiState.Success(books = books), onSearch = { searching = true })
                } else {
                    SearchScreen(
                        state = SearchUiState.Success(select(books, query, filters), false),
                        query = query,
                        filters = filters,
                        favoriteFailed = false,
                        onBack = { searching = false },
                        onBookClick = {},
                        onAction = {
                            when (it) {
                                is SearchUiAction.SetQuery -> query = it.text
                                is SearchUiAction.SetFilters -> filters = it.filters
                                else -> error("Unexpected action: $it")
                            }
                        },
                        loadCover = { null },
                    )
                }
            }
        }
        val search = context.getString(R.string.search_books)
        compose.onNodeWithText(search).performClick()
        compose.onNode(hasSetTextAction()).assertIsFocused().performTextInput("Dune")
        compose.onNodeWithText("Solaris").assertDoesNotExist()
        compose.onNode(hasText("EPUB") and isSelectable()).performClick()
        compose.onNodeWithText(context.getString(R.string.shelf_no_matches)).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.shelf_clear)).performClick()
        compose.onAllNodesWithText("Solaris").onFirst().assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.search_back)).performClick()
        compose.onNodeWithText(search).assertIsDisplayed()
        compose.onAllNodesWithText("Dune").onFirst().assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }
}
