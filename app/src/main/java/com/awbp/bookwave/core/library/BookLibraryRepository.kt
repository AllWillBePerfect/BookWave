package com.awbp.bookwave.core.library

import android.net.Uri
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookDetails
import com.awbp.bookwave.core.model.BookMetadata
import java.io.File
import kotlinx.coroutines.flow.Flow

data class EpubSource(val file: File, val locator: String?)

interface BookLibraryRepository {
    suspend fun epubSource(bookId: String): AppResult<EpubSource, LibraryError>
    suspend fun saveEpubPosition(bookId: String, locator: String, progress: Double?): AppResult<Unit, LibraryError>
    val books: Flow<AppResult<List<Book>, LibraryError>>

    fun observeDetails(bookId: String): Flow<AppResult<BookDetails?, LibraryError>>
    suspend fun getCover(bookId: String): File?
    suspend fun toggleFavorite(bookId: String): AppResult<Unit, LibraryError>
    suspend fun fillMissingMetadata(): AppResult<Unit, LibraryError>
    suspend fun markOpened(bookId: String): AppResult<Unit, LibraryError>
    suspend fun getBookUri(bookId: String): AppResult<Uri, LibraryError>
    suspend fun lastPageIndex(bookId: String): AppResult<Int, LibraryError>
    suspend fun savePageIndex(bookId: String, pageIndex: Int): AppResult<Unit, LibraryError>
    suspend fun deleteBook(bookId: String): AppResult<Unit, LibraryError>
    suspend fun importBook(uri: Uri, prepareBook: suspend (File) -> BookMetadata?): AppResult<Unit, LibraryError>
}
