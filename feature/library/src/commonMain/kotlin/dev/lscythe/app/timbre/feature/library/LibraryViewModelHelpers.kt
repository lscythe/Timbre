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

package dev.lscythe.app.timbre.feature.library

import androidx.appstate.statestore.StateStore
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.library_message_playlist_created
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.ui.playlist.PlaylistFormDraft
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJumpKey
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal fun launchPlaylistCreation(
    scope: CoroutineScope,
    dispatchers: AppDispatchers,
    libraryRepository: LibraryRepository,
    effectChannel: EffectChannel<LibraryEffect>,
    draft: PlaylistFormDraft,
) {
    scope.launch(dispatchers.default) {
        libraryRepository
            .createPlaylist(
                name = draft.name,
                primaryGenre = draft.primaryGenre,
                subgenre = draft.subgenre,
                description = draft.description,
                artworkUri = draft.artworkUri,
            )
            .fold(
                ifLeft = { error ->
                    effectChannel.send(LibraryEffect.ShowMessage(UiText.Dynamic(error.message)))
                },
                ifRight = {
                    effectChannel.send(
                        LibraryEffect.ShowMessage(
                            UiText.Resource(
                                I18nRes.string.library_message_playlist_created,
                                draft.name,
                            ),
                        ),
                    )
                },
            )
    }
}

internal fun resolvePlaybackOrigin(stateStore: StateStore): PlaybackOrigin {
    val chip = libraryChipOrNull(stateStore[LibraryChipKey].value)
    val cleanQuery = stateStore[LibrarySearchQueryKey].value.trim()
    return when {
        cleanQuery.isNotEmpty() -> PlaybackOrigin.Search(query = cleanQuery)
        chip == LibraryChip.SONGS -> PlaybackOrigin.LikedSongs
        else -> PlaybackOrigin.LibrarySongs
    }
}

internal fun applyLibraryOriginJump(
    jump: LibraryOriginJump,
    stateStore: StateStore,
    effectChannel: EffectChannel<LibraryEffect>,
) {
    when (jump) {
        LibraryOriginJump.Songs,
        LibraryOriginJump.LikedSongs -> showSongsChip(stateStore)
        is LibraryOriginJump.Album ->
            effectChannel.send(LibraryEffect.OpenAlbum(albumId = jump.albumId))
        is LibraryOriginJump.Artist ->
            effectChannel.send(LibraryEffect.OpenArtist(artistId = jump.artistId))
        is LibraryOriginJump.Search -> showSearch(stateStore, jump.query)
    }
    stateStore[LibraryOriginJumpKey] = null
}

private fun showSearch(stateStore: StateStore, query: String) {
    stateStore[LibraryChipKey] = ""
    stateStore[LibrarySubChipKey] = ""
    stateStore[LibrarySearchQueryKey] = query
    stateStore[LibrarySourceKey] = ""
}

private fun showSongsChip(stateStore: StateStore) {
    stateStore[LibraryChipKey] = LibraryChip.SONGS.name
    stateStore[LibrarySubChipKey] = ""
    stateStore[LibrarySearchQueryKey] = ""
    stateStore[LibrarySourceKey] = ""
}
