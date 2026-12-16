package com.awbp.bookwave.core.model

data class BookMetadata(
    val pageCount: Int?,
    val title: String? = null,
    val author: String? = null,
    val description: String? = null,
)
