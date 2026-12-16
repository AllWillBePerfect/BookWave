package com.awbp.bookwave.core.library

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.awbp.bookwave.core.database.BookDao
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookDetails
import com.awbp.bookwave.core.model.PdfMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

internal class DefaultBookLibraryRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val dao: BookDao,
) : BookLibraryRepository {
    private val coverDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val resolver = context.contentResolver
    private val localDataSource by lazy {
        BookLibraryLocalDataSource(File(context.noBackupFilesDir, "books"), dao)
    }

    override val books: Flow<AppResult<List<Book>, LibraryError>> = dao.observeBooks()
        .onStart { localDataSource.initialize() }
        .map { rows -> rows.map { it.asExternalModel() } }
        .map<List<Book>, AppResult<List<Book>, LibraryError>> { AppResult.Success(it) }
        .catch { error -> emit(AppResult.Failure(error.libraryError())) }
        .flowOn(Dispatchers.IO)

    override fun observeDetails(bookId: String): Flow<AppResult<BookDetails?, LibraryError>> =
        dao.observeBook(bookId)
            .onStart { localDataSource.initialize() }
            .map { it?.asDetails() }
            .map<BookDetails?, AppResult<BookDetails?, LibraryError>> { AppResult.Success(it) }
            .catch { error -> emit(AppResult.Failure(error.libraryError())) }
            .flowOn(Dispatchers.IO)

    override suspend fun toggleFavorite(bookId: String): AppResult<Unit, LibraryError> = performIo {
        dao.toggleFavorite(bookId)
        AppResult.Success(Unit)
    }

    override suspend fun getCover(bookId: String): File? = withContext(coverDispatcher) {
        try {
            PdfCover.getOrCreate(localDataSource.findPdf(bookId))
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    override suspend fun fillMissingMetadata(): AppResult<Unit, LibraryError> = performIo {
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

    override suspend fun markOpened(bookId: String): AppResult<Unit, LibraryError> = performIo {
        dao.markOpened(bookId, System.currentTimeMillis())
        AppResult.Success(Unit)
    }

    override suspend fun getPdfUri(bookId: String): AppResult<Uri, LibraryError> = performIo {
        AppResult.Success(Uri.fromFile(localDataSource.findPdf(bookId)))
    }

    override suspend fun lastPageIndex(bookId: String): AppResult<Int, LibraryError> = performIo {
        AppResult.Success(dao.lastPageIndex(bookId) ?: 0)
    }

    override suspend fun savePageIndex(bookId: String, pageIndex: Int): AppResult<Unit, LibraryError> = performIo {
        dao.savePageIndex(bookId, pageIndex)
        AppResult.Success(Unit)
    }

    override suspend fun deletePdf(bookId: String): AppResult<Unit, LibraryError> = performIo {
        localDataSource.deletePdf(bookId)
        AppResult.Success(Unit)
    }

    override suspend fun importPdf(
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
}
