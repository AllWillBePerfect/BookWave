package com.awbp.bookwave.core.library

import android.database.sqlite.SQLiteException
import com.awbp.bookwave.core.model.AppResult
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun <T> performIo(
    block: suspend () -> AppResult<T, LibraryError>,
): AppResult<T, LibraryError> =
    withContext(Dispatchers.IO) {
        try {
            block()
        } catch (error: Exception) {
            AppResult.Failure(error.libraryError())
        }
    }

internal fun Throwable.libraryError(): LibraryError = when (this) {
    is IOException, is SQLiteException -> LibraryError.IO
    is SecurityException -> LibraryError.ACCESS_DENIED
    else -> throw this
}
