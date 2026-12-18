package com.awbp.bookwave.core.library

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.database.BookWaveDatabase
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.FileType
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CollectionRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun migrationPreservesLibraryAndCollectionsSurviveReopening() = runBlocking {
        val name = "collections-${UUID.randomUUID()}.db"
        try {
            // Frozen schema from the exported version 7 JSON.
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sql ->
                sql.execSQL("CREATE TABLE IF NOT EXISTS `books` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `sha256` TEXT NOT NULL, `fileSize` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, `lastPageIndex` INTEGER, `author` TEXT, `description` TEXT, `pageCount` INTEGER, `lastOpenedAt` INTEGER, `isFavorite` INTEGER NOT NULL DEFAULT 0, `fileType` TEXT NOT NULL DEFAULT 'PDF', `epubLocator` TEXT, `epubProgress` REAL, PRIMARY KEY(`id`))")
                sql.execSQL("CREATE INDEX IF NOT EXISTS `index_books_sha256` ON `books` (`sha256`)")
                sql.execSQL("CREATE TABLE IF NOT EXISTS `bookmarks` (`bookId` TEXT NOT NULL, `location` TEXT NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`bookId`, `location`), FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                sql.execSQL("CREATE TABLE IF NOT EXISTS `listening_positions` (`bookId` TEXT NOT NULL, `page` INTEGER, `locator` TEXT, `chunk` INTEGER NOT NULL, PRIMARY KEY(`bookId`), FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                sql.execSQL("INSERT INTO books(id,title,sha256,fileSize,addedAt,lastPageIndex,isFavorite) VALUES('a','Atlas','hash',42,17,5,1)")
                sql.execSQL("INSERT INTO bookmarks VALUES('a','pdf:5','note')")
                sql.execSQL("INSERT INTO listening_positions VALUES('a',5,NULL,2)")
                sql.version = 7
            }
            val id = Room.databaseBuilder(context, BookWaveDatabase::class.java, name).build().useDatabase { db ->
                val repo = DefaultCollectionRepository(db.collectionDao())
                assertTrue(repo.collections.first().success().isEmpty())
                assertEquals(5, db.bookDao().lastPageIndex("a"))
                assertTrue(requireNotNull(db.bookDao().observeBook("a").first()).isFavorite)
                assertEquals("note", db.bookmarkDao().observe("a").first().single().note)
                assertEquals(2, db.listeningDao().observe("a").first()?.chunk)
                val id = repo.create("  Поездки  ").success()
                UUID.fromString(id)
                assertEquals("Поездки", repo.collections.first().success().single().name)
                repo.setMembership(id, "a", true).success()
                repo.rename(id, "Отпуск").success()
                id
            }
            Room.databaseBuilder(context, BookWaveDatabase::class.java, name).build().useDatabase { db ->
                val repo = DefaultCollectionRepository(db.collectionDao())
                val collection = repo.collections.first().success().single()
                assertEquals(id, collection.id)
                assertEquals("Отпуск", collection.name)
                assertEquals(1, collection.bookCount)
                assertEquals("a", repo.observeBooks(id).first().success().single().id)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun membershipIsIndependentAndCascadesOnlyRemoveLinks() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, BookWaveDatabase::class.java).build().useDatabase { db ->
            val repo = DefaultCollectionRepository(db.collectionDao())
            db.bookDao().insert(BookEntity("a", "Atlas", "hash", 42, 17))
            db.bookDao().insert(BookEntity("b", "Dune", "hash2", 54, 18, fileType = "EPUB"))
            assertEquals(AppResult.Failure(LibraryError.INVALID_COLLECTION_NAME), repo.create("  "))
            val first = repo.create("Любимые").success()
            val second = repo.create("Лето").success()
            assertEquals(AppResult.Failure(LibraryError.INVALID_COLLECTION_NAME), repo.rename(first, " "))
            assertEquals(AppResult.Failure(LibraryError.NOT_FOUND), repo.setMembership(first, "missing", true))
            repeat(2) { repo.setMembership(first, "a", true).success() }
            repo.setMembership(second, "a", true).success()
            repo.setMembership(first, "b", true).success()
            assertEquals(setOf(first, second), repo.observeCollectionIds("a").first().success())
            assertEquals(2, repo.collections.first().success().single { it.id == first }.bookCount)
            repo.setMembership(first, "a", false).success()
            assertEquals(FileType.EPUB, repo.observeBooks(first).first().success().single().fileType)
            repo.delete(first).success()
            assertNotNull(db.bookDao().observeBook("b").first())
            assertTrue(repo.observeCollectionIds("b").first().success().isEmpty())
            assertEquals(setOf(second), repo.observeCollectionIds("a").first().success())
            db.bookDao().delete("a")
            assertEquals(0, repo.collections.first().success().single().bookCount)
            assertEquals(AppResult.Failure(LibraryError.NOT_FOUND), repo.delete(first))
        }
    }

    @Test
    fun coversFollowTheFirstFourBooksAndRefreshAfterRemoval() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, BookWaveDatabase::class.java).build().useDatabase { db ->
            val repo = DefaultCollectionRepository(db.collectionDao())
            val id = repo.create("Shelf").success()
            suspend fun covers() = repo.collections.first().success().single().coverBookIds
            assertTrue(covers().isEmpty())
            for (i in 1..5) {
                val key = i.toString()
                db.bookDao().insert(BookEntity(key, "Book $i", key, 100, i.toLong()))
                db.collectionDao().setMembership(id, key, true, i.toLong())
            }
            assertEquals(listOf("5", "4", "3", "2"), covers())
            repo.setMembership(id, "4", false).success()
            assertEquals(listOf("5", "3", "2", "1"), covers())
            assertEquals(repo.observeBooks(id).first().success().map { it.id }, covers())
        }
    }

    private inline fun <T> BookWaveDatabase.useDatabase(block: (BookWaveDatabase) -> T): T =
        try {
            block(this)
        } finally {
            close()
        }

    private fun <T> AppResult<T, LibraryError>.success(): T = when (this) {
        is AppResult.Success -> value
        is AppResult.Failure -> error("Unexpected library failure: $error")
    }
}
