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

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.lyrics.LyricsRepository
import dev.lscythe.app.timbre.domain.lyrics.LyricsResult
import dev.lscythe.app.timbre.domain.lyrics.LyricsSettingsRepository
import dev.lscythe.app.timbre.domain.lyrics.TrackLyrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private const val RADIO_ID_PREFIX = "radio:"

private val Track.isRadio
    get() = id.value.startsWith(RADIO_ID_PREFIX)

class DefaultLyricsRepository(
    private val sources: LyricsSources,
    private val storage: LyricsStorage,
    scope: CoroutineScope,
) : LyricsRepository, LyricsSettingsRepository by StoredLyricsSettings(storage, sources.available) {
    private val lookup = LyricsLookup(sources, storage, scope)

    override fun observeLyrics(track: Track): Flow<TrackLyrics> {
        if (track.isRadio) return flowOf(TrackLyrics())
        return flow {
            val cached = storage.cache.track(track.id)
            val walks =
                combine(
                        storage.observeSettings(),
                        storage.store.choice(track.id),
                        cached.results,
                    ) { _, choice, results ->
                        choice to results
                    }
                    .map { [choice, results] ->
                        val settings = storage.observeSettings().first()
                        val walk = walkSources(settings, sources.available, choice, results)
                        walk.pending.forEach { source -> lookup.request(track, cached, source) }
                        checkSavedCopy(track, cached, settings)
                        walk.lyrics
                    }
            emitAll(walks.distinctUntilChanged())
        }
    }

    override suspend fun lookUpEverySource(track: Track) {
        if (track.isRadio) return
        val cached = storage.cache.track(track.id)
        val settings = storage.observeSettings().first()
        val targets = settings.orderedSources(sources.available).filter(settings::isUsable)
        targets.forEach { source -> lookup.request(track, cached, source) }
        checkSavedCopy(track, cached, settings)
        val _ =
            cached.results.first { results ->
                targets.none { source -> results[source] == LyricsResult.Loading }
            }
    }

    override suspend fun retry(track: Track) {
        storage.cache.track(track.id).results.update { results ->
            results.filterValues { result ->
                result !is LyricsResult.Failed && result != LyricsResult.NotFound
            }
        }
    }

    override suspend fun chooseSource(
        trackId: TrackId,
        source: LyricsSource,
    ): Either<AppError, Unit> = stored { storage.store.chooseSource(trackId, source) }

    override suspend fun setOffset(trackId: TrackId, offsetMs: Long): Either<AppError, Unit> =
        stored {
            storage.store.setOffset(trackId, offsetMs)
        }

    private suspend fun checkSavedCopy(
        track: Track,
        cached: CachedTrack,
        settings: LyricsSettings,
    ) {
        val isAllowed =
            LyricsSource.UNISON in sources.available && settings.isUsable(LyricsSource.UNISON)
        if (isAllowed) lookup.checkSavedUnison(track, cached)
    }
}
