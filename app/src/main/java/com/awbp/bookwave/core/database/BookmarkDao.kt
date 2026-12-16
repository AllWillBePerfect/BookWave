package com.awbp.bookwave.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId")
    fun observe(bookId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(bookmark: BookmarkEntity)

    @Query("UPDATE bookmarks SET note = :note WHERE bookId = :bookId AND location = :location")
    suspend fun updateNote(bookId: String, location: String, note: String)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId AND location = :location")
    suspend fun remove(bookId: String, location: String)
}
