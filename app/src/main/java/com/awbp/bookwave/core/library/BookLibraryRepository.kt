package com.awbp.bookwave.core.library

import android.content.ContentResolver
import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.provider.OpenableColumns
import com.awbp.bookwave.core.database.BookDao
import com.awbp.bookwave.core.model.AppResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

@Singleton
class BookLibraryRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val dao: BookDao,
) {
    private val coverDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val resolver = context.contentResolver
    private val localDataSource by lazy {
        BookLibraryLocalDataSource(File(context.noBackupFilesDir, "books"), dao)
    }

    val books: Flow<AppResult<List<LocalBook>, LibraryError>> = dao.observeBooks()
        .onStart { localDataSource.initialize() }
        .map<List<LocalBook>, AppResult<List<LocalBook>, LibraryError>> { AppResult.Success(it) }
        .catch { error -> emit(AppResult.Failure(error.libraryError())) }
        .flowOn(Dispatchers.IO)

    fun observeDetails(bookId: String): Flow<AppResult<BookDetails?, LibraryError>> =
        dao.observeBook(bookId)
            .onStart { localDataSource.initialize() }
            .map { row ->
                row?.let {
                    BookDetails(
                        book = LocalBook(
                            id = it.id, title = it.title, author = it.author,
                            pageCount = it.pageCount, lastPageIndex = it.lastPageIndex,
                            lastOpenedAt = it.lastOpenedAt, isFavorite = it.isFavorite,
                        ),
                        description = it.description,
                        fileSize = it.fileSize,
                        addedAt = it.addedAt,
                    )
                }
            }
            .map<BookDetails?, AppResult<BookDetails?, LibraryError>> { AppResult.Success(it) }
            .catch { error -> emit(AppResult.Failure(error.libraryError())) }
            .flowOn(Dispatchers.IO)

    suspend fun toggleFavorite(bookId: String): AppResult<Unit, LibraryError> = performIo {
        dao.toggleFavorite(bookId)
        AppResult.Success(Unit)
    }

    suspend fun getCover(bookId: String): File? = withContext(coverDispatcher) {
        try {
            PdfCover.getOrCreate(localDataSource.findPdf(bookId))
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    suspend fun fillMissingMetadata(): AppResult<Unit, LibraryError> = performIo {
        localDataSource.initialize()
        for (id in dao.missingMetadataIds()) {
            val file = try {
                localDataSource.findPdf(id)
            } catch (_: IOException) {
                continue
            }
            val metadata = PdfMetadataReader.read(file) ?: continue
            dao.updateMetadata(id, metadata.title, metadata.author, metadata.description, metadata.pageCount)
        }
        AppResult.Success(Unit)
    }

    suspend fun markOpened(bookId: String): AppResult<Unit, LibraryError> = performIo {
        dao.markOpened(bookId, System.currentTimeMillis())
        AppResult.Success(Unit)
    }

    suspend fun getPdfUri(bookId: String): AppResult<Uri, LibraryError> = performIo {
        AppResult.Success(Uri.fromFile(localDataSource.findPdf(bookId)))
    }

    suspend fun lastPageIndex(bookId: String): AppResult<Int, LibraryError> = performIo {
        AppResult.Success(dao.lastPageIndex(bookId) ?: 0)
    }

    suspend fun savePageIndex(bookId: String, pageIndex: Int): AppResult<Unit, LibraryError> = performIo {
        dao.savePageIndex(bookId, pageIndex)
        AppResult.Success(Unit)
    }

    suspend fun deletePdf(bookId: String): AppResult<Unit, LibraryError> = performIo {
        localDataSource.deletePdf(bookId)
        AppResult.Success(Unit)
    }

    suspend fun importPdf(
        uri: Uri,
        preparePdf: (File) -> PdfMetadata?,
    ): AppResult<Unit, LibraryError> = performIo {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
            throw IOException("Unable to read the selected document URI.")
        }

        val fileName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
            } ?: "PDF"

        localDataSource.importPdf(fileName, preparePdf) {
            resolver.openInputStream(uri)
                ?: throw IOException("Unable to open the selected document.")
        }
    }

    private suspend fun <T> performIo(
        block: suspend () -> AppResult<T, LibraryError>,
    ): AppResult<T, LibraryError> =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (error: Exception) {
                AppResult.Failure(error.libraryError())
            }
        }

    private fun Throwable.libraryError(): LibraryError = when (this) {
        is IOException, is SQLiteException -> LibraryError.IO
        is SecurityException -> LibraryError.ACCESS_DENIED
        else -> throw this
    }
}
