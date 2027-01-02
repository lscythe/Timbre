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

package dev.lscythe.app.timbre.data.lyrics

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.data.lyrics.online.LyricsProvider
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class LyricsSources(
    val readOwnLyrics: suspend (uri: String) -> String?,
    val isLocal: (TrackSource) -> Boolean,
    val providers: List<LyricsProvider>,
    val available: Set<LyricsSource>,
)

class LyricsStorage(
    database: TimbreDatabase,
    internal val settingsRepository: TimbreSettingsRepository,
    dispatchers: AppDispatchers,
    clock: Clock = Clock.System,
) {
    internal val store = LyricsStore(database, dispatchers, clock)
    internal val cache = LyricsCache(store)

    internal fun observeSettings(): Flow<LyricsSettings> =
        settingsRepository.settings.map { settings -> settings.lyrics }.distinctUntilChanged()
}
