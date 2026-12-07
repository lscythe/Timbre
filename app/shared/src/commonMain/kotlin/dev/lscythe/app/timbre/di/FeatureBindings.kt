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

import dev.lscythe.app.timbre.core.audio.PlaybackController
import dev.lscythe.app.timbre.core.audio.PlaybackStores
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.data.LibraryRepository
import dev.lscythe.app.timbre.core.data.PlayHistoryRepository
import dev.lscythe.app.timbre.core.data.QueueRepository
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.feature.library.libraryEntryProviderInstaller
import dev.lscythe.app.timbre.feature.player.playerEntryProviderInstaller
import dev.lscythe.app.timbre.source.local.LocalMusicSource
import dev.lscythe.app.timbre.ui.corePlaceholderEntries
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@BindingContainer
object FeatureBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideLibraryRepository(
        database: TimbreDatabase,
        sourceRegistry: SourceRegistry,
        dispatchers: AppDispatchers,
    ): LibraryRepository =
        LibraryRepository(
            database = database,
            sourceRegistry = sourceRegistry,
            dispatchers = dispatchers,
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideQueueRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
    ): QueueRepository = QueueRepository(database = database, dispatchers = dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun providePlayHistoryRepository(
        database: TimbreDatabase,
        dispatchers: AppDispatchers,
    ): PlayHistoryRepository = PlayHistoryRepository(database = database, dispatchers = dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun providePlaybackStores(
        libraryRepository: LibraryRepository,
        queueRepository: QueueRepository,
        playHistoryRepository: PlayHistoryRepository,
    ): PlaybackStores =
        PlaybackStores(
            trackLookup = libraryRepository,
            queueStore = queueRepository,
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
        PlaybackController(
            engine = platform.audioEngine,
            sourceRegistry = sourceRegistry,
            settingsRepository = settingsRepository,
            stores = stores,
            dispatchers = platform.dispatchers,
            scope = appScope,
        )

    @Provides
    @IntoSet
    fun provideLocalMusicSource(
        platform: PlatformDependencies,
        settingsRepository: TimbreSettingsRepository,
    ): MusicSource =
        LocalMusicSource(
            scanner = platform.localAudioScanner,
            settingsRepository = settingsRepository,
        )

    @Provides
    @IntoSet
    fun provideCorePlaceholderEntries(
        settingsRepository: TimbreSettingsRepository,
        buildCapabilities: BuildCapabilities,
    ): EntryProviderInstaller = corePlaceholderEntries(settingsRepository, buildCapabilities)

    @Provides
    @IntoSet
    fun provideLibraryEntries(): EntryProviderInstaller = libraryEntryProviderInstaller()

    @Provides
    @IntoSet
    fun providePlayerEntries(): EntryProviderInstaller = playerEntryProviderInstaller()
}
