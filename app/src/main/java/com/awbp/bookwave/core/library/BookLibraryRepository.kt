package com.awbp.bookwave.core.library

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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

    val books: Flow<Result<List<LocalBook>>> = revision.map {
        withContext(Dispatchers.IO) {
            try {
                Result.success(localDataSource.listBooks())
            } catch (exception: IOException) {
                Result.failure(exception)
            }
        }
    }

    suspend fun importPdf(uri: Uri) = withContext(Dispatchers.IO) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
            throw IOException("Unable to read the selected document URI.")
        }

        val fileName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
            } ?: "PDF"

        localDataSource.importPdf(fileName) {
            resolver.openInputStream(uri)
                ?: throw IOException("Unable to open the selected document.")
        }
        revision.update { it + 1 }
    }
}
