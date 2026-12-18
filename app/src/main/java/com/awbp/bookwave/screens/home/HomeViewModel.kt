package com.awbp.bookwave.screens.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.tts.SpeechBook
import com.awbp.bookwave.core.tts.SpeechMode
import com.awbp.bookwave.core.tts.SpeechPlayback
import com.awbp.bookwave.core.tts.SpeechState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

enum class HomeTab { Books, Audiobooks }

internal data class MiniPlayerState(
    val bookId: String,
    val title: String,
    val fileType: FileType,
    val voice: String,
    val mode: SpeechMode,
    val book: Book? = null,
)

internal fun SpeechState?.miniPlayer(book: Book?): MiniPlayerState? {
    val source = this?.book ?: return null
    val current = book?.takeIf { it.id == source.id }
    return MiniPlayerState(
        bookId = source.id,
        title = current?.title ?: source.title,
        fileType = if (source is SpeechBook.Epub) FileType.EPUB else FileType.PDF,
        voice = active?.label.orEmpty(),
        mode = mode,
        book = current,
    )
}

sealed interface HomeUiAction {
    data object TogglePlayback : HomeUiAction
    data object StopPlayback : HomeUiAction
    data class SelectTab(val tab: HomeTab) : HomeUiAction
}

@HiltViewModel
class HomeViewModel @Inject internal constructor(
    private val playback: SpeechPlayback,
    private val library: BookLibraryRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val uiState = savedStateHandle.getStateFlow(TAB, HomeTab.Books)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val currentBook = playback.state.map { it?.book?.id }.distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else library.observeDetails(id).map { (it as? AppResult.Success)?.value?.book }
                .onStart { emit(null) }
        }

    internal val miniPlayer = combine(playback.state, currentBook) { state, book ->
        state.miniPlayer(book)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), null)

    internal suspend fun cover(id: String) = library.getCover(id)

    fun onAction(action: HomeUiAction) {
        when (action) {
            HomeUiAction.TogglePlayback -> playback.command(
                if (playback.state.value?.mode == SpeechMode.Paused) SpeechPlayback.RESUME
                else SpeechPlayback.PAUSE
            )
            HomeUiAction.StopPlayback -> playback.command(SpeechPlayback.STOP)
            is HomeUiAction.SelectTab -> savedStateHandle[TAB] = action.tab
        }
    }

    private companion object {
        const val TAB = "selected_tab"
    }
}
