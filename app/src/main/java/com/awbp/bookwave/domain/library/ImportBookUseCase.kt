package com.awbp.bookwave.domain.library

import android.net.Uri
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.PdfMetadataReader
import javax.inject.Inject

class ImportBookUseCase @Inject constructor(
    private val repository: BookLibraryRepository,
) {
    suspend operator fun invoke(uri: Uri) = repository.importPdf(uri) { file ->
        PdfMetadataReader.read(file, createCover = true)
    }
}
