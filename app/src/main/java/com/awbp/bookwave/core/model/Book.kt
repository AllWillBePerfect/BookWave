package com.awbp.bookwave.core.model

data class Book(
    val id: String,
    val title: String,
    val author: String? = null,
    val pageCount: Int? = null,
    val lastPageIndex: Int? = null,
    val lastOpenedAt: Long? = null,
    val isFavorite: Boolean = false,
    val fileType: FileType = FileType.PDF,
    val epubProgress: Double? = null,
    val addedAt: Long = 0L,
) {
    val readingStatus: ReadingStatus
        get() = when (fileType) {
            FileType.PDF -> when {
                lastPageIndex != null && pageCount != null && pageCount > 0 &&
                    lastPageIndex >= pageCount - 1 -> ReadingStatus.FINISHED
                lastOpenedAt != null || lastPageIndex != null -> ReadingStatus.READING
                else -> ReadingStatus.NOT_STARTED
            }
            FileType.EPUB -> when {
                epubProgress != null && epubProgress >= 1.0 -> ReadingStatus.FINISHED
                lastOpenedAt != null || epubProgress != null -> ReadingStatus.READING
                else -> ReadingStatus.NOT_STARTED
            }
        }
}

data class BookDetails(
    val book: Book,
    val description: String?,
    val fileSize: Long,
)
