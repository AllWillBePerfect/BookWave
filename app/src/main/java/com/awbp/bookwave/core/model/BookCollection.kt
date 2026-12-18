package com.awbp.bookwave.core.model

data class BookCollection(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val bookCount: Int,
    val coverBookIds: List<String> = emptyList(),
)
