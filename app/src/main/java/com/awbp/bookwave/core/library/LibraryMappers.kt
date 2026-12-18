package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.database.BookRow
import com.awbp.bookwave.core.database.BookmarkEntity
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookDetails
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.model.PdfBookmark

internal fun BookRow.asExternalModel() = Book(
    id = id, title = title, author = author, pageCount = pageCount,
    lastPageIndex = lastPageIndex, lastOpenedAt = lastOpenedAt, isFavorite = isFavorite,
    fileType = FileType.valueOf(fileType), epubProgress = epubProgress, addedAt = addedAt,
)

internal fun BookEntity.asDetails() = BookDetails(
    book = Book(
        id = id, title = title, author = author, pageCount = pageCount,
        lastPageIndex = lastPageIndex, lastOpenedAt = lastOpenedAt, isFavorite = isFavorite,
        fileType = FileType.valueOf(fileType), epubProgress = epubProgress, addedAt = addedAt,
    ),
    description = description,
    fileSize = fileSize,
)

private const val PDF_PREFIX = "pdf:"

internal fun pdfLocation(page: Int) = "$PDF_PREFIX$page"

internal fun BookmarkEntity.asPdfBookmark(): PdfBookmark? {
    if (!location.startsWith(PDF_PREFIX)) return null
    val page = location.removePrefix(PDF_PREFIX).toIntOrNull() ?: return null
    return if (page >= 0) PdfBookmark(page, note) else null
}
