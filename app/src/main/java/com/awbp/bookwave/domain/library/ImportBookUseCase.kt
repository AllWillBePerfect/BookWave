package com.awbp.bookwave.domain.library

import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.awbp.bookwave.core.library.BookLibraryRepository
import java.io.File
import java.io.IOException
import javax.inject.Inject

class ImportBookUseCase @Inject constructor(
    private val repository: BookLibraryRepository,
) {
    suspend operator fun invoke(uri: Uri) = repository.importPdf(uri, ::canOpenPdf)

    private fun canOpenPdf(file: File): Boolean {
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            val renderer = try {
                PdfRenderer(descriptor)
            } catch (_: IOException) {
                return false
            } catch (_: SecurityException) {
                return false
            }
            renderer.use { it.pageCount > 0 }
        }
    }
}
