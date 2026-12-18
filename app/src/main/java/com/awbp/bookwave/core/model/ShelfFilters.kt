package com.awbp.bookwave.core.model

import java.io.Serializable

data class ShelfFilters(
    val fileType: FileType? = null,
    val readingStatus: ReadingStatus? = null,
    val favoritesOnly: Boolean = false,
) : Serializable
