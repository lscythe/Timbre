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

import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.feature.detail.detailEntryProviderInstaller
import dev.lscythe.app.timbre.feature.home.homeEntryProviderInstaller
import dev.lscythe.app.timbre.feature.library.libraryEntryProviderInstaller
import dev.lscythe.app.timbre.feature.player.NowPlayingRoute
import dev.lscythe.app.timbre.feature.player.playerEntryProviderInstaller
import dev.lscythe.app.timbre.feature.radio.radioEntryProviderInstaller
import dev.lscythe.app.timbre.feature.search.searchEntryProviderInstaller
import dev.lscythe.app.timbre.feature.settings.settingsEntryProviderInstaller
import dev.lscythe.app.timbre.source.local.LocalMusicSource
import dev.lscythe.app.timbre.source.radio.RadioBrowserMusicSource
import dev.lscythe.app.timbre.ui.corePlaceholderEntries
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@BindingContainer
object FeatureBindings {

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
    fun provideRadioMusicSource(radioMusicSource: RadioBrowserMusicSource): MusicSource =
        radioMusicSource

    @Provides
    @IntoSet
    fun provideCorePlaceholderEntries(): EntryProviderInstaller = corePlaceholderEntries()

    @Provides
    @IntoSet
    fun provideDetailEntries(): EntryProviderInstaller = detailEntryProviderInstaller()

    @Provides
    @IntoSet
    fun provideHomeEntries(): EntryProviderInstaller = homeEntryProviderInstaller()

    @Provides
    @IntoSet
    fun provideLibraryEntries(): EntryProviderInstaller = libraryEntryProviderInstaller()

    @Provides
    @IntoSet
    fun providePlayerEntries(): EntryProviderInstaller = playerEntryProviderInstaller()

    @Provides
    @IntoSet
    fun provideRadioEntries(): EntryProviderInstaller = radioEntryProviderInstaller { navigator ->
        navigator.navigate(NowPlayingRoute)
    }

    @Provides
    @IntoSet
    fun provideSearchEntries(): EntryProviderInstaller = searchEntryProviderInstaller()

    @Provides
    @IntoSet
    fun provideSettingsEntries(): EntryProviderInstaller = settingsEntryProviderInstaller()
}
