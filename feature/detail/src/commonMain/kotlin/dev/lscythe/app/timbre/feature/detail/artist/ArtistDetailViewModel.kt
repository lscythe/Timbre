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

package dev.lscythe.app.timbre.feature.detail.artist

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_artist_message_dont_play
import dev.lscythe.app.timbre.core.i18n.detail_artist_message_following
import dev.lscythe.app.timbre.core.i18n.detail_artist_message_genre_map_coming_soon
import dev.lscythe.app.timbre.core.i18n.detail_artist_message_no_playable_mix
import dev.lscythe.app.timbre.core.i18n.detail_artist_message_no_playable_songs
import dev.lscythe.app.timbre.core.i18n.detail_artist_message_unfollowed
import dev.lscythe.app.timbre.core.i18n.detail_fallback_artist
import dev.lscythe.app.timbre.core.i18n.detail_fallback_artist_lower
import dev.lscythe.app.timbre.core.i18n.detail_message_no_playable_songs_release
import dev.lscythe.app.timbre.core.i18n.detail_message_pinned_to_speed_dial
import dev.lscythe.app.timbre.core.i18n.detail_message_share_coming_soon
import dev.lscythe.app.timbre.core.i18n.detail_message_started_mix_named
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.feature.detail.artist.helper.ArtistCatalogSnapshot
import dev.lscythe.app.timbre.feature.detail.artist.helper.buildArtistDetailUiState
import dev.lscythe.app.timbre.feature.detail.artist.helper.sortPopularArtistTracks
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
import kotlinx.coroutines.launch

private const val PLAY_HISTORY_LIMIT = 500L

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class ArtistDetailViewModel
internal constructor(
    libraryRepository: LibraryRepository,
    playHistoryRepository: PlayHistoryRepository,
    private val savedItemsRepository: SavedItemsRepository,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val selectedArtistIdState = MutableStateFlow<ArtistId?>(null)
    private val discographyFilterState = MutableStateFlow(DiscographyFilter.ALL)
    private val popularDomainTracks = MutableStateFlow<List<Track>>(emptyList())
    private val allDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    private val effectChannel = EffectChannel<ArtistDetailEffect>()
    val effects: Flow<ArtistDetailEffect> = effectChannel.effects

    val uiState: State<ArtistDetailUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatchers = dispatchers,
            initialValue = ArtistDetailUiState(),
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
                        playHistoryRepository.observeRecentPlayEvents(limit = PLAY_HISTORY_LIMIT)
                    }
                    .collectAsState(initial = emptyList())
            val discographyFilter by discographyFilterState.collectAsState()
            val followedIds by
                remember(savedItemsRepository) { savedItemsRepository.observeFollowedArtistIds() }
                    .collectAsState(initial = emptySet())
            val currentlyPlayingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { playbackState -> playbackState.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)
            val isPlaybackActive by
                remember(playbackController) {
                        playbackController.state
                            .map { playbackState ->
                                playbackState.status == PlaybackStatus.PLAYING ||
                                    playbackState.status == PlaybackStatus.BUFFERING
                            }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = false)

            val targetId = artistId
            val catalog = loadedCatalog
            if (catalog == null || targetId == null) {
                return@launchUiStateTransform ArtistDetailUiState()
            }
            val [artists, tracks, albums] = catalog
            val artistSnapshot =
                ArtistCatalogSnapshot(
                    artistId = targetId,
                    artists = artists,
                    allTracks = tracks,
                    allAlbums = albums,
                    playEvents = playEvents,
                    discographyFilter = discographyFilter,
                    isFollowing = targetId in followedIds,
                    currentlyPlayingTrackId = currentlyPlayingTrackId,
                    isPlaybackActive = isPlaybackActive,
                )
            rememberBuiltOn(dispatchers.default, input = artistSnapshot) { snapshot ->
                allDomainTracks.value = snapshot.allTracks
                val playCountByTrack =
                    snapshot.playEvents.groupingBy { event -> event.trackId }.eachCount()
                val artist = snapshot.artists.firstOrNull { item -> item.id == snapshot.artistId }
                val artistTracks =
                    if (artist == null) {
                        emptyList()
                    } else {
                        snapshot.allTracks.filter { track ->
                            snapshot.artistId in track.artistIds ||
                                track.artistDisplayName.equals(artist.name, ignoreCase = true)
                        }
                    }
                popularDomainTracks.value = sortPopularArtistTracks(artistTracks, playCountByTrack)
                buildArtistDetailUiState(snapshot)
            } ?: ArtistDetailUiState()
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playHistoryRepository: PlayHistoryRepository,
        savedItemsRepository: SavedItemsRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        libraryRepository = libraryRepository,
        playHistoryRepository = playHistoryRepository,
        savedItemsRepository = savedItemsRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        scope = null,
    )

    fun bindArtist(artistId: ArtistId) {
        if (selectedArtistIdState.value != artistId) {
            selectedArtistIdState.value = artistId
            discographyFilterState.value = DiscographyFilter.ALL
        }
    }

    fun onAction(action: ArtistDetailAction) {
        when (action) {
            ArtistDetailAction.PlayAll -> playPopularTracks(startIndex = 0, isShuffled = false)
            ArtistDetailAction.ShuffleAll -> playPopularTracks(startIndex = 0, isShuffled = true)
            ArtistDetailAction.StartArtistMix -> startArtistMix()
            ArtistDetailAction.ToggleFollow -> toggleFollowCurrentArtist()
            is ArtistDetailAction.PlayTrack -> playTrackById(action.trackId)
            is ArtistDetailAction.PlayRelease -> playReleaseById(action.albumId)
            is ArtistDetailAction.SelectDiscographyFilter -> updateDiscographyFilter(action.filter)
            ArtistDetailAction.OpenGenreMap ->
                sendMessage(
                    UiText.Resource(I18nRes.string.detail_artist_message_genre_map_coming_soon),
                )
            ArtistDetailAction.ShareArtist ->
                sendMessage(
                    UiText.Resource(
                        I18nRes.string.detail_message_share_coming_soon,
                        artistNameArg(),
                    ),
                )
            ArtistDetailAction.PinToSpeedDial ->
                sendMessage(
                    UiText.Resource(
                        I18nRes.string.detail_message_pinned_to_speed_dial,
                        artistNameArg(),
                    ),
                )
            ArtistDetailAction.DontPlayArtist ->
                sendMessage(
                    UiText.Resource(
                        I18nRes.string.detail_artist_message_dont_play,
                        artistNameArg(),
                    ),
                )
        }
    }

    private fun startArtistMix() {
        val artistTracks = popularDomainTracks.value.shuffled()
        val artistTrackIds = artistTracks.map(Track::id).toSet()
        val relatedArtistIds = uiState.value.relatedArtists.map { it.id }.toSet()
        val neighborTracks =
            allDomainTracks.value
                .filter { track ->
                    track.id !in artistTrackIds &&
                        track.artistIds.any { artistId -> artistId in relatedArtistIds }
                }
                .shuffled()
        val mixQueue = artistTracks + neighborTracks
        if (mixQueue.isEmpty()) {
            sendMessage(UiText.Resource(I18nRes.string.detail_artist_message_no_playable_mix))
            return
        }
        val artistName = uiState.value.artistName.ifBlank { "Artist" }
        playbackController.playQueue(
            tracks = mixQueue,
            startIndex = 0,
            origin = PlaybackOrigin.Autoplay(reason = "$artistName mix"),
        )
        sendMessage(
            UiText.Resource(I18nRes.string.detail_message_started_mix_named, artistNameArg()),
        )
    }

    private fun updateDiscographyFilter(filter: DiscographyFilter) {
        discographyFilterState.value = filter
    }

    private fun artistNameArg(): Any =
        uiState.value.artistName.takeIf(String::isNotBlank)
            ?: UiText.Resource(I18nRes.string.detail_fallback_artist)

    private fun playPopularTracks(
        startIndex: Int,
        isShuffled: Boolean,
    ) {
        val tracks = popularDomainTracks.value
        if (tracks.isEmpty()) {
            sendMessage(UiText.Resource(I18nRes.string.detail_artist_message_no_playable_songs))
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

    private fun playTrackById(trackId: TrackId) {
        val tracks = popularDomainTracks.value
        val index = tracks.indexOfFirst { track -> track.id == trackId }
        if (index < 0) return
        playPopularTracks(startIndex = index, isShuffled = false)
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
        val releaseTitle =
            uiState.value.discography.firstOrNull { it.id == albumId }?.title
                ?: uiState.value.latestRelease?.takeIf { it.id == albumId }?.title
                ?: tracks.first().albumTitle.orEmpty()
        playbackController.playQueue(
            tracks = tracks,
            startIndex = 0,
            origin = PlaybackOrigin.Album(albumId = albumId, title = releaseTitle),
        )
    }

    private fun toggleFollowCurrentArtist() {
        val artistId = selectedArtistIdState.value ?: return
        val nameArg: Any =
            uiState.value.artistName.takeIf(String::isNotBlank)
                ?: UiText.Resource(I18nRes.string.detail_fallback_artist_lower)
        activeScope.launch {
            savedItemsRepository
                .toggleFollowedArtist(artistId)
                .fold(
                    ifLeft = { error -> sendMessage(UiText.Dynamic(error.message)) },
                    ifRight = { isFollowing ->
                        sendMessage(
                            UiText.Resource(
                                if (isFollowing) {
                                    I18nRes.string.detail_artist_message_following
                                } else {
                                    I18nRes.string.detail_artist_message_unfollowed
                                },
                                nameArg,
                            ),
                        )
                    },
                )
        }
    }

    private fun sendMessage(message: UiText) {
        activeScope.launch(dispatchers.default) {
            effectChannel.send(ArtistDetailEffect.ShowMessage(message))
        }
    }
}
