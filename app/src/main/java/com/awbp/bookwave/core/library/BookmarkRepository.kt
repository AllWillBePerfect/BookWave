package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.PdfBookmark
import kotlinx.coroutines.flow.Flow

interface BookmarkRepository {
    fun observeBookmarks(bookId: String): Flow<AppResult<List<PdfBookmark>, LibraryError>>
    suspend fun addBookmark(bookId: String, page: Int): AppResult<Unit, LibraryError>
    suspend fun removeBookmark(bookId: String, page: Int): AppResult<Unit, LibraryError>
    suspend fun updateBookmarkNote(bookId: String, page: Int, note: String): AppResult<Unit, LibraryError>
}
