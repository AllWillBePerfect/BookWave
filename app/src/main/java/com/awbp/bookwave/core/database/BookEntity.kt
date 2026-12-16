package com.awbp.bookwave.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "books", indices = [Index("sha256")])
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sha256: String,
    val fileSize: Long,
    val addedAt: Long,
    val lastPageIndex: Int? = null,
    val author: String? = null,
    val description: String? = null,
    val pageCount: Int? = null,
    val lastOpenedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
    @ColumnInfo(defaultValue = "'PDF'") val fileType: String = "PDF",
    val epubLocator: String? = null,
    val epubProgress: Double? = null,
)
