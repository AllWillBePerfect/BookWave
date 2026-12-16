package com.awbp.bookwave.core.library

data class LocalBook(
    val id: String,
    val title: String,
    val author: String? = null,
    val pageCount: Int? = null,
    val lastPageIndex: Int? = null,
    val lastOpenedAt: Long? = null,
    val isFavorite: Boolean = false,
)

data class BookDetails(
    val book: LocalBook,
    val description: String?,
    val fileSize: Long,
    val addedAt: Long,
)
