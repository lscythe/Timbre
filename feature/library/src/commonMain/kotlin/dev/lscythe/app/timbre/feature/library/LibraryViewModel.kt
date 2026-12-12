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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.ui.EffectChannel
import dev.lscythe.app.timbre.core.ui.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.LibraryOriginJumpKey
import dev.lscythe.app.timbre.core.ui.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Unidirectional data flow ViewModel for the Library screen, deriving [uiState] via Jetpack
 * AppState [transform] from [StateStore], [LibraryRepository], [PlaybackController], and
 * [TimbreSettingsRepository].
 */
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LibraryViewModel
internal constructor(
    private val stateStore: StateStore,
    private val libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
    private val settingsRepository: TimbreSettingsRepository,
    private val dispatchers: AppDispatchers,
    private val localSourceId: SourceId = DefaultLocalSourceId,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<LibraryEffect>()
    private val activeFilterState = MutableStateFlow<LibraryFilter>(LibraryFilter.None)
    private val scanningState = MutableStateFlow(false)
    private val scanPendingState = MutableStateFlow(false)
    private val permissionRequiredState = MutableStateFlow(false)
    private val scanErrorState = MutableStateFlow<String?>(null)
    private val displayedDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    val effects: Flow<LibraryEffect> = effectChannel.effects

    val uiState: State<LibraryUiState> =
        launchUiStateTransform(
            initialValue = LibraryUiState(),
            scope = activeScope,
            dispatcher = dispatchers.default,
            beforeRun = {
                stateStore.getState(LibraryTabKey)
                stateStore.getState(LibrarySearchQueryKey)
                stateStore.getState(LibraryOriginJumpKey)
            },
        ) {
            val selectedTabName by stateStore.getState(LibraryTabKey)
            val searchQuery by stateStore.getState(LibrarySearchQueryKey)
            val pendingOriginJump = stateStore.getState(LibraryOriginJumpKey).value
            if (pendingOriginJump != null) {
                SideEffect {
                    applyLibraryOriginJump(
                        jump = pendingOriginJump,
                        stateStore = stateStore,
                        activeFilterState = activeFilterState,
                    )
                }
            }
            val activeFilter by activeFilterState.collectAsState()
            val isScanning by scanningState.collectAsState()
            val isPermissionRequired by permissionRequiredState.collectAsState()
            val scanError by scanErrorState.collectAsState()
            val albums by
                remember(libraryRepository) { libraryRepository.observeAlbums() }
                    .collectAsState(initial = emptyList())
            val artists by
                remember(libraryRepository) { libraryRepository.observeArtists() }
                    .collectAsState(initial = emptyList())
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
            val settings by
                remember(settingsRepository) { settingsRepository.settings }
                    .collectAsState(initial = TimbreSettings())

            val tracksFlow =
                remember(libraryRepository, searchQuery, activeFilter) {
                    observeFilteredTracks(searchQuery = searchQuery, filter = activeFilter)
                }
            val tracks by tracksFlow.collectAsState(initial = emptyList())
            val immutableTracks =
                remember(tracks) {
                    displayedDomainTracks.value = tracks
                    tracks.map { track -> track.toUi() }.toImmutableList()
                }
            val immutableAlbums =
                remember(albums) { albums.map { album -> album.toUi() }.toImmutableList() }
            val immutableArtists =
                remember(artists) { artists.map { artist -> artist.toUi() }.toImmutableList() }
            val immutableFolders =
                remember(settings.localMusicFolders) {
                    settings.localMusicFolders.toImmutableList()
                }

            LibraryUiState(
                selectedTab = LibraryTab.fromName(selectedTabName),
                searchQuery = searchQuery,
                activeFilter = activeFilter,
                tracks = immutableTracks,
                albums = immutableAlbums,
                artists = immutableArtists,
                currentlyPlayingTrackId = currentlyPlayingTrackId,
                isPlaybackActive = isPlaybackActive,
                localMusicFolders = immutableFolders,
                isScanning = isScanning,
                isPermissionRequired = isPermissionRequired,
                scanError = scanError,
            )
        }

    @Inject
    constructor(
        stateStore: StateStore,
        libraryRepository: LibraryRepository,
        playbackController: PlaybackController,
        settingsRepository: TimbreSettingsRepository,
        dispatchers: AppDispatchers,
    ) : this(
        stateStore = stateStore,
        libraryRepository = libraryRepository,
        playbackController = playbackController,
        settingsRepository = settingsRepository,
        dispatchers = dispatchers,
        localSourceId = DefaultLocalSourceId,
        scope = null,
    )

    fun onTabSelected(tab: LibraryTab) {
        stateStore.setState(LibraryTabKey, tab.name)
    }

    fun onSearchQueryChanged(query: String) {
        stateStore.setState(LibrarySearchQueryKey, query)
    }

    fun onScanRequested() {
        scanPendingState.value = true
        if (!scanningState.compareAndSet(expect = false, update = true)) {
            return
        }
        scanErrorState.value = null
        activeScope.launch(dispatchers.default) {
            try {
                while (scanPendingState.getAndUpdate { false }) {
                    handleScanResult(libraryRepository.syncSource(localSourceId))
                }
            } finally {
                scanningState.value = false
            }
            if (scanPendingState.value) {
                onScanRequested()
            }
        }
    }

    fun onAudioPermissionResult(isGranted: Boolean) {
        if (isGranted) {
            permissionRequiredState.value = false
            onScanRequested()
        } else {
            permissionRequiredState.value = true
        }
    }

    fun onTrackClicked(trackId: TrackId) {
        val tracks = displayedDomainTracks.value
        val index = tracks.indexOfFirst { track -> track.id == trackId }
        if (index < 0) {
            return
        }
        val origin =
            resolvePlaybackOrigin(
                searchQuery = uiState.value.searchQuery,
                activeFilter = activeFilterState.value,
            )
        playbackController.playQueue(tracks = tracks, startIndex = index, origin = origin)
    }

    fun onAlbumClicked(album: AlbumUi) {
        activeFilterState.value = LibraryFilter.ByAlbum(albumId = album.id, title = album.title)
        stateStore.setState(LibraryTabKey, LibraryTab.TRACKS.name)
    }

    fun onArtistClicked(artist: ArtistUi) {
        activeFilterState.value = LibraryFilter.ByArtist(artistId = artist.id, name = artist.name)
        stateStore.setState(LibraryTabKey, LibraryTab.TRACKS.name)
    }

    fun onClearFilter() {
        activeFilterState.value = LibraryFilter.None
    }

    fun onAddFolder(path: String) {
        val normalized = path.trim()
        if (normalized.isEmpty()) {
            return
        }
        activeScope.launch(dispatchers.default) {
            settingsRepository
                .update { current ->
                    if (normalized in current.localMusicFolders) {
                        current
                    } else {
                        current.copy(localMusicFolders = current.localMusicFolders + normalized)
                    }
                }
                .fold(
                    ifLeft = { error ->
                        effectChannel.send(LibraryEffect.ShowMessage(error.message))
                    },
                    ifRight = { onScanRequested() },
                )
        }
    }

    fun onRemoveFolder(path: String) {
        activeScope.launch(dispatchers.default) {
            settingsRepository
                .update { current ->
                    current.copy(
                        localMusicFolders = current.localMusicFolders.filterNot { it == path },
                    )
                }
                .fold(
                    ifLeft = { error ->
                        effectChannel.send(LibraryEffect.ShowMessage(error.message))
                    },
                    ifRight = { onScanRequested() },
                )
        }
    }

    private fun observeFilteredTracks(
        searchQuery: String,
        filter: LibraryFilter,
    ): Flow<List<Track>> =
        if (searchQuery.isNotBlank()) {
            libraryRepository.searchTracks(searchQuery)
        } else {
            when (filter) {
                LibraryFilter.None -> libraryRepository.observeTracks()
                LibraryFilter.LikedSongs ->
                    libraryRepository.observeTracks().map { list -> list.filter(Track::isFavorite) }
                is LibraryFilter.ByAlbum -> libraryRepository.observeTracksByAlbum(filter.albumId)
                is LibraryFilter.ByArtist ->
                    libraryRepository.observeTracksByArtist(filter.artistId)
            }
        }

    private fun handleScanResult(result: Either<AppError, SyncSummary>) {
        result.fold(
            ifLeft = { error ->
                if (error is AppError.Source.ProviderFailure && error.isAuthorizationRequired) {
                    permissionRequiredState.value = true
                    scanErrorState.value = null
                    effectChannel.send(LibraryEffect.RequestAudioPermission)
                } else {
                    scanErrorState.value = error.message
                    effectChannel.send(LibraryEffect.ShowMessage(error.message))
                }
            },
            ifRight = { summary ->
                permissionRequiredState.value = false
                scanErrorState.value = null
                effectChannel.send(
                    LibraryEffect.ShowMessage("Synced ${summary.scannedCount} tracks"),
                )
            },
        )
    }

    companion object {
        val DefaultLocalSourceId: SourceId = SourceId("builtin.local")
    }
}

private fun resolvePlaybackOrigin(
    searchQuery: String,
    activeFilter: LibraryFilter,
): PlaybackOrigin {
    val cleanQuery = searchQuery.trim()
    if (cleanQuery.isNotEmpty()) {
        return PlaybackOrigin.Search(query = cleanQuery)
    }
    return when (activeFilter) {
        LibraryFilter.None -> PlaybackOrigin.LibrarySongs
        LibraryFilter.LikedSongs -> PlaybackOrigin.LikedSongs
        is LibraryFilter.ByAlbum ->
            PlaybackOrigin.Album(albumId = activeFilter.albumId, title = activeFilter.title)
        is LibraryFilter.ByArtist ->
            PlaybackOrigin.Artist(artistId = activeFilter.artistId, name = activeFilter.name)
    }
}

private fun applyLibraryOriginJump(
    jump: LibraryOriginJump,
    stateStore: StateStore,
    activeFilterState: MutableStateFlow<LibraryFilter>,
) {
    when (jump) {
        LibraryOriginJump.Songs -> {
            activeFilterState.value = LibraryFilter.None
            stateStore.setState(LibrarySearchQueryKey, "")
        }

        LibraryOriginJump.LikedSongs -> {
            activeFilterState.value = LibraryFilter.LikedSongs
            stateStore.setState(LibrarySearchQueryKey, "")
        }

        is LibraryOriginJump.Album -> {
            activeFilterState.value =
                LibraryFilter.ByAlbum(albumId = jump.albumId, title = jump.title)
            stateStore.setState(LibrarySearchQueryKey, "")
        }

        is LibraryOriginJump.Artist -> {
            activeFilterState.value =
                LibraryFilter.ByArtist(artistId = jump.artistId, name = jump.name)
            stateStore.setState(LibrarySearchQueryKey, "")
        }

        is LibraryOriginJump.Search -> {
            activeFilterState.value = LibraryFilter.None
            stateStore.setState(LibrarySearchQueryKey, jump.query)
        }
    }
    stateStore.setState(LibraryTabKey, LibraryTab.TRACKS.name)
    stateStore.setState(LibraryOriginJumpKey, null)
}
