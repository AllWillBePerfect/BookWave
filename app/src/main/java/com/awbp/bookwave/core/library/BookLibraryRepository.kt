package com.awbp.bookwave.core.library

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.awbp.bookwave.core.model.AppResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

@Singleton
class BookLibraryRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val resolver = context.contentResolver
    private val localDataSource by lazy {
        BookLibraryLocalDataSource(File(context.noBackupFilesDir, "books"))
    }
    private val revision = MutableStateFlow(0L)

    val books: Flow<AppResult<List<LocalBook>, LibraryError>> = revision.map {
        performIo { AppResult.Success(localDataSource.listBooks()) }
    }

    suspend fun getPdfUri(bookId: String): AppResult<Uri, LibraryError> = performIo {
        AppResult.Success(Uri.fromFile(localDataSource.findPdf(bookId)))
    }

    suspend fun deletePdf(bookId: String): AppResult<Unit, LibraryError> = performIo {
        try {
            localDataSource.deletePdf(bookId)
            AppResult.Success(Unit)
        } finally {
            revision.update { it + 1 }
        }
    }

    suspend fun importPdf(
        uri: Uri,
        canOpenPdf: (File) -> Boolean,
    ): AppResult<Unit, LibraryError> = performIo {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
            throw IOException("Unable to read the selected document URI.")
        }

        val fileName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
            } ?: "PDF"

        val imported = localDataSource.importPdf(fileName, canOpenPdf) {
            resolver.openInputStream(uri)
                ?: throw IOException("Unable to open the selected document.")
        }
        if (!imported) return@performIo AppResult.Failure(LibraryError.INVALID_PDF)

        revision.update { it + 1 }
        AppResult.Success(Unit)
    }

    private suspend fun <T> performIo(
        block: suspend () -> AppResult<T, LibraryError>,
    ): AppResult<T, LibraryError> =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (_: IOException) {
                AppResult.Failure(LibraryError.IO)
            } catch (_: SecurityException) {
                AppResult.Failure(LibraryError.ACCESS_DENIED)
            }
        }
}
