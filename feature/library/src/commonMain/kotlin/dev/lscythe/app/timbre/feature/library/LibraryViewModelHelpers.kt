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
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.EffectChannel
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal fun toggleGenreKey(
    expandedGenresState: MutableStateFlow<Set<String>?>,
    currentDefault: Set<String>,
    genreKey: String,
) {
    expandedGenresState.update { existing ->
        val base = existing ?: currentDefault
        if (genreKey in base) base - genreKey else base + genreKey
    }
}

internal fun resetFilterConfigForTab(
    current: LibraryFilterConfig,
    tab: LibraryTab,
): LibraryFilterConfig =
    when (tab) {
        LibraryTab.PLAYLISTS ->
            current.copy(
                playlistSortOrder = PlaylistSortOrder.BY_GENRE,
                playlistMadeByFilter = PlaylistMadeByFilter.ALL,
            )

        LibraryTab.ARTISTS ->
            current.copy(
                artistSortOrder = ArtistSortOrder.MOST_PLAYED,
                artistSourceFilter = LibrarySourceFilter.ALL,
            )

        LibraryTab.ALBUMS ->
            current.copy(
                albumSortOrder = AlbumSortOrder.ADDED,
                albumSourceFilter = LibrarySourceFilter.ALL,
                isAlbumsDownloadedOnly = false,
            )

        LibraryTab.ALL,
        LibraryTab.TRACKS ->
            current.copy(
                songSortOrder = SongSortOrder.ADDED,
                songSourceFilter = LibrarySourceFilter.ALL,
                isSongsDownloadedOnly = false,
            )
    }

internal fun Track.matchesSourceFilter(
    filter: LibrarySourceFilter,
    localSourceId: SourceId,
): Boolean =
    when (filter) {
        LibrarySourceFilter.ALL -> true
        LibrarySourceFilter.PHONE -> sources.any { it.sourceId == localSourceId }
        LibrarySourceFilter.JELLYFIN ->
            sources.any { it.sourceId.value.contains("jellyfin", ignoreCase = true) }
        LibrarySourceFilter.NAVIDROME ->
            sources.any { source ->
                val id = source.sourceId.value
                id.contains("navidrome", ignoreCase = true) ||
                    id.contains("subsonic", ignoreCase = true)
            }
    }

internal fun launchPlaylistCreation(
    scope: CoroutineScope,
    dispatchers: AppDispatchers,
    libraryRepository: LibraryRepository,
    effectChannel: EffectChannel<LibraryEffect>,
    action: LibraryCatalogAction.CreatePlaylist,
) {
    scope.launch(dispatchers.default) {
        libraryRepository
            .createPlaylist(
                name = action.name,
                primaryGenre = action.primaryGenre,
                subgenre = action.subgenre,
                description = action.description,
                artworkUri = action.artworkUri,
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
                                action.name,
                            ),
                        ),
                    )
                },
            )
    }
}

internal fun playRecentTrack(
    tracks: List<Track>,
    trackId: TrackId,
    playbackController: PlaybackController,
) {
    val index = tracks.indexOfFirst { track -> track.id == trackId }
    if (index >= 0) {
        playbackController.playQueue(
            tracks = tracks,
            startIndex = index,
            origin = PlaybackOrigin.LibrarySongs,
        )
    }
}

internal fun selectFilteredSongsTab(
    filter: LibraryFilter,
    activeFilterState: MutableStateFlow<LibraryFilter>,
    stateStore: StateStore,
) {
    activeFilterState.value = filter
    stateStore.setState(LibraryTabKey, LibraryTab.TRACKS.name)
}

internal fun playAlbumTracks(
    allTracks: List<Track>,
    album: AlbumUi,
    playbackController: PlaybackController,
) {
    val albumTracks =
        allTracks
            .filter { track -> track.albumId == album.id }
            .sortedWith(
                compareBy<Track> { track -> track.discNumber ?: 0 }
                    .thenBy { track -> track.trackNumber ?: Int.MAX_VALUE }
                    .thenBy { track -> track.title.lowercase() },
            )
    if (albumTracks.isEmpty()) return
    playbackController.playQueue(
        tracks = albumTracks,
        startIndex = 0,
        origin = PlaybackOrigin.Album(albumId = album.id, title = album.title),
    )
}
