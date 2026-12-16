package com.awbp.bookwave.screens.epubreader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.awbp.bookwave.Route
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.BookmarkRepository
import com.awbp.bookwave.core.library.EpubEngine
import com.awbp.bookwave.core.model.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

sealed interface EpubReaderUiState {
    data object Loading : EpubReaderUiState
    data object Unavailable : EpubReaderUiState
    data class Ready(val publication: Publication, val bookId: String) : EpubReaderUiState
}

@HiltViewModel
class EpubReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookLibraryRepository,
    private val bookmarks: BookmarkRepository,
    engine: EpubEngine,
) : ViewModel() {
    private val bookId = savedStateHandle.toRoute<Route.EpubReader>().bookId
    private val writes = Mutex()
    private val _uiState = MutableStateFlow<EpubReaderUiState>(EpubReaderUiState.Loading)
    val uiState = _uiState.asStateFlow()
    var locator: Locator? = null
        private set

    val bookmarkState = bookmarks.observeEpubBookmarks(bookId).map { result ->
        when (result) {
            is AppResult.Failure -> EpubBookmarkState(failed = true)
            is AppResult.Success -> {
                val items = result.value.mapNotNull { json ->
                    parseLocator(json)?.let { EpubBookmark(json, it) }
                }.sortedBy { it.locator.locations.totalProgression }
                EpubBookmarkState(items, failed = items.size != result.value.size)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EpubBookmarkState(loading = true))

    private val _bookmarkWriteFailed = MutableStateFlow(false)
    val bookmarkWriteFailed = _bookmarkWriteFailed.asStateFlow()

    fun addBookmark() {
        val current = locator ?: return
        viewModelScope.launch {
            _bookmarkWriteFailed.value =
                bookmarks.addEpubBookmark(bookId, current.toJSON().toString()) is AppResult.Failure
        }
    }

    fun removeBookmark(item: EpubBookmark) {
        viewModelScope.launch {
            _bookmarkWriteFailed.value =
                bookmarks.removeEpubBookmark(bookId, item.json) is AppResult.Failure
        }
    }

    init {
        viewModelScope.launch {
            val source = (repository.epubSource(bookId) as? AppResult.Success)?.value
            var opened: Publication? = null
            try {
                try {
                    withContext(Dispatchers.IO) {
                        opened = source?.let { engine.open(it.file) }
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    _uiState.value = EpubReaderUiState.Unavailable
                    return@launch
                }
                val publication = opened
                if (publication == null) {
                    _uiState.value = EpubReaderUiState.Unavailable
                    return@launch
                }
                locator = source?.locator?.let(::parseLocator)
                _uiState.value = EpubReaderUiState.Ready(publication, bookId)
                opened = null
                repository.markOpened(bookId)
            } finally {
                opened?.close()
            }
        }
    }

    fun onLocationChanged(location: Locator) {
        if (location == locator) return
        locator = location
        viewModelScope.launch {
            withContext(NonCancellable) {
                writes.withLock {
                    if (locator == location) {
                        repository.saveEpubPosition(
                            bookId, location.toJSON().toString(), location.locations.totalProgression,
                        )
                    }
                }
            }
        }
    }

    private fun parseLocator(json: String) =
        runCatching { Locator.fromJSON(JSONObject(json)) }.getOrNull()

    override fun onCleared() {
        (_uiState.value as? EpubReaderUiState.Ready)?.publication?.close()
    }
}
