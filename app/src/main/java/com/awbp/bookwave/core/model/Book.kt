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
)

data class BookDetails(
    val book: Book,
    val description: String?,
    val fileSize: Long,
    val addedAt: Long,
)
