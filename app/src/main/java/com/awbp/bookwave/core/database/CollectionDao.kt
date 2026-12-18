package com.awbp.bookwave.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CollectionDao {
    @Query("""
        SELECT c.*, COUNT(cb.bookId) AS bookCount,
               (SELECT GROUP_CONCAT(bookId) FROM (
                   SELECT bookId FROM collection_books
                   WHERE collectionId = c.id ORDER BY addedAt DESC, bookId LIMIT 4
               )) AS coverIds
        FROM collections c LEFT JOIN collection_books cb ON cb.collectionId = c.id
        GROUP BY c.id ORDER BY c.createdAt DESC, c.id
    """)
    abstract fun observeCollections(): Flow<List<CollectionRow>>

    @Query("SELECT collectionId FROM collection_books WHERE bookId = :bookId ORDER BY collectionId")
    abstract fun observeCollectionIds(bookId: String): Flow<List<String>>

    @Query("""
        SELECT b.id, b.title, b.author, b.pageCount, b.lastPageIndex, b.lastOpenedAt,
               b.isFavorite, b.addedAt, b.fileType, b.epubProgress
        FROM books b JOIN collection_books cb ON b.id = cb.bookId
        WHERE cb.collectionId = :collectionId ORDER BY cb.addedAt DESC, b.id
    """)
    abstract fun observeBooks(collectionId: String): Flow<List<BookRow>>

    @Insert
    abstract suspend fun insert(collection: CollectionEntity)

    @Query("UPDATE collections SET name = :name, updatedAt = :now WHERE id = :id")
    abstract suspend fun rename(id: String, name: String, now: Long): Int

    @Query("DELETE FROM collections WHERE id = :id")
    abstract suspend fun delete(id: String): Int

    @Query("""
        SELECT EXISTS(SELECT 1 FROM collections WHERE id = :collectionId)
           AND EXISTS(SELECT 1 FROM books WHERE id = :bookId)
    """)
    protected abstract suspend fun bothExist(collectionId: String, bookId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun add(link: CollectionBookCrossRef): Long

    @Query("DELETE FROM collection_books WHERE collectionId = :collectionId AND bookId = :bookId")
    protected abstract suspend fun remove(collectionId: String, bookId: String): Int

    @Query("UPDATE collections SET updatedAt = :now WHERE id = :id")
    protected abstract suspend fun touch(id: String, now: Long)

    @Transaction
    open suspend fun setMembership(collectionId: String, bookId: String, included: Boolean, now: Long): Boolean {
        if (!bothExist(collectionId, bookId)) return false
        val changed = if (included) {
            add(CollectionBookCrossRef(collectionId, bookId, now)) != -1L
        } else {
            remove(collectionId, bookId) > 0
        }
        if (changed) touch(collectionId, now)
        return true
    }
}
