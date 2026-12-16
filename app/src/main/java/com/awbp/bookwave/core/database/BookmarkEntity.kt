package com.awbp.bookwave.core.database

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "bookmarks",
    primaryKeys = ["bookId", "location"],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class BookmarkEntity(
    val bookId: String,
    // Format-prefixed location, e.g. pdf:41 or epub:<locator>.
    val location: String,
    val note: String = "",
)
