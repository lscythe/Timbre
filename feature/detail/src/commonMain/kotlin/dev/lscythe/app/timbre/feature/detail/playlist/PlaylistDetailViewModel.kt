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

package dev.lscythe.app.timbre.feature.detail.playlist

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
import dev.lscythe.app.timbre.core.i18n.detail_fallback_playlist
import dev.lscythe.app.timbre.core.i18n.detail_fallback_playlist_lower
import dev.lscythe.app.timbre.core.i18n.detail_message_added_to_queue_named
import dev.lscythe.app.timbre.core.i18n.detail_message_already_stored_on_device
import dev.lscythe.app.timbre.core.i18n.detail_message_downloads_coming_soon
import dev.lscythe.app.timbre.core.i18n.detail_message_no_playable_songs_mix
import dev.lscythe.app.timbre.core.i18n.detail_message_playing_next_named
import dev.lscythe.app.timbre.core.i18n.detail_message_share_coming_soon
import dev.lscythe.app.timbre.core.i18n.detail_message_started_mix_named
import dev.lscythe.app.timbre.core.i18n.detail_playlist_message_added_songs
import dev.lscythe.app.timbre.core.i18n.detail_playlist_message_empty_playback
import dev.lscythe.app.timbre.core.i18n.detail_playlist_message_no_playable_songs
import dev.lscythe.app.timbre.core.i18n.detail_playlist_message_removed_song
import dev.lscythe.app.timbre.core.i18n.detail_playlist_message_updated
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.curation.hourlyClockTicks
import dev.lscythe.app.timbre.domain.library.curation.isDailyMixPlaylistId
import dev.lscythe.app.timbre.domain.library.curation.resolveDailyMixPlaylist
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.playback.addTracksToQueue
import dev.lscythe.app.timbre.domain.playback.enqueuePlayNext
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
import dev.lscythe.app.timbre.feature.detail.playlist.helper.PlaylistCatalogSnapshot
import dev.lscythe.app.timbre.feature.detail.playlist.helper.buildPlaylistDetailUiState
import dev.lscythe.app.timbre.feature.detail.playlist.helper.effectivePlaylistSubgenre
import dev.lscythe.app.timbre.feature.detail.playlist.helper.filterAndSortPlaylistTracks
import dev.lscythe.app.timbre.feature.detail.playlist.helper.resolvePlaylistTracks
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val FOURTEEN_DAYS_MS = 14L * 86_400_000L

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class PlaylistDetailViewModel
internal constructor(
    libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    playHistoryRepository: PlayHistoryRepository,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    localTimeProvider: LocalTimeProvider,
    localSourceId: SourceId = DetailDefaultLocalSourceId,
    clockTicks: Flow<Long> = hourlyClockTicks(localTimeProvider),
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val selectedPlaylistIdState = MutableStateFlow<PlaylistId?>(null)
    private val selectedSubgenreState = MutableStateFlow<String?>(null)
    private val sortOrderState = MutableStateFlow(PlaylistSortOrder.CUSTOM_ORDER)
    private val searchQueryState = MutableStateFlow("")
    private val visibleDomainTracks = MutableStateFlow<List<Track>>(emptyList())
    private val allDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    private val effectChannel = EffectChannel<PlaylistDetailEffect>()
    val effects: Flow<PlaylistDetailEffect> = effectChannel.effects

    val uiState: State<PlaylistDetailUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatchers = dispatchers,
            initialValue = PlaylistDetailUiState(),
        ) {
            val playlistId by selectedPlaylistIdState.collectAsState()
            val loadedPlaylists by
                remember(libraryRepository) { libraryRepository.observePlaylists() }
                    .collectAsState(initial = null)
            val loadedTracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = null)
            val nowEpochMs by
                remember(clockTicks) { clockTicks }
                    .collectAsState(initial = localTimeProvider.nowEpochMs())
            val startOfLocalDayEpochMs = localTimeProvider.startOfLocalDayEpochMs(nowEpochMs)
            val loadedPlayAggregates by
                remember(playHistoryRepository, nowEpochMs) {
                        playHistoryRepository.observeTrackPlayAggregates(
                            recentCutoffEpochMs = nowEpochMs - FOURTEEN_DAYS_MS,
                            beforeDayStartEpochMs = startOfLocalDayEpochMs,
                        )
                    }
                    .collectAsState(initial = null)
            val selectedSubgenre by selectedSubgenreState.collectAsState()
            val sortOrder by sortOrderState.collectAsState()
            val searchQuery by searchQueryState.collectAsState()
            val currentlyPlayingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { playbackState -> playbackState.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)

            val playlists = loadedPlaylists
            val tracks = loadedTracks
            val playAggregates = loadedPlayAggregates
            if (playlists == null || tracks == null || playAggregates == null) {
                return@launchUiStateTransform PlaylistDetailUiState()
            }
            val targetId = playlistId ?: return@launchUiStateTransform PlaylistDetailUiState()
            val catalogSnapshot =
                PlaylistCatalogSnapshot(
                    playlistId = targetId,
                    allPlaylists = playlists,
                    allTracks = tracks,
                    selectedSubgenre = selectedSubgenre,
                    sortOrder = sortOrder,
                    searchQuery = searchQuery,
                    currentlyPlayingTrackId = currentlyPlayingTrackId,
                    localSourceId = localSourceId,
                )
            rememberBuiltOn(
                dispatchers.default,
                input = Triple(catalogSnapshot, playAggregates, nowEpochMs),
            ) { [snapshot, aggregates, builtAtEpochMs] ->
                allDomainTracks.value = snapshot.allTracks
                val resolvedPlaylists =
                    if (isDailyMixPlaylistId(snapshot.playlistId)) {
                        listOfNotNull(
                            resolveDailyMixPlaylist(
                                    playlistId = snapshot.playlistId,
                                    tracks = snapshot.allTracks,
                                    playAggregates = aggregates,
                                    localTimeProvider = localTimeProvider,
                                    nowEpochMs = builtAtEpochMs,
                                )
                                ?.copy(id = snapshot.playlistId),
                        )
                    } else {
                        snapshot.allPlaylists
                    }
                val playlist = resolvedPlaylists.firstOrNull { candidate ->
                    candidate.id == snapshot.playlistId
                }
                visibleDomainTracks.value =
                    if (playlist == null) {
                        emptyList()
                    } else {
                        val playlistTracks = resolvePlaylistTracks(playlist, snapshot.allTracks)
                        filterAndSortPlaylistTracks(
                            playlistTracks = playlistTracks,
                            selectedSubgenre =
                                effectivePlaylistSubgenre(
                                    snapshot.selectedSubgenre,
                                    playlistTracks,
                                ),
                            searchQuery = snapshot.searchQuery,
                            sortOrder = snapshot.sortOrder,
                        )
                    }
                buildPlaylistDetailUiState(snapshot.copy(allPlaylists = resolvedPlaylists))
            } ?: PlaylistDetailUiState()
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playlistRepository: PlaylistRepository,
        playHistoryRepository: PlayHistoryRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
        localTimeProvider: LocalTimeProvider,
    ) : this(
        libraryRepository = libraryRepository,
        playlistRepository = playlistRepository,
        playHistoryRepository = playHistoryRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        localTimeProvider = localTimeProvider,
        localSourceId = DetailDefaultLocalSourceId,
        scope = null,
    )

    fun bindPlaylist(playlistId: PlaylistId) {
        if (selectedPlaylistIdState.value != playlistId) {
            selectedPlaylistIdState.value = playlistId
            selectedSubgenreState.value = null
            searchQueryState.value = ""
            sortOrderState.value = PlaylistSortOrder.CUSTOM_ORDER
        }
    }

    fun onAction(action: PlaylistDetailAction) {
        when (action) {
            is PlaylistDetailAction.Playback -> handlePlaybackAction(action)
            is PlaylistDetailAction.Catalog -> handleCatalogAction(action)
        }
    }

    private fun handlePlaybackAction(action: PlaylistDetailAction.Playback) {
        when (action) {
            PlaylistDetailAction.PlayAll -> playPlaylistTracks(isShuffled = false)
            PlaylistDetailAction.ShuffleAll -> playPlaylistTracks(isShuffled = true)
            PlaylistDetailAction.StartMix -> startPlaylistMix()
            PlaylistDetailAction.PlayNext -> enqueuePlaylist(isPlayNext = true)
            PlaylistDetailAction.AddToQueue -> enqueuePlaylist(isPlayNext = false)
            is PlaylistDetailAction.PlayTrack ->
                playPlaylistTracks(startTrackId = action.trackId, isShuffled = false)
        }
    }

    private fun handleCatalogAction(action: PlaylistDetailAction.Catalog) {
        when (action) {
            is PlaylistDetailAction.SelectSubgenre -> selectedSubgenreState.value = action.subgenre
            PlaylistDetailAction.CycleSortOrder -> sortOrderState.update(PlaylistSortOrder::next)
            is PlaylistDetailAction.SelectSortOrder -> sortOrderState.value = action.sortOrder
            is PlaylistDetailAction.UpdateSearchQuery -> searchQueryState.value = action.query
            is PlaylistDetailAction.Mutation ->
                if (uiState.value.isEditable) handlePlaylistMutation(action)
            PlaylistDetailAction.DownloadPlaylist ->
                sendMessage(
                    if (uiState.value.isLocalOnly) {
                        UiText.Resource(
                            I18nRes.string.detail_message_already_stored_on_device,
                            uiState.value.name,
                        )
                    } else {
                        UiText.Resource(I18nRes.string.detail_message_downloads_coming_soon)
                    },
                )
            PlaylistDetailAction.SharePlaylist ->
                sendMessage(
                    UiText.Resource(
                        I18nRes.string.detail_message_share_coming_soon,
                        playlistNameLowerArg(uiState.value.name),
                    ),
                )
        }
    }

    private fun handlePlaylistMutation(action: PlaylistDetailAction.Mutation) {
        val playlistId = selectedPlaylistIdState.value ?: return
        when (action) {
            is PlaylistDetailAction.AddTracks ->
                launchMutation {
                    playlistRepository
                        .addTracksToPlaylist(playlistId, action.trackIds)
                        .fold(
                            ifLeft = { error -> sendMessage(UiText.Dynamic(error.message)) },
                            ifRight = { addedCount ->
                                sendMessage(
                                    UiText.Plural(
                                        I18nRes.plurals.detail_playlist_message_added_songs,
                                        addedCount,
                                        addedCount,
                                    ),
                                )
                            },
                        )
                }
            is PlaylistDetailAction.RemoveTrack ->
                launchMutation {
                    playlistRepository
                        .removeTrackFromPlaylist(playlistId, action.trackId)
                        .fold(
                            ifLeft = { error -> sendMessage(UiText.Dynamic(error.message)) },
                            ifRight = {
                                sendMessage(
                                    UiText.Resource(
                                        I18nRes.string.detail_playlist_message_removed_song,
                                    ),
                                )
                            },
                        )
                }
            is PlaylistDetailAction.MoveTrack ->
                moveTrack(playlistId, action.fromIndex, action.toIndex)
            is PlaylistDetailAction.EditPlaylist -> editPlaylist(playlistId, action)
            PlaylistDetailAction.DeletePlaylist ->
                launchMutation {
                    playlistRepository
                        .deletePlaylist(playlistId)
                        .fold(
                            ifLeft = { error -> sendMessage(UiText.Dynamic(error.message)) },
                            ifRight = { effectChannel.send(PlaylistDetailEffect.PlaylistDeleted) },
                        )
                }
        }
    }

    private fun editPlaylist(playlistId: PlaylistId, action: PlaylistDetailAction.EditPlaylist) {
        launchMutation {
            playlistRepository
                .updatePlaylist(
                    playlistId = playlistId,
                    name = action.name,
                    primaryGenre = action.primaryGenre,
                    subgenre = action.subgenre,
                    description = action.description,
                    artworkUri = action.artworkUri,
                )
                .fold(
                    ifLeft = { error -> sendMessage(UiText.Dynamic(error.message)) },
                    ifRight = {
                        sendMessage(UiText.Resource(I18nRes.string.detail_playlist_message_updated))
                    },
                )
        }
    }

    private fun playPlaylistTracks(
        startTrackId: TrackId? = null,
        isShuffled: Boolean,
    ) {
        val tracks = visibleDomainTracks.value
        if (tracks.isEmpty()) {
            sendMessage(UiText.Resource(I18nRes.string.detail_playlist_message_empty_playback))
            return
        }
        val startIndex =
            if (startTrackId == null) {
                0
            } else {
                tracks
                    .indexOfFirst { track -> track.id == startTrackId }
                    .also { index ->
                        if (index < 0) return
                    }
            }
        val queue = if (isShuffled) tracks.shuffled() else tracks
        val state = uiState.value
        playbackController.playQueue(
            tracks = queue,
            startIndex = startIndex.coerceIn(0, queue.lastIndex),
            origin = PlaybackOrigin.Playlist(playlistId = state.playlistId, name = state.name),
        )
    }

    private fun startPlaylistMix() {
        val seedTracks = visibleDomainTracks.value.shuffled()
        val seedIds = seedTracks.map(Track::id).toSet()
        val extraTracks = allDomainTracks.value.filter { track -> track.id !in seedIds }.shuffled()
        val mixQueue = seedTracks + extraTracks
        if (mixQueue.isEmpty()) {
            sendMessage(UiText.Resource(I18nRes.string.detail_message_no_playable_songs_mix))
            return
        }
        val name = uiState.value.name.ifBlank { "Playlist" }
        playbackController.playQueue(
            tracks = mixQueue,
            startIndex = 0,
            origin = PlaybackOrigin.Autoplay(reason = "$name mix"),
        )
        sendMessage(
            UiText.Resource(
                I18nRes.string.detail_message_started_mix_named,
                playlistNameArg(uiState.value.name),
            ),
        )
    }

    private fun enqueuePlaylist(isPlayNext: Boolean) {
        val tracks = visibleDomainTracks.value
        if (tracks.isEmpty()) {
            sendMessage(UiText.Resource(I18nRes.string.detail_playlist_message_no_playable_songs))
            return
        }
        if (playbackController.state.value.currentTrack == null) {
            playPlaylistTracks(isShuffled = false)
        } else if (isPlayNext) {
            playbackController.enqueuePlayNext(tracks)
            sendMessage(
                UiText.Resource(
                    I18nRes.string.detail_message_playing_next_named,
                    playlistNameArg(uiState.value.name),
                ),
            )
        } else {
            playbackController.addTracksToQueue(tracks)
            sendMessage(
                UiText.Resource(
                    I18nRes.string.detail_message_added_to_queue_named,
                    playlistNameArg(uiState.value.name),
                ),
            )
        }
    }

    private fun launchMutation(block: suspend () -> Unit) {
        activeScope.launch(dispatchers.default) { block() }
    }

    private fun moveTrack(playlistId: PlaylistId, fromIndex: Int, toIndex: Int) {
        val current = visibleDomainTracks.value
        if (fromIndex == toIndex || fromIndex !in current.indices || toIndex !in current.indices) {
            return
        }
        val reordered = current.map(Track::id).toMutableList()
        val moved = reordered.removeAt(fromIndex)
        reordered.add(toIndex, moved)
        launchMutation {
            playlistRepository.reorderPlaylistTracks(playlistId, reordered).onLeft { error ->
                sendMessage(UiText.Dynamic(error.message))
            }
        }
    }

    private fun sendMessage(message: UiText) {
        activeScope.launch(dispatchers.default) {
            effectChannel.send(PlaylistDetailEffect.ShowMessage(message))
        }
    }
}

private fun playlistNameArg(name: String): Any =
    name.takeIf(String::isNotBlank) ?: UiText.Resource(I18nRes.string.detail_fallback_playlist)

private fun playlistNameLowerArg(name: String): Any =
    name.takeIf(String::isNotBlank)
        ?: UiText.Resource(I18nRes.string.detail_fallback_playlist_lower)
