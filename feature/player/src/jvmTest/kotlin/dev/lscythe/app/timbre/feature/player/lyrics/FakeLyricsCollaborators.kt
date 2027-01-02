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

package dev.lscythe.app.timbre.feature.player.lyrics

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.lyrics.LyricsRepository
import dev.lscythe.app.timbre.domain.lyrics.LyricsSettingsRepository
import dev.lscythe.app.timbre.domain.lyrics.TrackLyrics
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.onStart

internal class FakeLyricsRepository : LyricsRepository {
    val lyricsByTrack = mutableMapOf<TrackId, MutableStateFlow<TrackLyrics>>()
    val observed = mutableListOf<TrackId>()
    val lookedUpEverySource = mutableListOf<TrackId>()
    val retried = mutableListOf<TrackId>()
    val chosen = mutableListOf<Pair<TrackId, LyricsSource>>()
    val offsets = mutableListOf<Pair<TrackId, Long>>()
    var chooseResult: Either<AppError, Unit> = Unit.right()
    val silentTracks = mutableSetOf<TrackId>()

    fun lyricsFor(trackId: TrackId) =
        lyricsByTrack.getOrPut(trackId) {
            MutableStateFlow(TrackLyrics())
        }

    override fun observeLyrics(track: Track): Flow<TrackLyrics> =
        if (track.id in silentTracks) {
            emptyFlow()
        } else {
            lyricsFor(track.id).onStart { observed += track.id }
        }

    override suspend fun lookUpEverySource(track: Track) {
        lookedUpEverySource += track.id
    }

    override suspend fun retry(track: Track) {
        retried += track.id
    }

    override suspend fun chooseSource(
        trackId: TrackId,
        source: LyricsSource,
    ): Either<AppError, Unit> {
        chosen += trackId to source
        return chooseResult
    }

    override suspend fun setOffset(trackId: TrackId, offsetMs: Long): Either<AppError, Unit> {
        offsets += trackId to offsetMs
        return Unit.right()
    }
}

internal class FakeLyricsSettingsRepository(
    override val availableSources: Set<LyricsSource> = LyricsSource.entries.toSet(),
    settings: LyricsSettings = LyricsSettings(),
) : LyricsSettingsRepository {
    val settings = MutableStateFlow(settings)

    override fun observeSettings(): Flow<LyricsSettings> = settings

    override suspend fun setOnlineLookupEnabled(isEnabled: Boolean): Either<AppError, Unit> {
        settings.value = settings.value.copy(isOnlineLookupEnabled = isEnabled)
        return Unit.right()
    }

    override suspend fun setSourceEnabled(
        source: LyricsSource,
        isEnabled: Boolean,
    ): Either<AppError, Unit> = error("unused")

    override suspend fun setSourceOrder(order: List<LyricsSource>): Either<AppError, Unit> =
        error("unused")

    override fun observeSavedSongCount(): Flow<Int> = emptyFlow()

    override suspend fun clearSavedLyrics(): Either<AppError, Unit> = error("unused")
}

internal class FakePlaybackController : PlaybackController {
    override val state = MutableStateFlow(PlaybackState())
    override val errors: Flow<AppError.Playback> = emptyFlow()
    override val queuePlayRequests = MutableSharedFlow<Unit>()
    override var autoplayProvider: (() -> AutoplayContinuation?)? = null
    val seeks = mutableListOf<Long>()

    override fun seekTo(positionMs: Long) {
        seeks += positionMs
    }

    override fun playQueue(tracks: List<Track>, startIndex: Int, origin: PlaybackOrigin) =
        error("unused")

    override fun skipNext() = Unit

    override fun skipPrevious() = Unit

    override suspend fun restoreSavedQueue() = error("unused")

    override fun play() = Unit

    override fun pause() = Unit

    override fun togglePlayPause() = Unit

    override fun stop() = Unit

    override fun jumpToQueueIndex(index: Int) = error("unused")

    override fun enqueueTracks(tracks: List<Track>, playNext: Boolean) = error("unused")

    override fun playNext(track: Track) = error("unused")

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) = error("unused")

    override fun removeFromQueue(index: Int) = error("unused")

    override fun setRepeatMode(mode: RepeatMode) = error("unused")

    override fun cycleRepeatMode() = error("unused")

    override fun toggleShuffle() = error("unused")
}
