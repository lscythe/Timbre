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

package dev.lscythe.app.timbre.feature.detail.library

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_library_message_all_songs_local
import dev.lscythe.app.timbre.core.i18n.detail_library_message_no_songs_to_play
import dev.lscythe.app.timbre.core.i18n.detail_message_downloads_coming_soon
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
import dev.lscythe.app.timbre.feature.detail.library.helper.LibraryCatalogSnapshot
import dev.lscythe.app.timbre.feature.detail.library.helper.buildLibraryCatalogUiState
import dev.lscythe.app.timbre.feature.detail.library.helper.filterAndSortLibrarySongs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val LIBRARY_CATALOG_HISTORY_LIMIT = 500L

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LibraryCatalogViewModel
internal constructor(
    libraryRepository: LibraryRepository,
    playHistoryRepository: PlayHistoryRepository,
    private val playbackController: PlaybackController,
    dispatchers: AppDispatchers,
    localSourceId: SourceId = DetailDefaultLocalSourceId,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val songSortState = MutableStateFlow(LibraryCatalogSongSort.RECENT)
    private val likedOnlyState = MutableStateFlow(false)
    private val songSearchState = MutableStateFlow("")
    private val albumFilterState = MutableStateFlow(DiscographyFilter.ALL)
    private val albumSortState = MutableStateFlow(LibraryCatalogAlbumSort.RECENT)
    private val albumSearchState = MutableStateFlow("")
    private val artistSortState = MutableStateFlow(LibraryCatalogArtistSort.MOST_PLAYED)
    private val artistSearchState = MutableStateFlow("")
    private val visibleSongs = MutableStateFlow<List<Track>>(emptyList())
    private val allTracksCache = MutableStateFlow<List<Track>>(emptyList())
    private val allAlbumsCache = MutableStateFlow<List<Album>>(emptyList())
    private val effectChannel = EffectChannel<LibraryCatalogEffect>()

    val effects: Flow<LibraryCatalogEffect> = effectChannel.effects

    val uiState: State<LibraryCatalogUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatchers = dispatchers,
            initialValue = LibraryCatalogUiState(),
        ) {
            val tracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = emptyList())
            val albums by
                remember(libraryRepository) { libraryRepository.observeAlbums() }
                    .collectAsState(initial = emptyList())
            val artists by
                remember(libraryRepository) { libraryRepository.observeArtists() }
                    .collectAsState(initial = emptyList())
            val playEvents by
                remember(playHistoryRepository) {
                        playHistoryRepository.observeRecentPlayEvents(
                            limit = LIBRARY_CATALOG_HISTORY_LIMIT,
                        )
                    }
                    .collectAsState(initial = emptyList())
            val currentlyPlayingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { state -> state.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)
            val songSort by songSortState.collectAsState()
            val isLikedOnly by likedOnlyState.collectAsState()
            val songSearch by songSearchState.collectAsState()
            val albumFilter by albumFilterState.collectAsState()
            val albumSort by albumSortState.collectAsState()
            val albumSearch by albumSearchState.collectAsState()
            val artistSort by artistSortState.collectAsState()
            val artistSearch by artistSearchState.collectAsState()

            val catalogSnapshot =
                LibraryCatalogSnapshot(
                    allTracks = tracks,
                    allAlbums = albums,
                    allArtists = artists,
                    playEvents = playEvents,
                    songSort = songSort,
                    isLikedOnly = isLikedOnly,
                    songSearchQuery = songSearch,
                    albumFilter = albumFilter,
                    albumSort = albumSort,
                    albumSearchQuery = albumSearch,
                    artistSort = artistSort,
                    artistSearchQuery = artistSearch,
                    currentlyPlayingTrackId = currentlyPlayingTrackId,
                    localSourceId = localSourceId,
                )
            rememberBuiltOn(dispatchers.default, input = catalogSnapshot) { snapshot ->
                allTracksCache.value = snapshot.allTracks
                allAlbumsCache.value = snapshot.allAlbums
                visibleSongs.value =
                    filterAndSortLibrarySongs(
                        snapshot.allTracks,
                        snapshot.songSort,
                        snapshot.isLikedOnly,
                        snapshot.songSearchQuery,
                    )
                buildLibraryCatalogUiState(snapshot)
            } ?: LibraryCatalogUiState()
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playHistoryRepository: PlayHistoryRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        libraryRepository = libraryRepository,
        playHistoryRepository = playHistoryRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        localSourceId = DetailDefaultLocalSourceId,
        scope = null,
    )

    fun onAction(action: LibraryCatalogAction) {
        when (action) {
            is LibraryCatalogAction.Songs -> handleSongAction(action)
            is LibraryCatalogAction.Collections -> handleCollectionAction(action)
        }
    }

    private fun handleSongAction(action: LibraryCatalogAction.Songs) {
        when (action) {
            LibraryCatalogAction.PlayAllSongs -> playSongs(shuffle = false)
            LibraryCatalogAction.ShuffleAllSongs -> playSongs(shuffle = true)
            LibraryCatalogAction.DownloadAllSongs ->
                effectChannel.send(
                    LibraryCatalogEffect.ShowMessage(
                        UiText.Resource(
                            if (uiState.value.isAllLocal) {
                                I18nRes.string.detail_library_message_all_songs_local
                            } else {
                                I18nRes.string.detail_message_downloads_coming_soon
                            },
                        ),
                    ),
                )
            is LibraryCatalogAction.PlaySong -> playTrack(action.trackId)
            is LibraryCatalogAction.SelectSongSort -> songSortState.value = action.sort
            LibraryCatalogAction.ToggleLikedOnly -> likedOnlyState.value = !likedOnlyState.value
            is LibraryCatalogAction.UpdateSongSearch -> songSearchState.value = action.query
        }
    }

    private fun handleCollectionAction(action: LibraryCatalogAction.Collections) {
        when (action) {
            is LibraryCatalogAction.SelectAlbumFilter -> albumFilterState.value = action.filter
            is LibraryCatalogAction.SelectAlbumSort -> albumSortState.value = action.sort
            is LibraryCatalogAction.UpdateAlbumSearch -> albumSearchState.value = action.query
            is LibraryCatalogAction.PlayAlbum -> playAlbum(action.albumId)
            is LibraryCatalogAction.SelectArtistSort -> artistSortState.value = action.sort
            is LibraryCatalogAction.UpdateArtistSearch -> artistSearchState.value = action.query
        }
    }

    private fun playSongs(shuffle: Boolean) {
        val visible = visibleSongs.value
        if (visible.isEmpty()) {
            effectChannel.send(
                LibraryCatalogEffect.ShowMessage(
                    UiText.Resource(I18nRes.string.detail_library_message_no_songs_to_play),
                ),
            )
            return
        }
        val ordered = if (shuffle) visible.shuffled() else visible
        playbackController.playQueue(
            tracks = ordered,
            startIndex = 0,
            origin = PlaybackOrigin.LibrarySongs,
        )
    }

    private fun playTrack(trackId: TrackId) {
        val visible = visibleSongs.value
        val index = visible.indexOfFirst { track -> track.id == trackId }
        if (index < 0) return
        playbackController.playQueue(
            tracks = visible,
            startIndex = index,
            origin = PlaybackOrigin.LibrarySongs,
        )
    }

    private fun playAlbum(albumId: AlbumId) {
        val album = allAlbumsCache.value.firstOrNull { it.id == albumId } ?: return
        val albumTracks =
            allTracksCache.value
                .filter { it.albumId == albumId }
                .sortedWith(
                    compareBy<Track> { it.discNumber ?: 0 }
                        .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() },
                )
        if (albumTracks.isEmpty()) return
        playbackController.playQueue(
            tracks = albumTracks,
            startIndex = 0,
            origin = PlaybackOrigin.Album(albumId = albumId, title = album.title),
        )
    }
}
