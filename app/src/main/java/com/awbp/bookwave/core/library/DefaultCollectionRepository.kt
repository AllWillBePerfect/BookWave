package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.database.CollectionDao
import com.awbp.bookwave.core.database.CollectionEntity
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.BookCollection
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

internal class DefaultCollectionRepository @Inject constructor(
    private val dao: CollectionDao,
) : CollectionRepository {
    override val collections = dao.observeCollections().asResult { rows ->
        rows.map { row ->
            val collection = row.collection
            BookCollection(
                id = collection.id,
                name = collection.name,
                createdAt = collection.createdAt,
                updatedAt = collection.updatedAt,
                bookCount = row.bookCount,
                coverBookIds = row.coverIds?.split(',').orEmpty(),
            )
        }
    }

    override fun observeBooks(collectionId: String) = dao.observeBooks(collectionId).asResult { books ->
        books.map { it.asExternalModel() }
    }

    override fun observeCollectionIds(bookId: String) = dao.observeCollectionIds(bookId).asResult { it.toSet() }

    override suspend fun create(name: String): AppResult<String, LibraryError> = performIo {
        val title = name.trim()
        if (title.isEmpty()) return@performIo AppResult.Failure(LibraryError.INVALID_COLLECTION_NAME)
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.insert(CollectionEntity(id, title, now, now))
        AppResult.Success(id)
    }

    override suspend fun rename(collectionId: String, name: String) = performIo {
        val title = name.trim()
        if (title.isEmpty()) return@performIo AppResult.Failure(LibraryError.INVALID_COLLECTION_NAME)
        mutationResult(dao.rename(collectionId, title, System.currentTimeMillis()) > 0)
    }

    override suspend fun delete(collectionId: String) = performIo {
        mutationResult(dao.delete(collectionId) > 0)
    }

    override suspend fun setMembership(collectionId: String, bookId: String, included: Boolean) = performIo {
        mutationResult(dao.setMembership(collectionId, bookId, included, System.currentTimeMillis()))
    }

    private fun mutationResult(found: Boolean): AppResult<Unit, LibraryError> =
        if (found) AppResult.Success(Unit) else AppResult.Failure(LibraryError.NOT_FOUND)

    private fun <T, R> Flow<T>.asResult(transform: (T) -> R): Flow<AppResult<R, LibraryError>> =
        map<T, AppResult<R, LibraryError>> { AppResult.Success(transform(it)) }
            .distinctUntilChanged()
            .catch { emit(AppResult.Failure(it.libraryError())) }
            .flowOn(Dispatchers.IO)
}
