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

import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.data.library.DefaultLocalScanController
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.source.local.LocalAudioChangeSource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map

@BindingContainer
object LocalScanBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideLocalScanController(
        libraryRepository: LibraryRepository,
        settingsRepository: TimbreSettingsRepository,
        appScope: CoroutineScope,
    ): LocalScanController =
        DefaultLocalScanController(
            libraryRepository = libraryRepository,
            settingsRepository = settingsRepository,
            scope = appScope,
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideLocalAudioChangeSource(
        platform: PlatformDependencies,
        settingsRepository: TimbreSettingsRepository,
    ): LocalAudioChangeSource =
        platform.localAudioChangeSourceFactory(
            settingsRepository.settings.map { settings -> settings.localMusicFolders },
        )
}
