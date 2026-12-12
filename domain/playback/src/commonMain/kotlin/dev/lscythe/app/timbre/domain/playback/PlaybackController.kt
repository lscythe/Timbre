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

package dev.lscythe.app.timbre.domain.playback

import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

data class AutoplayContinuation(
    val tracks: List<Track>,
    val origin: PlaybackOrigin,
)

interface PlaybackQueueEditor {
    fun jumpToQueueIndex(index: Int)

    fun enqueueTracks(tracks: List<Track>, playNext: Boolean = false)

    fun playNext(track: Track)

    fun moveQueueItem(fromIndex: Int, toIndex: Int)

    fun removeFromQueue(index: Int)
}

interface PlaybackModes {
    fun setRepeatMode(mode: RepeatMode)

    fun cycleRepeatMode()

    fun toggleShuffle()
}

interface PlaybackController : PlaybackTransport, PlaybackQueueEditor, PlaybackModes {
    val state: StateFlow<PlaybackState>

    val errors: Flow<AppError.Playback>

    val queuePlayRequests: SharedFlow<Unit>

    var autoplayProvider: (() -> AutoplayContinuation?)?

    fun playQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        origin: PlaybackOrigin = PlaybackOrigin.LibrarySongs,
    )

    fun skipNext()

    fun skipPrevious()

    suspend fun restoreSavedQueue()
}

fun PlaybackController.addToQueue(track: Track) {
    enqueueTracks(listOf(track), playNext = false)
}

fun PlaybackController.addTracksToQueue(tracks: List<Track>) {
    enqueueTracks(tracks, playNext = false)
}

fun PlaybackController.enqueuePlayNext(tracks: List<Track>) {
    enqueueTracks(tracks, playNext = true)
}
