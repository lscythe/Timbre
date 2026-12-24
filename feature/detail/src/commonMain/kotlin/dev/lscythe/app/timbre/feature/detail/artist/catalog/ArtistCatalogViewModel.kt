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

package dev.lscythe.app.timbre.feature.detail.artist.catalog

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_message_downloads_coming_soon
import dev.lscythe.app.timbre.core.i18n.detail_message_no_matching_songs_to_play
import dev.lscythe.app.timbre.core.i18n.detail_message_no_playable_songs_release
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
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
import dev.lscythe.app.timbre.feature.detail.artist.catalog.helper.ArtistCatalogDataSnapshot
import dev.lscythe.app.timbre.feature.detail.artist.catalog.helper.buildArtistCatalogUiState
import dev.lscythe.app.timbre.feature.detail.artist.catalog.helper.filterAndSortArtistSongs
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val CATALOG_PLAY_HISTORY_LIMIT = 500L

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class ArtistCatalogViewModel
internal constructor(
    libraryRepository: LibraryRepository,
    playHistoryRepository: PlayHistoryRepository,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    localSourceId: SourceId = DetailDefaultLocalSourceId,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val selectedArtistIdState = MutableStateFlow<ArtistId?>(null)
    private val songSortState = MutableStateFlow(ArtistSongSortOrder.POPULAR)
    private val likedOnlyState = MutableStateFlow(false)
    private val searchQueryState = MutableStateFlow("")
    private val discographyFilterState = MutableStateFlow(DiscographyFilter.ALL)
    private val albumSortState = MutableStateFlow(ArtistAlbumSortOrder.NEWEST)
    private val visibleDomainSongs = MutableStateFlow<List<Track>>(emptyList())
    private val allDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    private val effectChannel = EffectChannel<ArtistCatalogEffect>()
    val effects: Flow<ArtistCatalogEffect> = effectChannel.effects

    val uiState: State<ArtistCatalogUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatchers = dispatchers,
            initialValue = ArtistCatalogUiState(),
        ) {
            val artistId by selectedArtistIdState.collectAsState()
            val loadedCatalog by
                remember(libraryRepository) {
                        combine(
                            libraryRepository.observeArtists(),
                            libraryRepository.observeTracks(),
                            libraryRepository.observeAlbums(),
                        ) { artists, tracks, albums ->
                            Triple(artists, tracks, albums)
                        }
                    }
                    .collectAsState(initial = null)
            val playEvents by
                remember(playHistoryRepository) {
                        playHistoryRepository.observeRecentPlayEvents(
                            limit = CATALOG_PLAY_HISTORY_LIMIT,
                        )
                    }
                    .collectAsState(initial = emptyList())
            val songSort by songSortState.collectAsState()
            val isLikedOnly by likedOnlyState.collectAsState()
            val searchQuery by searchQueryState.collectAsState()
            val discographyFilter by discographyFilterState.collectAsState()
            val albumSort by albumSortState.collectAsState()
            val currentlyPlayingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { state -> state.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)

            val targetId = artistId
            val catalog = loadedCatalog
            if (catalog == null || targetId == null) {
                return@launchUiStateTransform ArtistCatalogUiState()
            }
            val [artists, tracks, albums] = catalog
            val catalogSnapshot =
                ArtistCatalogDataSnapshot(
                    artistId = targetId,
                    artists = artists,
                    allTracks = tracks,
                    allAlbums = albums,
                    playEvents = playEvents,
                    songSortOrder = songSort,
                    isLikedOnly = isLikedOnly,
                    searchQuery = searchQuery,
                    discographyFilter = discographyFilter,
                    albumSortOrder = albumSort,
                    currentlyPlayingTrackId = currentlyPlayingTrackId,
                    localSourceId = localSourceId,
                )
            rememberBuiltOn(dispatchers.default, input = catalogSnapshot) { snapshot ->
                allDomainTracks.value = snapshot.allTracks
                val artist =
                    snapshot.artists.firstOrNull { candidate -> candidate.id == snapshot.artistId }
                val playCounts =
                    snapshot.playEvents.groupingBy { event -> event.trackId }.eachCount()
                visibleDomainSongs.value =
                    if (artist == null) {
                        emptyList()
                    } else {
                        val artistTracks =
                            snapshot.allTracks.filter { track ->
                                snapshot.artistId in track.artistIds ||
                                    track.artistDisplayName.equals(artist.name, ignoreCase = true)
                            }
                        filterAndSortArtistSongs(
                            tracks = artistTracks,
                            playCounts = playCounts,
                            sortOrder = snapshot.songSortOrder,
                            isLikedOnly = snapshot.isLikedOnly,
                            searchQuery = snapshot.searchQuery,
                        )
                    }
                buildArtistCatalogUiState(snapshot)
            } ?: ArtistCatalogUiState()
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

    fun bindArtist(artistId: ArtistId) {
        if (selectedArtistIdState.value != artistId) {
            selectedArtistIdState.value = artistId
            songSortState.value = ArtistSongSortOrder.POPULAR
            likedOnlyState.value = false
            searchQueryState.value = ""
            discographyFilterState.value = DiscographyFilter.ALL
            albumSortState.value = ArtistAlbumSortOrder.NEWEST
        }
    }

    fun onAction(action: ArtistCatalogAction) {
        when (action) {
            is ArtistCatalogAction.Playback -> handlePlaybackAction(action)
            is ArtistCatalogAction.Filter -> handleFilterAction(action)
        }
    }

    private fun handlePlaybackAction(action: ArtistCatalogAction.Playback) {
        when (action) {
            ArtistCatalogAction.PlayAllSongs -> playVisibleSongs(startIndex = 0, isShuffled = false)
            ArtistCatalogAction.ShuffleAllSongs ->
                playVisibleSongs(startIndex = 0, isShuffled = true)
            is ArtistCatalogAction.PlaySong -> playSongById(action.trackId)
            is ArtistCatalogAction.PlayRelease -> playReleaseById(action.albumId)
        }
    }

    private fun handleFilterAction(action: ArtistCatalogAction.Filter) {
        when (action) {
            is ArtistCatalogAction.SelectSongSort -> songSortState.value = action.sortOrder
            ArtistCatalogAction.ToggleLikedOnly -> likedOnlyState.update { !it }
            is ArtistCatalogAction.UpdateSearchQuery -> searchQueryState.value = action.query
            is ArtistCatalogAction.SelectDiscographyFilter ->
                discographyFilterState.value = action.filter
            is ArtistCatalogAction.SelectAlbumSort -> albumSortState.value = action.sortOrder
            ArtistCatalogAction.DownloadAllSongs ->
                sendMessage(UiText.Resource(I18nRes.string.detail_message_downloads_coming_soon))
        }
    }

    private fun playVisibleSongs(
        startIndex: Int,
        isShuffled: Boolean,
    ) {
        val tracks = visibleDomainSongs.value
        if (tracks.isEmpty()) {
            sendMessage(UiText.Resource(I18nRes.string.detail_message_no_matching_songs_to_play))
            return
        }
        val queue = if (isShuffled) tracks.shuffled() else tracks
        val state = uiState.value
        playbackController.playQueue(
            tracks = queue,
            startIndex = startIndex.coerceIn(0, queue.lastIndex),
            origin = PlaybackOrigin.Artist(artistId = state.artistId, name = state.artistName),
        )
    }

    private fun playSongById(trackId: TrackId) {
        val index = visibleDomainSongs.value.indexOfFirst { track -> track.id == trackId }
        if (index < 0) return
        playVisibleSongs(startIndex = index, isShuffled = false)
    }

    private fun playReleaseById(albumId: AlbumId) {
        val tracks =
            allDomainTracks.value
                .filter { track -> track.albumId == albumId }
                .sortedWith(
                    compareBy<Track> { track -> track.discNumber ?: 0 }
                        .thenBy { track -> track.trackNumber ?: Int.MAX_VALUE }
                        .thenBy { track -> track.title.lowercase() },
                )
        if (tracks.isEmpty()) {
            sendMessage(UiText.Resource(I18nRes.string.detail_message_no_playable_songs_release))
            return
        }
        val title =
            uiState.value.releases.firstOrNull { it.id == albumId }?.title
                ?: tracks.first().albumTitle.orEmpty()
        playbackController.playQueue(
            tracks = tracks,
            startIndex = 0,
            origin = PlaybackOrigin.Album(albumId = albumId, title = title),
        )
    }

    private fun sendMessage(message: UiText) {
        activeScope.launch(dispatchers.default) {
            effectChannel.send(ArtistCatalogEffect.ShowMessage(message))
        }
    }
}
