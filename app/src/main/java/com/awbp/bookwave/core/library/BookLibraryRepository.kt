package com.awbp.bookwave.core.library

import android.net.Uri
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookDetails
import com.awbp.bookwave.core.model.PdfMetadata
import java.io.File
import kotlinx.coroutines.flow.Flow

interface BookLibraryRepository {
    val books: Flow<AppResult<List<Book>, LibraryError>>

    fun observeDetails(bookId: String): Flow<AppResult<BookDetails?, LibraryError>>
    suspend fun getCover(bookId: String): File?
    suspend fun toggleFavorite(bookId: String): AppResult<Unit, LibraryError>
    suspend fun fillMissingMetadata(): AppResult<Unit, LibraryError>
    suspend fun markOpened(bookId: String): AppResult<Unit, LibraryError>
    suspend fun getPdfUri(bookId: String): AppResult<Uri, LibraryError>
    suspend fun lastPageIndex(bookId: String): AppResult<Int, LibraryError>
    suspend fun savePageIndex(bookId: String, pageIndex: Int): AppResult<Unit, LibraryError>
    suspend fun deletePdf(bookId: String): AppResult<Unit, LibraryError>
    suspend fun importPdf(uri: Uri, preparePdf: (File) -> PdfMetadata?): AppResult<Unit, LibraryError>
}
