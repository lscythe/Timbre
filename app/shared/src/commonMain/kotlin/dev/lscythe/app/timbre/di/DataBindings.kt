/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.di

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.data.library.DefaultLibraryCollectionRepository
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlaylistRepository
import dev.lscythe.app.timbre.data.library.DefaultSavedItemsRepository
import dev.lscythe.app.timbre.data.library.DefaultTrackMergeRepository
import dev.lscythe.app.timbre.data.playback.DefaultPlaybackController
import dev.lscythe.app.timbre.data.playback.DefaultQueueRepository
import dev.lscythe.app.timbre.data.playback.PlaybackStores
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
import dev.lscythe.app.timbre.domain.library.collection.LibraryCollectionRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.playback.QueueRepository
import dev.lscythe.app.timbre.domain.playback.QueueTrackUseCase
import dev.lscythe.app.timbre.domain.playback.StartTrackMixUseCase
import dev.lscythe.app.timbre.domain.playback.TrackPlaybackActions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first

@BindingContainer
object DataBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideLibraryRepository(
        database: TimbreDatabase,
        sourceRegistry: SourceRegistry,
        dispatchers: AppDispatchers,
        appScope: CoroutineScope,
        settingsRepository: TimbreSettingsRepository,
    ): LibraryRepository =
        DefaultLibraryRepository(
            database = database,
            sourceRegistry = sourceRegistry,
            dispatchers = dispatchers,
            sharedCatalogScope = appScope,
            providerOrder = { settingsRepository.settings.first().audioQuality.providerOrder },
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideTrackMergeRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
        settingsRepository: TimbreSettingsRepository,
    ): TrackMergeRepository =
        DefaultTrackMergeRepository(
            database = database,
            dispatchers = dispatchers,
            providerOrder = { settingsRepository.settings.first().audioQuality.providerOrder },
        )

    @SingleIn(AppScope::class)
    @Provides
    fun providePlaylistRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
    ): PlaylistRepository =
        DefaultPlaylistRepository(database = database, dispatchers = dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun provideSavedItemsRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
    ): SavedItemsRepository =
        DefaultSavedItemsRepository(database = database, dispatchers = dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun provideLibraryCollectionRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
    ): LibraryCollectionRepository =
        DefaultLibraryCollectionRepository(database = database, dispatchers = dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun provideQueueRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
    ): QueueRepository = DefaultQueueRepository(database = database, dispatchers = dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun providePlayHistoryRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
    ): PlayHistoryRepository =
        DefaultPlayHistoryRepository(database = database, dispatchers = dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun providePlaybackStores(
        libraryRepository: LibraryRepository,
        queueRepository: QueueRepository,
        playHistoryRepository: PlayHistoryRepository,
    ): PlaybackStores =
        PlaybackStores(
            trackLookup = libraryRepository,
            queueRepository = queueRepository,
            playHistoryStore = playHistoryRepository,
        )

    @SingleIn(AppScope::class)
    @Provides
    fun providePlaybackController(
        platform: PlatformDependencies,
        sourceRegistry: SourceRegistry,
        settingsRepository: TimbreSettingsRepository,
        stores: PlaybackStores,
        appScope: CoroutineScope,
    ): PlaybackController =
        DefaultPlaybackController(
            engine = platform.audioEngine,
            sourceRegistry = sourceRegistry,
            settingsRepository = settingsRepository,
            stores = stores,
            dispatchers = platform.dispatchers,
            scope = appScope,
        )

    @Provides
    fun provideQueueTrackUseCase(
        libraryRepository: LibraryRepository,
        playbackController: PlaybackController,
    ): QueueTrackUseCase = QueueTrackUseCase(libraryRepository, playbackController)

    @Provides
    fun provideStartTrackMixUseCase(
        libraryRepository: LibraryRepository,
        playbackController: PlaybackController,
    ): StartTrackMixUseCase = StartTrackMixUseCase(libraryRepository, playbackController)

    @Provides
    fun provideTrackPlaybackActions(
        queueTrack: QueueTrackUseCase,
        startTrackMix: StartTrackMixUseCase,
    ): TrackPlaybackActions = TrackPlaybackActions(queueTrack, startTrackMix)
}
