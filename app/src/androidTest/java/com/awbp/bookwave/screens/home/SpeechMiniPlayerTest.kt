package com.awbp.bookwave.screens.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.tts.SpeechBook
import com.awbp.bookwave.core.tts.SpeechMode
import com.awbp.bookwave.core.tts.SpeechState
import com.awbp.bookwave.core.tts.Voice
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SpeechMiniPlayerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun opensCurrentBookAndControlsPlayback() {
        val book = Book("epub", "Море", fileType = FileType.EPUB)
        var opened: Book? = null
        var state by mutableStateOf<SpeechState?>(SpeechState(
            mode = SpeechMode.Preparing,
            active = Voice.irina,
            book = SpeechBook.Epub(book.id, "Файл", null),
        ))
        compose.setContent {
            PreviewTheme {
                state.miniPlayer(book)?.let { player ->
                    SpeechMiniPlayer(
                        state = player,
                        cover = null,
                        onOpenBook = { opened = it },
                        onToggle = {
                            state = state?.copy(mode = if (player.mode == SpeechMode.Paused)
                                SpeechMode.Playing else SpeechMode.Paused)
                        },
                        onStop = { state = null },
                    )
                }
            }
        }
        compose.onNodeWithText("Подготовка · Ирина").assertIsDisplayed()
        compose.runOnIdle { state = state?.copy(mode = SpeechMode.Playing) }
        compose.onNodeWithText("Море").performClick()
        compose.runOnIdle { assertEquals(book, opened) }
        compose.onNodeWithContentDescription("Приостановить чтение").performClick()
        compose.onNodeWithText("Пауза · Ирина").assertIsDisplayed()
        compose.onNodeWithContentDescription("Продолжить чтение").performClick()
        compose.onNodeWithText("Читает Ирина").assertIsDisplayed()
        compose.onNodeWithContentDescription("Остановить чтение").performClick()
        compose.onNodeWithText("Море").assertDoesNotExist()
    }
}