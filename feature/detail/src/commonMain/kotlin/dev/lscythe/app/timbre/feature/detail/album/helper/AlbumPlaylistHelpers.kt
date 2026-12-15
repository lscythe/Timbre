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

package dev.lscythe.app.timbre.feature.detail.album.helper

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_album_message_added_to_playlist
import dev.lscythe.app.timbre.core.i18n.detail_album_message_added_to_playlists
import dev.lscythe.app.timbre.core.i18n.detail_message_created_quoted
import dev.lscythe.app.timbre.core.i18n.detail_message_unable_to_save_playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal fun launchAddTracksToPlaylists(
    scope: CoroutineScope,
    playlistRepository: PlaylistRepository,
    playlistIds: List<PlaylistId>,
    trackIds: List<TrackId>,
    onMessage: (UiText) -> Unit,
) {
    if (playlistIds.isEmpty() || trackIds.isEmpty()) return
    scope.launch {
        var successCount = 0
        var lastError: String? = null
        playlistIds.forEach { playlistId ->
            playlistRepository
                .addTracksToPlaylist(playlistId = playlistId, trackIds = trackIds)
                .fold(
                    ifLeft = { error -> lastError = error.message },
                    ifRight = { successCount += 1 },
                )
        }
        val message =
            when {
                successCount > 1 ->
                    UiText.Plural(
                        res = I18nRes.plurals.detail_album_message_added_to_playlists,
                        quantity = successCount,
                        successCount,
                    )
                successCount == 1 ->
                    UiText.Resource(I18nRes.string.detail_album_message_added_to_playlist)
                else ->
                    lastError?.let(UiText::Dynamic)
                        ?: UiText.Resource(I18nRes.string.detail_message_unable_to_save_playlist)
            }
        onMessage(message)
    }
}

internal fun launchCreatePlaylistWithTracks(
    scope: CoroutineScope,
    playlistRepository: PlaylistRepository,
    action: AlbumDetailAction.CreatePlaylistWithAlbum,
    trackIds: List<TrackId>,
    onMessage: (UiText) -> Unit,
) {
    scope.launch {
        playlistRepository
            .createPlaylistWithTracks(
                name = action.name,
                trackIds = trackIds,
                description = action.description,
                artworkUri = action.artworkUri,
            )
            .fold(
                ifLeft = { error -> onMessage(UiText.Dynamic(error.message)) },
                ifRight = {
                    onMessage(
                        UiText.Resource(I18nRes.string.detail_message_created_quoted, action.name),
                    )
                },
            )
    }
}
