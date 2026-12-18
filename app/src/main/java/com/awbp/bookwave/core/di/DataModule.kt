package com.awbp.bookwave.core.di

import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.BookmarkRepository
import com.awbp.bookwave.core.library.CollectionRepository
import com.awbp.bookwave.core.library.DefaultBookLibraryRepository
import com.awbp.bookwave.core.library.DefaultBookmarkRepository
import com.awbp.bookwave.core.library.DefaultCollectionRepository
import com.awbp.bookwave.core.settings.DefaultSettingsRepository
import com.awbp.bookwave.core.settings.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds
    @Singleton
    abstract fun bindCollectionRepository(implementation: DefaultCollectionRepository): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindBookLibraryRepository(implementation: DefaultBookLibraryRepository): BookLibraryRepository

    @Binds
    @Singleton
    abstract fun bindBookmarkRepository(implementation: DefaultBookmarkRepository): BookmarkRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(implementation: DefaultSettingsRepository): SettingsRepository
}
