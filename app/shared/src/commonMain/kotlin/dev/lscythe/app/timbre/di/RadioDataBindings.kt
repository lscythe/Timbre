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
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.resources.Res
import dev.lscythe.app.timbre.data.radio.DefaultRadioRepository
import dev.lscythe.app.timbre.data.radio.RadioPlaceFiles
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.source.radio.RadioBrowserApiClient
import dev.lscythe.app.timbre.source.radio.RadioBrowserMusicSource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient

@BindingContainer
object RadioDataBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideRadioBrowserApiClient(httpClient: HttpClient): RadioBrowserApiClient =
        RadioBrowserApiClient(httpClient = httpClient)

    @SingleIn(AppScope::class)
    @Provides
    fun provideRadioBrowserMusicSource(
        apiClient: RadioBrowserApiClient,
    ): RadioBrowserMusicSource = RadioBrowserMusicSource(apiClient = apiClient)

    @SingleIn(AppScope::class)
    @Provides
    fun provideRadioRepository(
        apiClient: RadioBrowserApiClient,
        musicSource: RadioBrowserMusicSource,
        settingsRepository: TimbreSettingsRepository,
        dispatchers: AppDispatchers,
    ): RadioRepository =
        DefaultRadioRepository(
            apiClient = apiClient,
            musicSource = musicSource,
            settingsRepository = settingsRepository,
            placeFiles =
                RadioPlaceFiles(
                    places = { Res.readBytes("files/radio_places.tsv").decodeToString() },
                    vaguePoints = {
                        Res.readBytes("files/radio_vague_points.tsv").decodeToString()
                    },
                ),
            dispatchers = dispatchers,
        )
}
