package com.awbp.bookwave.core.database

data class BookRow(
    val id: String,
    val title: String,
    val author: String?,
    val pageCount: Int?,
    val lastPageIndex: Int?,
    val lastOpenedAt: Long?,
    val isFavorite: Boolean,
    val addedAt: Long,
    val fileType: String = "PDF",
    val epubProgress: Double? = null,
)
