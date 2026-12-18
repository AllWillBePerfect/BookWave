package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookCollection
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    val collections: Flow<AppResult<List<BookCollection>, LibraryError>>
    fun observeBooks(collectionId: String): Flow<AppResult<List<Book>, LibraryError>>
    fun observeCollectionIds(bookId: String): Flow<AppResult<Set<String>, LibraryError>>

    suspend fun create(name: String): AppResult<String, LibraryError>
    suspend fun rename(collectionId: String, name: String): AppResult<Unit, LibraryError>
    suspend fun delete(collectionId: String): AppResult<Unit, LibraryError>
    suspend fun setMembership(collectionId: String, bookId: String, included: Boolean): AppResult<Unit, LibraryError>
}
