package com.popsta.watchit.di

import com.popsta.watchit.data.repository.AnimeRepositoryImpl
import com.popsta.watchit.data.repository.DownloadRepositoryImpl
import com.popsta.watchit.data.repository.WatchLaterRepositoryImpl
import com.popsta.watchit.data.repository.WatchProgressRepositoryImpl
import com.popsta.watchit.data.repository.CombinedSubtitleRepository
import com.popsta.watchit.domain.repository.SubtitleRepository
import com.popsta.watchit.data.extensions.ExtensionRepositoryImpl
import com.popsta.watchit.domain.repository.AnimeRepository
import com.popsta.watchit.domain.repository.DownloadRepository
import com.popsta.watchit.domain.repository.ExtensionRepository
import com.popsta.watchit.domain.repository.WatchLaterRepository
import com.popsta.watchit.domain.repository.WatchProgressRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAnimeRepository(
        animeRepositoryImpl: AnimeRepositoryImpl
    ): AnimeRepository

    @Binds
    abstract fun bindWatchLaterRepository(
        watchLaterRepositoryImpl: WatchLaterRepositoryImpl
    ): WatchLaterRepository

    @Binds
    abstract fun bindDownloadRepository(
        downloadRepositoryImpl: DownloadRepositoryImpl
    ): DownloadRepository

    @Binds
    abstract fun bindExtensionRepository(
        extensionRepositoryImpl: ExtensionRepositoryImpl
    ): ExtensionRepository

    @Binds
    abstract fun bindWatchProgressRepository(
        watchProgressRepositoryImpl: WatchProgressRepositoryImpl
    ): WatchProgressRepository

    @Binds
    abstract fun bindSubtitleRepository(
        combinedSubtitleRepository: CombinedSubtitleRepository
    ): SubtitleRepository
}
