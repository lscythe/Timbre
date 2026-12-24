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

package dev.lscythe.app.timbre.feature.home

import androidx.appstate.statestore.StateStore
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.home_snackbar_no_playable_tracks
import dev.lscythe.app.timbre.core.i18n.home_snackbar_radio_upcoming
import dev.lscythe.app.timbre.core.i18n.home_snackbar_search_upcoming
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter
import dev.lscythe.app.timbre.domain.library.curation.HomeCurationEngine
import dev.lscythe.app.timbre.domain.library.curation.HomeCurationInput
import dev.lscythe.app.timbre.domain.library.curation.HomeFeed
import dev.lscythe.app.timbre.domain.library.curation.ListeningMood
import dev.lscythe.app.timbre.domain.library.curation.hourlyClockTicks
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val PLAY_HISTORY_LIMIT = 500L
private const val FOURTEEN_DAYS_MS = 14L * 86_400_000L

/**
 * Unidirectional data flow ViewModel for the Home destination, combining catalog streams, play
 * history, saved items, playback state, and [LocalTimeProvider] via [HomeCurationEngine].
 */
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class HomeViewModel
internal constructor(
    private val stateStore: StateStore,
    repositories: HomeRepositories,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    localTimeProvider: LocalTimeProvider,
    localSourceId: SourceId = DefaultLocalSourceId,
    clockTicks: Flow<Long> = hourlyClockTicks(localTimeProvider),
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<HomeEffect>()
    private val latestFeed = MutableStateFlow<HomeFeed?>(null)
    private val allDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    val effects: Flow<HomeEffect> = effectChannel.effects

    val uiState: State<HomeUiState> =
        launchUiStateTransform(
            initialValue = HomeUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
            beforeRun = {
                stateStore[HomeAlbumFilterKey]
                stateStore[HomeMoodOffsetKey]
            },
        ) {
            val selectedAlbumFilterName by stateStore[HomeAlbumFilterKey]
            val moodOffset by stateStore[HomeMoodOffsetKey]
            val tracksOrNull by
                remember(repositories) { repositories.library.observeTracks() }
                    .collectAsState(initial = null)
            val albums by
                remember(repositories) { repositories.library.observeAlbums() }
                    .collectAsState(initial = emptyList())
            val artists by
                remember(repositories) { repositories.library.observeArtists() }
                    .collectAsState(initial = emptyList())
            val playlists by
                remember(repositories) { repositories.library.observePlaylists() }
                    .collectAsState(initial = emptyList())
            val nowEpochMs by
                remember(clockTicks) { clockTicks }
                    .collectAsState(initial = localTimeProvider.nowEpochMs())
            val localHour = localTimeProvider.localHourAt(nowEpochMs)
            val localDayKey = localTimeProvider.localDayKey(nowEpochMs)
            val startOfLocalDayEpochMs = localTimeProvider.startOfLocalDayEpochMs(nowEpochMs)
            val recentCutoffEpochMs = nowEpochMs - FOURTEEN_DAYS_MS
            val playEvents by
                remember(repositories) {
                        repositories.playHistory.observeRecentPlayEvents(limit = PLAY_HISTORY_LIMIT)
                    }
                    .collectAsState(initial = emptyList())
            val playAggregates by
                remember(repositories, recentCutoffEpochMs, startOfLocalDayEpochMs) {
                        repositories.playHistory.observeTrackPlayAggregates(
                            recentCutoffEpochMs = recentCutoffEpochMs,
                            beforeDayStartEpochMs = startOfLocalDayEpochMs,
                        )
                    }
                    .collectAsState(initial = emptyList())
            val savedAlbumIds by
                remember(repositories) { repositories.savedItems.observeSavedAlbumIds() }
                    .collectAsState(initial = emptySet())
            val followedArtistIds by
                remember(repositories) { repositories.savedItems.observeFollowedArtistIds() }
                    .collectAsState(initial = emptySet())
            val pinnedTrackIds by
                remember(repositories) { repositories.savedItems.observePinnedTrackIds() }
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
                            .map { playbackState -> playbackState.status == PlaybackStatus.PLAYING }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = false)

            val tracks = tracksOrNull
            if (tracks == null) {
                HomeUiState(isLoading = true)
            } else {
                val albumFilter = parseAlbumFilter(selectedAlbumFilterName)
                val curationInput =
                    remember(
                        tracks,
                        albums,
                        artists,
                        playlists,
                        playEvents,
                        playAggregates,
                        savedAlbumIds,
                        followedArtistIds,
                        pinnedTrackIds,
                        nowEpochMs,
                        localHour,
                        localDayKey,
                        startOfLocalDayEpochMs,
                        moodOffset,
                        albumFilter,
                    ) {
                        HomeCurationInput(
                            tracks = tracks,
                            albums = albums,
                            artists = artists,
                            playlists = playlists,
                            playEvents = playEvents,
                            playAggregates = playAggregates,
                            savedAlbumIds = savedAlbumIds,
                            followedArtistIds = followedArtistIds,
                            pinnedTrackIds = pinnedTrackIds,
                            nowEpochMs = nowEpochMs,
                            localHour = localHour,
                            localDayKey = localDayKey,
                            startOfLocalDayEpochMs = startOfLocalDayEpochMs,
                            localHourOf = localTimeProvider::localHourAt,
                            moodOffset = moodOffset,
                            albumFilter = albumFilter,
                        )
                    }
                val builtFeed =
                    rememberBuiltOn(dispatchers.default, input = curationInput) { input ->
                        val feed = HomeCurationEngine.buildHomeFeed(input)
                        allDomainTracks.value = input.tracks
                        latestFeed.value = feed
                        input to feed
                    }
                val mapped = builtFeed?.let { [input, feed] ->
                    val context =
                        HomeMappingContext(
                            tracks = input.tracks,
                            selectedAlbumFilter = input.albumFilter,
                            currentlyPlayingTrackId = currentlyPlayingTrackId,
                            isPlaybackActive = isPlaybackActive,
                            isCatalogEmpty =
                                input.tracks.isEmpty() &&
                                    input.albums.isEmpty() &&
                                    input.artists.isEmpty() &&
                                    input.playlists.isEmpty(),
                            localSourceId = localSourceId,
                        )
                    rememberBuiltOn(dispatchers.default, input = feed to context) {
                        [builtFrom, mappingContext] ->
                        builtFrom.toHomeUiState(mappingContext)
                    }
                }
                mapped ?: HomeUiState(isLoading = true)
            }
        }

    @Inject
    constructor(
        stateStore: StateStore,
        repositories: HomeRepositories,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
        localTimeProvider: LocalTimeProvider,
    ) : this(
        stateStore = stateStore,
        repositories = repositories,
        playbackController = playbackController,
        dispatchers = dispatchers,
        localTimeProvider = localTimeProvider,
        localSourceId = DefaultLocalSourceId,
        scope = null,
    )

    fun onSelectAlbumFilter(filter: HomeAlbumFilter) {
        stateStore[HomeAlbumFilterKey] = filter.name
    }

    fun onCycleMood() {
        val current = stateStore[HomeMoodOffsetKey].value
        stateStore[HomeMoodOffsetKey] = (current + 1).mod(ListeningMood.entries.size)
    }

    fun onPlayQuickPick(trackId: TrackId) {
        val tracks = latestFeed.value?.quickPicks?.map { entry -> entry.track }.orEmpty()
        val index = tracks.indexOfFirst { track -> track.id == trackId }
        if (index < 0) {
            emitNoPlayableTracks()
            return
        }
        playbackController.playQueue(
            tracks = tracks,
            startIndex = index,
            origin = PlaybackOrigin.QuickPicks,
        )
    }

    fun onPlayAllQuickPicks() {
        val tracks = latestFeed.value?.quickPicks?.map { entry -> entry.track }.orEmpty()
        if (tracks.isEmpty()) {
            emitNoPlayableTracks()
            return
        }
        playbackController.playQueue(
            tracks = tracks,
            startIndex = 0,
            origin = PlaybackOrigin.QuickPicks,
        )
    }

    fun onPlayDailyMix(mixId: String) {
        val mix = latestFeed.value?.dailyMixes?.firstOrNull { candidate -> candidate.id == mixId }
        val tracks = resolveTracksByIds(mix?.trackIds.orEmpty())
        if (mix == null || tracks.isEmpty()) {
            emitNoPlayableTracks()
            return
        }
        playbackController.playQueue(
            tracks = tracks,
            startIndex = 0,
            origin =
                PlaybackOrigin.Playlist(
                    playlistId = PlaylistId(mix.id),
                    name = formatDailyMixIndex(mix.index),
                ),
        )
    }

    fun onPlaySuggestedMood() {
        val moodSet = latestFeed.value?.suggestedMood
        val tracks = resolveTracksByIds(moodSet?.trackIds.orEmpty())
        if (moodSet == null || tracks.isEmpty()) {
            emitNoPlayableTracks()
            return
        }
        playbackController.playQueue(
            tracks = tracks,
            startIndex = 0,
            origin = PlaybackOrigin.Autoplay(reason = moodSet.mood.autoplayReason()),
        )
    }

    fun onPlayAlbum(album: AlbumUi) {
        val albumTracks =
            allDomainTracks.value
                .filter { track -> track.albumId == album.id }
                .sortedWith(
                    compareBy<Track> { track -> track.discNumber ?: 0 }
                        .thenBy { track -> track.trackNumber ?: Int.MAX_VALUE }
                        .thenBy { track -> track.title.lowercase() },
                )
        if (albumTracks.isEmpty()) {
            emitNoPlayableTracks()
            return
        }
        playbackController.playQueue(
            tracks = albumTracks,
            startIndex = 0,
            origin = PlaybackOrigin.Album(albumId = album.id, title = album.title),
        )
    }

    fun onSearchClick() {
        effectChannel.send(
            HomeEffect.ShowMessage(UiText.Resource(I18nRes.string.home_snackbar_search_upcoming)),
        )
    }

    fun onLiveRadioClick() {
        effectChannel.send(
            HomeEffect.ShowMessage(UiText.Resource(I18nRes.string.home_snackbar_radio_upcoming)),
        )
    }

    private fun resolveTracksByIds(trackIds: List<TrackId>): List<Track> {
        if (trackIds.isEmpty()) return emptyList()
        val tracksById = allDomainTracks.value.associateBy(Track::id)
        return trackIds.mapNotNull(tracksById::get)
    }

    private fun emitNoPlayableTracks() {
        effectChannel.send(
            HomeEffect.ShowMessage(
                UiText.Resource(I18nRes.string.home_snackbar_no_playable_tracks),
            ),
        )
    }

    companion object {
        val DefaultLocalSourceId: SourceId = SourceId("builtin.local")
    }
}

private fun parseAlbumFilter(name: String): HomeAlbumFilter =
    HomeAlbumFilter.entries.firstOrNull { filter -> filter.name == name } ?: HomeAlbumFilter.NEW
