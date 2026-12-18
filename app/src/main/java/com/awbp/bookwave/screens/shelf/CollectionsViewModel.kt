package com.awbp.bookwave.screens.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.library.CollectionRepository
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookCollection
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CollectionsUiState(
    val collections: List<BookCollection> = emptyList(),
    val loadFailed: Boolean = false,
    val sheet: CollectionSheet? = null,
    val saving: Boolean = false,
    val writeFailed: Boolean = false,
)

enum class CollectionDialog { Rename, Delete }

sealed interface CollectionSheet {
    data object Create : CollectionSheet
    data class Open(
        val id: String,
        val name: String,
        val books: List<Book>? = null,
        val editing: Boolean = false,
        val dialog: CollectionDialog? = null,
        val loadFailed: Boolean = false,
    ) : CollectionSheet
}

sealed interface CollectionAction {
    data object New : CollectionAction
    data class Create(val name: String) : CollectionAction
    data class Open(val collection: BookCollection) : CollectionAction
    data class SetMembership(val bookId: String, val included: Boolean) : CollectionAction
    data class SetDialog(val dialog: CollectionDialog?) : CollectionAction
    data class Rename(val name: String) : CollectionAction
    data object Delete : CollectionAction
    data object ToggleEditing : CollectionAction
    data object Dismiss : CollectionAction
    data object Retry : CollectionAction
}

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val repository: CollectionRepository,
) : ViewModel() {
    private val panel = MutableStateFlow(CollectionsUiState())
    private val retry = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val collections = retry.flatMapLatest { repository.collections }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val members = combine(
        panel.map { (it.sheet as? CollectionSheet.Open)?.id }.distinctUntilChanged(),
        retry,
    ) { id, _ -> id }.flatMapLatest { id ->
        if (id == null) flowOf(null)
        else repository.observeBooks(id).map { id to it }
    }

    val uiState = combine(collections, members, panel) { list, result, state ->
        val sheet = state.sheet
        val current = if (sheet is CollectionSheet.Open && result?.first == sheet.id) {
            when (val books = result.second) {
                is AppResult.Success -> sheet.copy(books = books.value)
                is AppResult.Failure -> sheet.copy(loadFailed = true)
            }
        } else sheet
        state.copy(
            collections = (list as? AppResult.Success)?.value.orEmpty(),
            loadFailed = list is AppResult.Failure,
            sheet = current,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionsUiState())

    fun onAction(action: CollectionAction) {
        if (panel.value.saving) {
            if (action == CollectionAction.Dismiss) panel.update { it.copy(sheet = null) }
            return
        }
        val sheet = panel.value.sheet
        when (action) {
            CollectionAction.New -> show(CollectionSheet.Create)
            CollectionAction.Dismiss -> show(null)
            CollectionAction.Retry -> retry.update { it + 1 }
            is CollectionAction.Open -> show(CollectionSheet.Open(action.collection.id, action.collection.name))
            is CollectionAction.SetDialog -> if (sheet is CollectionSheet.Open) {
                show(sheet.copy(dialog = action.dialog))
            }
            is CollectionAction.Rename -> {
                val name = action.name.trim()
                if (sheet !is CollectionSheet.Open || sheet.dialog != CollectionDialog.Rename || name.isEmpty()) return
                changeCollection(sheet.copy(name = name, dialog = null)) { repository.rename(sheet.id, name) }
            }
            CollectionAction.Delete -> {
                if (sheet !is CollectionSheet.Open || sheet.dialog != CollectionDialog.Delete) return
                changeCollection(null) { repository.delete(sheet.id) }
            }
            CollectionAction.ToggleEditing -> if (sheet is CollectionSheet.Open) {
                show(sheet.copy(editing = !sheet.editing))
            }
            is CollectionAction.Create -> {
                val name = action.name.trim()
                if (sheet != CollectionSheet.Create || name.isEmpty()) return
                panel.update { it.copy(saving = true, writeFailed = false) }
                viewModelScope.launch {
                    when (val result = repository.create(name)) {
                        is AppResult.Success -> show(
                            if (panel.value.sheet == null) null
                            else CollectionSheet.Open(result.value, name, editing = true)
                        )
                        is AppResult.Failure -> panel.update { it.copy(saving = false, writeFailed = true) }
                    }
                }
            }
            is CollectionAction.SetMembership -> {
                if (sheet !is CollectionSheet.Open || !sheet.editing) return
                panel.update { it.copy(saving = true, writeFailed = false) }
                viewModelScope.launch {
                    val result = repository.setMembership(sheet.id, action.bookId, action.included)
                    panel.update { it.copy(saving = false, writeFailed = result is AppResult.Failure) }
                }
            }
        }
    }

    private fun changeCollection(next: CollectionSheet.Open?, write: suspend () -> AppResult<Unit, *>) {
        panel.update { it.copy(saving = true, writeFailed = false) }
        viewModelScope.launch {
            when (write()) {
                is AppResult.Success -> show(if (panel.value.sheet == null) null else next)
                is AppResult.Failure -> panel.update { it.copy(saving = false, writeFailed = true) }
            }
        }
    }

    private fun show(sheet: CollectionSheet?) {
        panel.value = CollectionsUiState(sheet = sheet)
    }
}
