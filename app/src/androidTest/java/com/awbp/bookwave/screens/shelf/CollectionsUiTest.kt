package com.awbp.bookwave.screens.shelf

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.awbp.bookwave.R
import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.database.BookWaveDatabase
import com.awbp.bookwave.core.designsystem.theme.BookWaveTheme
import com.awbp.bookwave.core.library.DefaultCollectionRepository
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.screens.shelf.widget.CollectionBottomSheet
import com.awbp.bookwave.screens.shelf.widget.CollectionStrip
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CollectionsUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun createSelectViewAndRemoveBook() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, BookWaveDatabase::class.java).build()
        val library = listOf(Book("1", "Atlas"), Book("2", "Dune"))
        var opened: String? = null
        try {
            runBlocking {
                library.forEach { db.bookDao().insert(BookEntity(it.id, it.title, it.id, 100, 1)) }
            }
            compose.setContent {
                BookWaveTheme {
                    val vm = viewModel<CollectionsViewModel> { CollectionsViewModel(DefaultCollectionRepository(db.collectionDao())) }
                    val state by vm.uiState.collectAsState()
                    CollectionStrip(state, vm::onAction, library)
                    CollectionBottomSheet(state, library, vm::onAction, { opened = it }, { null })
                }
            }
            fun button(id: Int) = compose.onNodeWithText(context.getString(id))
            fun awaitNode(matcher: SemanticsMatcher) {
                compose.waitUntil(10_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
            }
            button(R.string.collection_create).performClick()
            val submit = hasText(context.getString(R.string.collection_create)) and hasAnyAncestor(isDialog())
            compose.onNode(submit).assertIsNotEnabled()
            compose.onNode(hasSetTextAction()).performTextInput("Travel")
            compose.onNode(submit).performClick()
            val atlas = hasText("Atlas") and isToggleable()
            awaitNode(atlas)
            compose.onNode(atlas).performClick()
            awaitNode(atlas and isOn())
            button(R.string.collection_done).performClick()
            compose.onAllNodesWithText("Atlas").onFirst().performClick()
            compose.runOnIdle { assertEquals("1", opened) }
            compose.onNodeWithText("Dune").assertDoesNotExist()
            fun menu() = compose.onNodeWithContentDescription(context.getString(R.string.collection_menu)).performClick()
            menu()
            button(R.string.collection_rename).performClick()
            button(R.string.collection_save).assertIsNotEnabled()
            compose.onNode(hasSetTextAction()).performTextReplacement("Road")
            button(R.string.collection_save).performClick()
            awaitNode(hasText("Road") and hasAnyAncestor(isDialog()))
            menu()
            button(R.string.collection_delete).performClick()
            button(R.string.collection_cancel).performClick()
            button(R.string.collection_choose).performClick()
            compose.onNode(atlas).performClick()
            awaitNode(atlas and isOff())
            button(R.string.collection_done).performClick()
            button(R.string.collection_empty).assertIsDisplayed()
            runBlocking {
                assertEquals(2, db.bookDao().ids().size)
                assertEquals(0, db.collectionDao().observeCollections().first().single().bookCount)
            }
            menu()
            button(R.string.collection_delete).performClick()
            button(R.string.collection_confirm_delete).performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithText("Road").fetchSemanticsNodes().isEmpty() }
            runBlocking {
                assertEquals(0, db.collectionDao().observeCollections().first().size)
                assertEquals(2, db.bookDao().ids().size)
            }
        } finally {
            db.close()
        }
    }
}
