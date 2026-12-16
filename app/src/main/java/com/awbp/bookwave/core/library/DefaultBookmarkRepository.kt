package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.database.BookmarkDao
import com.awbp.bookwave.core.database.BookmarkEntity
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.PdfBookmark
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

private const val EPUB_PREFIX = "epub:"

internal class DefaultBookmarkRepository @Inject constructor(
    private val bookmarks: BookmarkDao,
) : BookmarkRepository {
    override fun observeEpubBookmarks(bookId: String): Flow<AppResult<List<String>, LibraryError>> =
        bookmarks.observe(bookId)
            .map<List<BookmarkEntity>, AppResult<List<String>, LibraryError>> { rows ->
                AppResult.Success(rows.mapNotNull {
                    it.location.takeIf { key -> key.startsWith(EPUB_PREFIX) }?.removePrefix(EPUB_PREFIX)
                })
            }
            .catch { error -> emit(AppResult.Failure(error.libraryError())) }
            .flowOn(Dispatchers.IO)

    override suspend fun addEpubBookmark(bookId: String, locator: String) = performIo {
        bookmarks.add(BookmarkEntity(bookId, EPUB_PREFIX + locator))
        AppResult.Success(Unit)
    }

    override suspend fun removeEpubBookmark(bookId: String, locator: String) = performIo {
        bookmarks.remove(bookId, EPUB_PREFIX + locator)
        AppResult.Success(Unit)
    }

    override fun observeBookmarks(bookId: String): Flow<AppResult<List<PdfBookmark>, LibraryError>> =
        bookmarks.observe(bookId)
            .map<List<BookmarkEntity>, AppResult<List<PdfBookmark>, LibraryError>> { rows ->
                val pages = rows.mapNotNull { it.asPdfBookmark() }
                AppResult.Success(pages.sortedBy { it.page })
            }
            .catch { error -> emit(AppResult.Failure(error.libraryError())) }
            .flowOn(Dispatchers.IO)

    override suspend fun addBookmark(bookId: String, page: Int): AppResult<Unit, LibraryError> = performIo {
        bookmarks.add(BookmarkEntity(bookId, pdfLocation(page)))
        AppResult.Success(Unit)
    }

    override suspend fun removeBookmark(bookId: String, page: Int): AppResult<Unit, LibraryError> = performIo {
        bookmarks.remove(bookId, pdfLocation(page))
        AppResult.Success(Unit)
    }

    override suspend fun updateBookmarkNote(bookId: String, page: Int, note: String): AppResult<Unit, LibraryError> = performIo {
        bookmarks.updateNote(bookId, pdfLocation(page), note.trim())
        AppResult.Success(Unit)
    }
}
