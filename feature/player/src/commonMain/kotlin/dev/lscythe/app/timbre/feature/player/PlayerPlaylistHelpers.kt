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

package dev.lscythe.app.timbre.feature.player

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal fun launchPlayerPlaylistAction(
    scope: CoroutineScope,
    dispatchers: AppDispatchers,
    playlistRepository: PlaylistRepository,
    currentTrackId: TrackId?,
    action: PlayerPlaylistAction,
) {
    when (action) {
        is PlayerPlaylistAction.SaveCurrentTrackToPlaylists -> {
            val trackId = currentTrackId ?: return
            if (action.playlistIds.isEmpty()) return
            scope.launch(dispatchers.default) {
                var savedCount = 0
                var lastError: String? = null
                action.playlistIds.forEach { playlistId ->
                    playlistRepository
                        .addTracksToPlaylist(playlistId = playlistId, trackIds = listOf(trackId))
                        .fold(
                            ifLeft = { error -> lastError = error.message },
                            ifRight = { savedCount += 1 },
                        )
                }
                val message =
                    when {
                        savedCount > 1 -> "Saved to $savedCount playlists"
                        savedCount == 1 -> "Saved to playlist"
                        else -> lastError ?: "Unable to save to playlist"
                    }
                action.onComplete(message)
            }
        }

        is PlayerPlaylistAction.CreatePlaylistWithCurrentTrack -> {
            scope.launch(dispatchers.default) {
                playlistRepository
                    .createPlaylistWithTracks(
                        name = action.name,
                        trackIds = listOfNotNull(currentTrackId),
                        description = action.description,
                        artworkUri = action.artworkUri,
                    )
                    .fold(
                        ifLeft = { error -> action.onComplete(error.message) },
                        ifRight = { action.onComplete("Saved to \"${action.name}\"") },
                    )
            }
        }
    }
}
