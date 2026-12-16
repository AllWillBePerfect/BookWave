package com.awbp.bookwave.domain.library

import android.net.Uri
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.PdfMetadataReader
import com.awbp.bookwave.core.library.EpubEngine
import javax.inject.Inject

class ImportBookUseCase @Inject constructor(
    private val repository: BookLibraryRepository,
    private val epub: EpubEngine,
) {
    suspend operator fun invoke(uri: Uri) = repository.importBook(uri) { file ->
        if (file.extension == "epub") epub.metadata(file)
        else PdfMetadataReader.read(file, createCover = true)
    }
}
