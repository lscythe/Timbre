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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.library_message_synced_tracks
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.Playlist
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
import dev.lscythe.app.timbre.core.ui.model.PlaylistGenreGroupUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.groupPlaylistsByGenre
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val OVERVIEW_RECENT_SONG_LIMIT = 5

/**
 * Unidirectional data flow ViewModel for the Library screen, deriving [uiState] via Jetpack
 * AppState [launchUiStateTransform] from [StateStore], [LibraryRepository], [PlaybackController],
 * and [TimbreSettingsRepository].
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
    private val filterConfigState = MutableStateFlow(LibraryFilterConfig())
    private val expandedGenresState = MutableStateFlow<Set<String>?>(null)
    private val scanningState = MutableStateFlow(false)
    private val scanPendingState = MutableStateFlow(false)
    private val permissionRequiredState = MutableStateFlow(false)
    private val scanErrorState = MutableStateFlow<String?>(null)
    private val displayedDomainTracks = MutableStateFlow<List<Track>>(emptyList())
    private val allDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    val effects: Flow<LibraryEffect> = effectChannel.effects

    val uiState: State<LibraryUiState> =
        launchUiStateTransform(
            initialValue = LibraryUiState(),
            scope = activeScope,
            dispatcher = dispatchers.default,
            beforeRun = {
                stateStore.getState(LibraryTabKey)
                stateStore.getState(LibrarySearchQueryKey)
                stateStore.getState(LibrarySourceScopeKey)
                stateStore.getState(LibraryOriginJumpKey)
            },
        ) {
            val selectedTabName by stateStore.getState(LibraryTabKey)
            val searchQuery by stateStore.getState(LibrarySearchQueryKey)
            val storedSourceScopeId by stateStore.getState(LibrarySourceScopeKey)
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
            val filterConfig by filterConfigState.collectAsState()
            val rawExpandedGenres by expandedGenresState.collectAsState()
            val isScanning by scanningState.collectAsState()
            val isPermissionRequired by permissionRequiredState.collectAsState()
            val scanError by scanErrorState.collectAsState()
            val scopableSources by
                remember(libraryRepository) { libraryRepository.observeScopableSources() }
                    .collectAsState(initial = emptyList())
            val sourceScopeSelection =
                remember(scopableSources, storedSourceScopeId, localSourceId) {
                    resolveSourceScopeSelection(scopableSources, storedSourceScopeId, localSourceId)
                }
            val sourceScope = sourceScopeSelection.scope
            val allTracks by
                remember(libraryRepository, sourceScope) {
                        libraryRepository.observeTracks(sourceScope)
                    }
                    .collectAsState(initial = emptyList())
            val albums by
                remember(libraryRepository, sourceScope) {
                        libraryRepository.observeAlbums(sourceScope)
                    }
                    .collectAsState(initial = emptyList())
            val artists by
                remember(libraryRepository, sourceScope) {
                        libraryRepository.observeArtists(sourceScope)
                    }
                    .collectAsState(initial = emptyList())
            val playlists by
                remember(libraryRepository) { libraryRepository.observePlaylists() }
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
                remember(libraryRepository, searchQuery, activeFilter, sourceScope) {
                    observeFilteredTracks(
                        libraryRepository = libraryRepository,
                        searchQuery = searchQuery,
                        filter = activeFilter,
                        scope = sourceScope,
                    )
                }
            val filteredTracks by tracksFlow.collectAsState(initial = emptyList())
            val sortedTracks =
                remember(filteredTracks, filterConfig, localSourceId) {
                    filterAndSortTracks(filteredTracks, filterConfig, localSourceId)
                }
            val immutableTracks =
                remember(sortedTracks) {
                    displayedDomainTracks.value = sortedTracks
                    sortedTracks.map { track -> track.toUi() }.toImmutableList()
                }
            val trimmedQuery = remember(searchQuery) { searchQuery.trim() }
            val recentTracks =
                remember(allTracks, immutableTracks, trimmedQuery) {
                    allDomainTracks.value = allTracks
                    if (trimmedQuery.isNotEmpty()) {
                        immutableTracks
                    } else {
                        allTracks
                            .take(OVERVIEW_RECENT_SONG_LIMIT)
                            .map { track -> track.toUi() }
                            .toImmutableList()
                    }
                }
            val likedTrackCount = remember(allTracks) { allTracks.count(Track::isFavorite) }
            val immutableAlbums =
                remember(albums, allTracks, filterConfig, localSourceId, trimmedQuery) {
                    buildSortedAlbumUiList(albums, allTracks, filterConfig, localSourceId)
                        .filter { album ->
                            trimmedQuery.isEmpty() ||
                                album.title.contains(trimmedQuery, ignoreCase = true) ||
                                album.artistName.contains(trimmedQuery, ignoreCase = true)
                        }
                        .toImmutableList()
                }
            val immutableArtists =
                remember(artists, allTracks, filterConfig, trimmedQuery) {
                    buildSortedArtistUiList(artists, allTracks, filterConfig)
                        .filter { artist ->
                            trimmedQuery.isEmpty() ||
                                artist.name.contains(trimmedQuery, ignoreCase = true)
                        }
                        .toImmutableList()
                }
            val flatPlaylists =
                remember(playlists, filterConfig, trimmedQuery) {
                    buildFilteredFlatPlaylists(playlists, filterConfig)
                        .filter { playlist ->
                            trimmedQuery.isEmpty() ||
                                playlist.name.contains(trimmedQuery, ignoreCase = true) ||
                                playlist.primaryGenre?.contains(trimmedQuery, ignoreCase = true) ==
                                    true ||
                                playlist.subgenre?.contains(trimmedQuery, ignoreCase = true) == true
                        }
                        .toImmutableList()
                }
            val playlistGroups = remember(flatPlaylists) { groupPlaylistsByGenre(flatPlaylists) }
            val expandedGenreKeys =
                remember(rawExpandedGenres, playlistGroups) {
                    resolveExpandedGenres(rawExpandedGenres, playlistGroups)
                }
            val immutableFolders =
                remember(settings.localMusicFolders) {
                    settings.localMusicFolders.toImmutableList()
                }

            LibraryUiState(
                selectedTab = LibraryTab.fromName(selectedTabName),
                searchQuery = searchQuery,
                activeFilter = activeFilter,
                tracks = immutableTracks,
                recentTracks = recentTracks,
                totalTrackCount = allTracks.size,
                likedTrackCount = likedTrackCount,
                albums = immutableAlbums,
                artists = immutableArtists,
                playlistGroups = playlistGroups,
                flatPlaylists = flatPlaylists,
                totalPlaylistCount = flatPlaylists.size,
                expandedGenreKeys = expandedGenreKeys,
                songSortOrder = filterConfig.songSortOrder,
                isSongsDownloadedOnly = filterConfig.isSongsDownloadedOnly,
                artistSortOrder = filterConfig.artistSortOrder,
                albumSortOrder = filterConfig.albumSortOrder,
                isAlbumsDownloadedOnly = filterConfig.isAlbumsDownloadedOnly,
                playlistSortOrder = filterConfig.playlistSortOrder,
                playlistMadeByFilter = filterConfig.playlistMadeByFilter,
                sourceScopeOptions = sourceScopeSelection.options,
                selectedSourceScope = sourceScopeSelection.selected,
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

    fun onSourceScopeSelected(sourceId: SourceId?) {
        stateStore.setState(LibrarySourceScopeKey, sourceId?.value.orEmpty())
    }

    fun onCatalogAction(action: LibraryCatalogAction) {
        when (action) {
            is LibraryCatalogAction.UpdateFilterConfig -> filterConfigState.update(action.transform)
            is LibraryCatalogAction.ResetFiltersForTab ->
                filterConfigState.update { current -> resetFilterConfigForTab(current, action.tab) }
            is LibraryCatalogAction.ToggleGenreExpanded ->
                toggleGenreKey(
                    expandedGenresState,
                    uiState.value.expandedGenreKeys,
                    action.genreKey,
                )
            is LibraryCatalogAction.CreatePlaylist ->
                launchPlaylistCreation(
                    scope = activeScope,
                    dispatchers = dispatchers,
                    libraryRepository = libraryRepository,
                    effectChannel = effectChannel,
                    action = action,
                )
            is LibraryCatalogAction.ClickRecentTrack ->
                playRecentTrack(allDomainTracks.value, action.trackId, playbackController)
            LibraryCatalogAction.ClickLikedSongs ->
                selectFilteredSongsTab(LibraryFilter.LikedSongs, activeFilterState, stateStore)
            is LibraryCatalogAction.ClickPlaylist ->
                selectFilteredSongsTab(
                    LibraryFilter.ByPlaylist(action.playlist.id, action.playlist.name),
                    activeFilterState,
                    stateStore,
                )
            is LibraryCatalogAction.PlayAlbum ->
                playAlbumTracks(allDomainTracks.value, action.album, playbackController)
        }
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
                    handleScanResult(
                        result = libraryRepository.syncSource(localSourceId),
                        permissionRequiredState = permissionRequiredState,
                        scanErrorState = scanErrorState,
                        effectChannel = effectChannel,
                    )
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
                        effectChannel.send(LibraryEffect.ShowMessage(UiText.Dynamic(error.message)))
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
                        effectChannel.send(LibraryEffect.ShowMessage(UiText.Dynamic(error.message)))
                    },
                    ifRight = { onScanRequested() },
                )
        }
    }

    companion object {
        val DefaultLocalSourceId: SourceId = SourceId("builtin.local")
    }
}

private fun observeFilteredTracks(
    libraryRepository: LibraryRepository,
    searchQuery: String,
    filter: LibraryFilter,
    scope: SourceScope,
): Flow<List<Track>> =
    if (searchQuery.isNotBlank()) {
        libraryRepository.searchTracks(searchQuery, scope)
    } else {
        when (filter) {
            LibraryFilter.None -> libraryRepository.observeTracks(scope)
            LibraryFilter.LikedSongs ->
                libraryRepository.observeTracks(scope).map { list ->
                    list.filter(Track::isFavorite)
                }
            is LibraryFilter.ByAlbum ->
                libraryRepository.observeTracksByAlbum(filter.albumId, scope)
            is LibraryFilter.ByArtist ->
                libraryRepository.observeTracksByArtist(filter.artistId, scope)
            is LibraryFilter.ByPlaylist ->
                libraryRepository.observeTracksByPlaylist(filter.playlistId)
        }
    }

private fun handleScanResult(
    result: Either<AppError, SyncSummary>,
    permissionRequiredState: MutableStateFlow<Boolean>,
    scanErrorState: MutableStateFlow<String?>,
    effectChannel: EffectChannel<LibraryEffect>,
) {
    result.fold(
        ifLeft = { error ->
            if (error is AppError.Source.ProviderFailure && error.isAuthorizationRequired) {
                permissionRequiredState.value = true
                scanErrorState.value = null
                effectChannel.send(LibraryEffect.RequestAudioPermission)
            } else {
                scanErrorState.value = error.message
                effectChannel.send(LibraryEffect.ShowMessage(UiText.Dynamic(error.message)))
            }
        },
        ifRight = { summary ->
            permissionRequiredState.value = false
            scanErrorState.value = null
            effectChannel.send(
                LibraryEffect.ShowMessage(
                    UiText.Plural(
                        res = I18nRes.plurals.library_message_synced_tracks,
                        quantity = summary.scannedCount,
                        summary.scannedCount,
                    ),
                ),
            )
        },
    )
}

private fun filterAndSortTracks(
    tracks: List<Track>,
    config: LibraryFilterConfig,
    localSourceId: SourceId,
): List<Track> {
    val filtered = tracks.filter { track ->
        !config.isSongsDownloadedOnly || track.sources.any { it.sourceId == localSourceId }
    }
    return when (config.songSortOrder) {
        SongSortOrder.ADDED -> filtered
        SongSortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
        SongSortOrder.ARTIST ->
            filtered.sortedWith(
                compareBy<Track> { it.artistDisplayName.lowercase() }
                    .thenBy {
                        it.title.lowercase()
                    },
            )
    }
}

private fun buildSortedAlbumUiList(
    albums: List<Album>,
    allTracks: List<Track>,
    config: LibraryFilterConfig,
    localSourceId: SourceId,
): ImmutableList<AlbumUi> {
    val tracksByAlbum = allTracks.filter { it.albumId != null }.groupBy { it.albumId }
    val enriched = albums.mapNotNull { album ->
        val albumTracks = tracksByAlbum[album.id].orEmpty()
        val isSavedLocally = albumTracks.any { track ->
            track.sources.any { source -> source.sourceId == localSourceId }
        }
        if (config.isAlbumsDownloadedOnly && !isSavedLocally) {
            return@mapNotNull null
        }
        val latestAdded = albumTracks.maxOfOrNull(Track::addedAtEpochMs) ?: 0L
        album.toUi(trackCount = albumTracks.size, isSavedLocally = isSavedLocally) to latestAdded
    }
    val sorted =
        when (config.albumSortOrder) {
            AlbumSortOrder.ADDED ->
                enriched.sortedWith(
                    compareByDescending<Pair<AlbumUi, Long>> { it.second }
                        .thenBy {
                            it.first.title.lowercase()
                        },
                )
            AlbumSortOrder.TITLE -> enriched.sortedBy { it.first.title.lowercase() }
            AlbumSortOrder.YEAR ->
                enriched.sortedWith(
                    compareByDescending<Pair<AlbumUi, Long>> {
                            it.first.releaseYear ?: Int.MIN_VALUE
                        }
                        .thenBy { it.first.title.lowercase() },
                )
        }
    return sorted.map { it.first }.toImmutableList()
}

private fun buildSortedArtistUiList(
    artists: List<Artist>,
    allTracks: List<Track>,
    config: LibraryFilterConfig,
): ImmutableList<ArtistUi> {
    val tracksByArtist =
        buildMap<ArtistId, MutableList<Track>> {
            allTracks.forEach { track ->
                track.artistIds.forEach { artistId ->
                    getOrPut(artistId) { mutableListOf() } += track
                }
            }
        }
    val enriched = artists.map { artist ->
        val artistTracks = tracksByArtist[artist.id].orEmpty()
        val latestAdded = artistTracks.maxOfOrNull(Track::addedAtEpochMs) ?: 0L
        artist.toUi(trackCount = artistTracks.size) to latestAdded
    }
    val sorted =
        when (config.artistSortOrder) {
            ArtistSortOrder.MOST_PLAYED ->
                enriched.sortedWith(
                    compareByDescending<Pair<ArtistUi, Long>> { it.first.trackCount }
                        .thenBy {
                            it.first.name.lowercase()
                        },
                )
            ArtistSortOrder.NAME -> enriched.sortedBy { it.first.name.lowercase() }
            ArtistSortOrder.ADDED ->
                enriched.sortedWith(
                    compareByDescending<Pair<ArtistUi, Long>> { it.second }
                        .thenBy {
                            it.first.name.lowercase()
                        },
                )
        }
    return sorted.map { it.first }.toImmutableList()
}

private fun buildFilteredFlatPlaylists(
    playlists: List<Playlist>,
    config: LibraryFilterConfig,
): ImmutableList<PlaylistUi> {
    val filtered =
        playlists
            .map { playlist -> playlist.toUi() }
            .filter { playlist ->
                when (config.playlistMadeByFilter) {
                    PlaylistMadeByFilter.ALL -> true
                    PlaylistMadeByFilter.BY_YOU -> playlist.isCreatedByYou
                    PlaylistMadeByFilter.SAVED -> !playlist.isCreatedByYou
                }
            }
    return when (config.playlistSortOrder) {
        PlaylistSortOrder.BY_GENRE -> filtered
        PlaylistSortOrder.TITLE -> filtered.sortedBy { it.name.lowercase() }
        PlaylistSortOrder.MOST_SONGS ->
            filtered.sortedWith(
                compareByDescending<PlaylistUi> { it.songCount }.thenBy { it.name.lowercase() },
            )
    }.toImmutableList()
}

private fun resolveExpandedGenres(
    rawExpanded: Set<String>?,
    groups: ImmutableList<PlaylistGenreGroupUi>,
): ImmutableSet<String> =
    when {
        rawExpanded != null -> rawExpanded.toImmutableSet()
        groups.isNotEmpty() -> persistentSetOf(groups.first().key)
        else -> persistentSetOf()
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
        is LibraryFilter.ByPlaylist ->
            PlaybackOrigin.Playlist(
                playlistId = activeFilter.playlistId,
                name = activeFilter.name,
            )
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
