package com.awbp.bookwave.core.database

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Database(
    entities = [BookEntity::class, BookmarkEntity::class, ListeningEntity::class],
    version = 7,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
    ],
)
abstract class BookWaveDatabase : RoomDatabase() {
    abstract fun listeningDao(): ListeningDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun bookDao(): BookDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): BookWaveDatabase {
        val path = File(context.noBackupFilesDir, "library.db").absolutePath
        return Room.databaseBuilder(context, BookWaveDatabase::class.java, path).build()
    }

    @Provides
    fun bookmarkDao(database: BookWaveDatabase): BookmarkDao = database.bookmarkDao()

    @Provides
    fun bookDao(database: BookWaveDatabase): BookDao = database.bookDao()
}
