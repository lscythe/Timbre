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
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.LocalSourceId
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.data.lyrics.DefaultLyricsRepository
import dev.lscythe.app.timbre.data.lyrics.LyricsSources
import dev.lscythe.app.timbre.data.lyrics.LyricsStorage
import dev.lscythe.app.timbre.data.lyrics.online.createLyricsProviders
import dev.lscythe.app.timbre.domain.lyrics.LyricsRepository
import dev.lscythe.app.timbre.domain.lyrics.LyricsSettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope

@BindingContainer
object LyricsDataBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideLyricsStorage(
        database: TimbreDatabase,
        settingsRepository: TimbreSettingsRepository,
        dispatchers: AppDispatchers,
    ): LyricsStorage = LyricsStorage(database, settingsRepository, dispatchers)

    @SingleIn(AppScope::class)
    @Provides
    fun provideDefaultLyricsRepository(
        platform: PlatformDependencies,
        buildCapabilities: BuildCapabilities,
        httpClient: HttpClient,
        storage: LyricsStorage,
        appScope: CoroutineScope,
    ): DefaultLyricsRepository =
        DefaultLyricsRepository(
            sources =
                LyricsSources(
                    readOwnLyrics = platform.localAudioScanner::readLyrics,
                    isLocal = { source -> source.sourceId == LocalSourceId },
                    providers = createLyricsProviders(httpClient),
                    available =
                        LyricsSource.entries.filterTo(HashSet()) { source ->
                            source != LyricsSource.BETTER_LYRICS || buildCapabilities.isFoss
                        },
                ),
            storage = storage,
            scope = appScope,
        )

    @Provides
    fun provideLyricsRepository(repository: DefaultLyricsRepository): LyricsRepository = repository

    @Provides
    fun provideLyricsSettingsRepository(
        repository: DefaultLyricsRepository,
    ): LyricsSettingsRepository = repository
}
