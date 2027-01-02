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

package dev.lscythe.app.timbre.feature.search

import androidx.appstate.statestore.StateStore
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.search_snackbar_genre_map_upcoming
import dev.lscythe.app.timbre.core.i18n.search_snackbar_no_playable_tracks
import dev.lscythe.app.timbre.core.i18n.search_snackbar_rescan_started
import dev.lscythe.app.timbre.core.i18n.search_snackbar_retrying_source
import dev.lscythe.app.timbre.core.i18n.search_snackbar_voice_upcoming
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.i18n.sourceLabel
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.domain.library.search.LibrarySearchEngine
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.domain.library.search.SearchResults
import dev.lscythe.app.timbre.domain.library.search.TopSearchResult
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.radio.RadioSourceId
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.radio.playStations
import dev.lscythe.app.timbre.domain.radio.radioTrackId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val MAX_RECENT_QUERIES = 8

enum class SearchUpcomingFeature {
    VOICE,
    GENRE_MAP,
}

/** Unidirectional data flow ViewModel driving the dedicated Search destination. */
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class SearchViewModel
internal constructor(
    private val stateStore: StateStore,
    private val repositories: SearchRepositories,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<SearchEffect>()
    private val queryState = MutableStateFlow("")
    private val submittedQueryState = MutableStateFlow("")
    private val selectedCategoryState = MutableStateFlow(SearchCategory.ALL)
    private val latestResultsState = MutableStateFlow<SearchResults?>(null)
    private val allTracksState = MutableStateFlow<List<Track>>(emptyList())
    private val playableStationsState = MutableStateFlow<List<RadioStation>>(emptyList())
    private val stationSearcher = StationSearcher(repositories.radio, activeScope)

    val effects: Flow<SearchEffect> = effectChannel.effects

    val uiState: State<SearchUiState> =
        launchUiStateTransform(
            initialValue = SearchUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
            beforeRun = { stateStore[SearchRecentQueriesKey] },
        ) {
            val recentQueries by stateStore[SearchRecentQueriesKey]
            val query by queryState.collectAsState()
            val submittedQuery by submittedQueryState.collectAsState()
            val selectedCategory by selectedCategoryState.collectAsState()
            val tracks by
                remember(repositories) { repositories.library.observeTracks() }
                    .collectAsState(initial = emptyList())
            val albums by
                remember(repositories) { repositories.library.observeAlbums() }
                    .collectAsState(initial = emptyList())
            val artists by
                remember(repositories) { repositories.library.observeArtists() }
                    .collectAsState(initial = emptyList())
            val playlists by
                remember(repositories) { repositories.library.observePlaylists() }
                    .collectAsState(initial = emptyList())
            val sources by
                remember(repositories) { repositories.library.observeScopableSources() }
                    .collectAsState(initial = emptyList())
            val accounts by
                remember(repositories) { repositories.serverAccounts.observeAccounts() }
                    .collectAsState(initial = emptyList())
            val syncingAccountIds by
                remember(repositories) { repositories.serverSyncCoordinator.syncingAccountIds }
                    .collectAsState()
            val stationSearch by stationSearcher.state.collectAsState()
            val cachedStations by
                remember(repositories) { repositories.radio.observeCachedStations() }
                    .collectAsState(initial = emptyMap())
            val playingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { state ->
                                state.currentTrack?.id.takeIf {
                                    state.status == PlaybackStatus.PLAYING
                                }
                            }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)

            val input =
                SearchBuildInput(
                    query = query,
                    submittedQuery = submittedQuery,
                    selectedCategory = selectedCategory,
                    recentQueries = recentQueries,
                    stationSearch = stationSearch,
                    cachedStations = cachedStations.values,
                    tracks = tracks,
                    albums = albums,
                    artists = artists,
                    playlists = playlists,
                    sources = sources,
                    accounts = accounts,
                    syncingAccountIds = syncingAccountIds,
                )

            val built =
                rememberBuiltOn(dispatcher = dispatchers.default, input = input) { buildInput ->
                    val (state, results) = SearchStateBuilder.build(buildInput)
                    allTracksState.value = buildInput.tracks
                    playableStationsState.value = buildInput.playableStations()
                    latestResultsState.value = results
                    state
                }
            val current =
                reconcileImmediateState(
                    built = built,
                    query = query,
                    submittedQuery = submittedQuery,
                    selectedCategory = selectedCategory,
                    recentQueries = recentQueries,
                )
            val examples =
                rememberBuiltOn(dispatcher = dispatchers.default, input = tracks) { library ->
                    LibrarySearchEngine.examplesFrom(library)
                }
            remember(current, playingTrackId, examples) {
                current
                    .withPlayingTrack(playingTrackId)
                    .copy(
                        smartChips = examples?.filters.orEmpty().map(::smartChip).toImmutableList(),
                        smartMix = examples?.mix,
                    )
            }
        }

    @Inject
    constructor(
        stateStore: StateStore,
        repositories: SearchRepositories,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        stateStore = stateStore,
        repositories = repositories,
        playbackController = playbackController,
        dispatchers = dispatchers,
        scope = null,
    )

    fun onQueryChanged(newQuery: String) {
        queryState.value = newQuery
        if (newQuery.isBlank()) {
            submittedQueryState.value = ""
            selectedCategoryState.value = SearchCategory.ALL
        } else if (submittedQueryState.value != newQuery.trim()) {
            submittedQueryState.value = ""
        }
        if (submittedQueryState.value.isEmpty()) stationSearcher.reset()
    }

    fun onSubmitSearch(explicitQuery: String = queryState.value) {
        val trimmed = explicitQuery.trim()
        if (trimmed.isEmpty()) {
            onQueryChanged("")
            return
        }
        queryState.value = trimmed
        submittedQueryState.value = trimmed
        selectedCategoryState.value = SearchCategory.ALL
        stationSearcher.search(trimmed)
        stateStore[SearchRecentQueriesKey] =
            withMostRecent(trimmed, stateStore[SearchRecentQueriesKey].value)
    }

    fun onRemoveRecentQuery(query: String) {
        val current = stateStore[SearchRecentQueriesKey].value
        stateStore[SearchRecentQueriesKey] = current.filterNot { item -> item == query }
    }

    fun onClearRecentQueries() {
        stateStore[SearchRecentQueriesKey] = emptyList()
    }

    fun onSelectCategory(category: SearchCategory) {
        selectedCategoryState.value = category
    }

    fun onRetryOfflineSource(sourceId: SourceId) {
        val label =
            uiState.value.offlineSources.firstOrNull { it.sourceId == sourceId }?.label
                ?: sourceLabel(sourceId, null)
        effectChannel.send(
            SearchEffect.ShowMessage(
                UiText.Resource(I18nRes.string.search_snackbar_retrying_source, label),
            ),
        )
        if (sourceId == RadioSourceId) {
            stationSearcher.search(submittedQueryState.value)
        } else {
            activeScope.launch { repositories.library.syncSource(sourceId) }
        }
    }

    fun onPlayStation(stationId: String) {
        val stations = playableStationsState.value
        val startIndex = stations.indexOfFirst { station -> station.id == stationId }
        if (startIndex >= 0) playbackController.playStations(stations, startIndex)
    }

    fun onPlayTrack(trackId: TrackId) {
        val queue = latestResultsState.value?.tracks.orEmpty().ifEmpty { allTracksState.value }
        val startIndex = queue.indexOfFirst { track -> track.id == trackId }
        if (startIndex < 0) {
            emitNoPlayableTracks()
            return
        }
        playbackController.playQueue(
            tracks = queue,
            startIndex = startIndex,
            origin = PlaybackOrigin.Search(query = submittedQueryState.value),
        )
    }

    fun onPlayTopResult() {
        val top = latestResultsState.value?.topResult ?: return emitNoPlayableTracks()
        if (top is TopSearchResult.TrackResult) {
            onPlayTrack(top.track.id)
            return
        }
        val tracks = resolveTopResultTracks(top, allTracksState.value)
        if (tracks.isEmpty()) {
            emitNoPlayableTracks()
            return
        }
        playbackController.playQueue(
            tracks = tracks,
            startIndex = 0,
            origin = PlaybackOrigin.Search(query = submittedQueryState.value),
        )
    }

    fun onRescanMusicClick() {
        repositories.localScanController.requestScan(LocalScanTrigger.MANUAL)
        effectChannel.send(
            SearchEffect.ShowMessage(
                UiText.Resource(I18nRes.string.search_snackbar_rescan_started),
            ),
        )
    }

    fun onUpcomingFeatureClick(feature: SearchUpcomingFeature) {
        val res =
            when (feature) {
                SearchUpcomingFeature.VOICE -> I18nRes.string.search_snackbar_voice_upcoming
                SearchUpcomingFeature.GENRE_MAP -> I18nRes.string.search_snackbar_genre_map_upcoming
            }
        effectChannel.send(SearchEffect.ShowMessage(UiText.Resource(res)))
    }

    private fun emitNoPlayableTracks() {
        effectChannel.send(
            SearchEffect.ShowMessage(
                UiText.Resource(I18nRes.string.search_snackbar_no_playable_tracks),
            ),
        )
    }

    companion object {
        val DefaultLocalSourceId: SourceId = SourceId("builtin.local")
    }
}

private fun withMostRecent(query: String, existing: List<String>): List<String> {
    val others = existing.filterNot { item -> item.equals(query, ignoreCase = true) }
    return (listOf(query) + others).take(MAX_RECENT_QUERIES)
}

private fun reconcileImmediateState(
    built: SearchUiState?,
    query: String,
    submittedQuery: String,
    selectedCategory: SearchCategory,
    recentQueries: List<String>,
): SearchUiState =
    when {
        built == null -> {
            val phase =
                if (submittedQuery.isNotBlank()) {
                    SearchPhase.LOADING
                } else {
                    SearchPhase.IDLE
                }
            SearchUiState(
                query = query,
                submittedQuery = submittedQuery,
                phase = phase,
                selectedCategory = selectedCategory,
                recentQueries = recentQueries.toImmutableList(),
            )
        }
        query.isBlank() && built.query.isNotBlank() -> {
            built.copy(
                query = "",
                submittedQuery = "",
                phase = SearchPhase.IDLE,
                selectedCategory = SearchCategory.ALL,
            )
        }
        submittedQuery.isNotBlank() && built.submittedQuery != submittedQuery -> {
            built.copy(
                query = query,
                submittedQuery = submittedQuery,
                selectedCategory = selectedCategory,
                phase = SearchPhase.LOADING,
            )
        }
        built.query != query || built.selectedCategory != selectedCategory -> {
            built.copy(query = query, selectedCategory = selectedCategory)
        }
        else -> {
            built
        }
    }

private fun smartChip(filter: String): SearchSmartChipUi =
    SearchSmartChipUi(
        prefix = filter.substringBefore(':', "").takeIf(String::isNotEmpty)?.plus(':'),
        value = filter.substringAfter(':').trim('"'),
        queryToApply = filter,
    )

private fun SearchUiState.withPlayingTrack(playingTrackId: TrackId?): SearchUiState {
    val trackIndex = tracks.indexOfFirst { item -> item.track.id == playingTrackId }
    if (trackIndex >= 0) {
        val playing = tracks[trackIndex].copy(isPlaying = true)
        return copy(tracks = tracks.toPersistentList().replacingAt(trackIndex, playing))
    }
    val stationIndex = stations.indexOfFirst { station ->
        radioTrackId(station.id) == playingTrackId?.value
    }
    if (stationIndex < 0) return this
    val playing = stations[stationIndex].copy(isPlaying = true)
    return copy(stations = stations.toPersistentList().replacingAt(stationIndex, playing))
}

private fun resolveTopResultTracks(
    top: TopSearchResult,
    allTracks: List<Track>,
): List<Track> =
    when (top) {
        is TopSearchResult.TrackResult -> {
            listOf(top.track)
        }
        is TopSearchResult.ArtistResult -> {
            allTracks.filter { track -> top.artist.id in track.artistIds }
        }
        is TopSearchResult.AlbumResult -> {
            allTracks
                .filter { track -> track.albumId == top.album.id }
                .sortedWith(
                    compareBy<Track> { it.discNumber ?: 0 }
                        .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() },
                )
        }
        is TopSearchResult.PlaylistResult -> {
            val byId = allTracks.associateBy(Track::id)
            top.playlist.trackIds.mapNotNull(byId::get)
        }
    }
