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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.player_playlist_save_failed
import dev.lscythe.app.timbre.core.i18n.player_playlist_saved_count
import dev.lscythe.app.timbre.core.i18n.player_playlist_saved_named
import dev.lscythe.app.timbre.core.i18n.player_playlist_saved_single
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
        is PlayerPlaylistAction.SaveCurrentTrackToPlaylists ->
            saveCurrentTrackToPlaylists(
                scope = scope,
                dispatchers = dispatchers,
                playlistRepository = playlistRepository,
                currentTrackId = currentTrackId,
                action = action,
            )

        is PlayerPlaylistAction.CreatePlaylistWithCurrentTrack ->
            createPlaylistWithCurrentTrack(
                scope = scope,
                dispatchers = dispatchers,
                playlistRepository = playlistRepository,
                currentTrackId = currentTrackId,
                action = action,
            )
    }
}

private fun saveCurrentTrackToPlaylists(
    scope: CoroutineScope,
    dispatchers: AppDispatchers,
    playlistRepository: PlaylistRepository,
    currentTrackId: TrackId?,
    action: PlayerPlaylistAction.SaveCurrentTrackToPlaylists,
) {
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
        val message: UiText =
            when {
                savedCount > 1 ->
                    UiText.Plural(
                        I18nRes.plurals.player_playlist_saved_count,
                        savedCount,
                        savedCount,
                    )
                savedCount == 1 -> UiText.Resource(I18nRes.string.player_playlist_saved_single)
                else ->
                    lastError?.let(UiText::Dynamic)
                        ?: UiText.Resource(I18nRes.string.player_playlist_save_failed)
            }
        action.onComplete(message)
    }
}

private fun createPlaylistWithCurrentTrack(
    scope: CoroutineScope,
    dispatchers: AppDispatchers,
    playlistRepository: PlaylistRepository,
    currentTrackId: TrackId?,
    action: PlayerPlaylistAction.CreatePlaylistWithCurrentTrack,
) {
    scope.launch(dispatchers.default) {
        playlistRepository
            .createPlaylistWithTracks(
                name = action.name,
                trackIds = listOfNotNull(currentTrackId),
                description = action.description,
                artworkUri = action.artworkUri,
            )
            .fold(
                ifLeft = { error -> action.onComplete(UiText.Dynamic(error.message)) },
                ifRight = {
                    action.onComplete(
                        UiText.Resource(I18nRes.string.player_playlist_saved_named, action.name),
                    )
                },
            )
    }
}
