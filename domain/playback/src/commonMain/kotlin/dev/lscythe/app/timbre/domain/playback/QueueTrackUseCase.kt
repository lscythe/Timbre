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

import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.TrackLookup

enum class QueuePosition {
    NEXT,
    LAST,
}

data class QueuedTrack(val title: String, val hasStartedPlayback: Boolean)

class QueueTrackUseCase(
    private val trackLookup: TrackLookup,
    private val playbackController: PlaybackController,
) {
    suspend operator fun invoke(trackId: TrackId, position: QueuePosition): QueuedTrack? {
        val track =
            trackLookup.findTracksByIds(listOf(trackId)).getOrNull()?.firstOrNull() ?: return null
        val isQueueIdle = playbackController.state.value.currentTrack == null
        when (position) {
            QueuePosition.NEXT -> playbackController.enqueuePlayNext(listOf(track))
            QueuePosition.LAST -> playbackController.addTracksToQueue(listOf(track))
        }
        return QueuedTrack(title = track.title, hasStartedPlayback = isQueueIdle)
    }
}
