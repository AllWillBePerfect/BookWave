package com.awbp.bookwave.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT id, title, author, pageCount, lastPageIndex, lastOpenedAt, isFavorite, fileType, epubProgress, addedAt FROM books ORDER BY addedAt DESC, id")
    fun observeBooks(): Flow<List<BookRow>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun observeBook(id: String): Flow<BookEntity?>

    @Query("UPDATE books SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: String)

    @Query("SELECT id FROM books")
    suspend fun ids(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM books WHERE sha256 = :hash)")
    suspend fun containsHash(hash: String): Boolean

    @Query("SELECT lastPageIndex FROM books WHERE id = :id")
    suspend fun lastPageIndex(id: String): Int?

    @Query("UPDATE books SET lastPageIndex = :pageIndex WHERE id = :id")
    suspend fun savePageIndex(id: String, pageIndex: Int)

    @Query("SELECT id FROM books WHERE pageCount IS NULL AND fileType = 'PDF' ORDER BY addedAt DESC")
    suspend fun missingMetadataIds(): List<String>

    @Query("""
        UPDATE books SET title = COALESCE(:title, title), author = :author,
            description = :description, pageCount = :pageCount
        WHERE id = :id AND pageCount IS NULL
    """)
    suspend fun updateMetadata(id: String, title: String?, author: String?, description: String?, pageCount: Int)

    @Query("UPDATE books SET lastOpenedAt = :time, lastPageIndex = CASE WHEN fileType = 'PDF' THEN COALESCE(lastPageIndex, 0) ELSE lastPageIndex END WHERE id = :id")
    suspend fun markOpened(id: String, time: Long)

    @Query("UPDATE books SET epubLocator = :locator, epubProgress = :progress WHERE id = :id AND fileType = 'EPUB'")
    suspend fun saveEpubPosition(id: String, locator: String, progress: Double?)

    @Insert
    suspend fun insert(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun delete(id: String)
}
