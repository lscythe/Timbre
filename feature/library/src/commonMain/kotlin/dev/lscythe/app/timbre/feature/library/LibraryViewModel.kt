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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.playlist.PlaylistFormDraft
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJumpKey
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.collection.CollectionSort
import dev.lscythe.app.timbre.domain.library.collection.LibraryCollectionRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LibraryViewModel
internal constructor(
    private val stateStore: StateStore,
    collectionRepository: LibraryCollectionRepository,
    private val libraryRepository: LibraryRepository,
    private val localScanController: LocalScanController,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    private val random: Random = Random.Default,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<LibraryEffect>()
    private val displayedTracks = MutableStateFlow<List<Track>>(emptyList())

    val effects: Flow<LibraryEffect> = effectChannel.effects

    val uiState: State<LibraryUiState> =
        launchUiStateTransform(
            initialValue = LibraryUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
            beforeRun = {
                stateStore[LibraryChipKey]
                stateStore[LibrarySubChipKey]
                stateStore[LibrarySortsKey]
                stateStore[LibraryLayoutKey]
                stateStore[LibrarySearchQueryKey]
                stateStore[LibrarySourceKey]
                stateStore[LibraryOriginJumpKey]
            },
        ) {
            val chipName by stateStore[LibraryChipKey]
            val subChipName by stateStore[LibrarySubChipKey]
            val sorts by stateStore[LibrarySortsKey]
            val layoutName by stateStore[LibraryLayoutKey]
            val searchQuery by stateStore[LibrarySearchQueryKey]
            val sourceName by stateStore[LibrarySourceKey]
            val pendingOriginJump = stateStore[LibraryOriginJumpKey].value
            if (pendingOriginJump != null) {
                SideEffect { applyLibraryOriginJump(pendingOriginJump, stateStore, effectChannel) }
            }
            val chip = libraryChipOrNull(chipName)
            val snapshotsByChip = remember { mutableStateMapOf<LibraryChip?, CollectionSnapshot>() }
            val initialSnapshot =
                if (chip == LibraryChip.DOWNLOADS || chip == LibraryChip.PODCASTS) {
                    CollectionSnapshot(chip = chip, entries = emptyList())
                } else {
                    snapshotsByChip[chip]
                }
            val snapshot: CollectionSnapshot? by
                remember(chip) { observeCollectionSnapshot(collectionRepository, chip) }
                    .collectAsState(initial = initialSnapshot)
            val currentSnapshot = snapshot
            if (currentSnapshot != null && currentSnapshot.chip == chip) {
                SideEffect { snapshotsByChip[chip] = currentSnapshot }
            }
            val scopableSources: List<ScopableSource>? by
                remember(libraryRepository) { libraryRepository.observeScopableSources() }
                    .collectAsState(initial = null)
            val hasTracks by
                remember(libraryRepository) {
                        libraryRepository
                            .observeTracks()
                            .map { tracks -> tracks.isNotEmpty() }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = true)
            val playingTrackId by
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
            val isRefreshing by
                remember(localScanController) {
                        localScanController.state
                            .map { scanState -> scanState.isScanning }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = false)
            val inputs =
                LibraryInputs(
                    chipName = chipName,
                    subChipName = subChipName,
                    sorts = sorts,
                    layoutName = layoutName,
                    searchQuery = searchQuery,
                    snapshot = snapshot,
                    hasTracksInAnySource = hasTracks,
                    playingTrackId = playingTrackId,
                    isPlaybackActive = isPlaybackActive,
                    isRefreshing = isRefreshing,
                    scopableSources = scopableSources,
                    sourceName = sourceName,
                )
            rememberBuiltOn(dispatchers.default, input = inputs) { current ->
                    buildLibraryContent(current).also { content ->
                        displayedTracks.value = content.visibleTracks
                    }
                }
                ?.uiState ?: LibraryUiState()
        }

    @Inject
    constructor(
        stateStore: StateStore,
        collectionRepository: LibraryCollectionRepository,
        libraryRepository: LibraryRepository,
        localScanController: LocalScanController,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        stateStore = stateStore,
        collectionRepository = collectionRepository,
        libraryRepository = libraryRepository,
        localScanController = localScanController,
        playbackController = playbackController,
        dispatchers = dispatchers,
        random = Random.Default,
        scope = null,
    )

    fun onSearchQueryChanged(query: String) {
        stateStore[LibrarySearchQueryKey] = query
    }

    fun onChipSelected(chip: LibraryChip) {
        if (selectedChip() == chip) return
        stateStore[LibraryChipKey] = chip.name
        stateStore[LibrarySubChipKey] = ""
    }

    fun onChipCleared() {
        stateStore[LibraryChipKey] = ""
        stateStore[LibrarySubChipKey] = ""
    }

    fun onSubChipSelected(subChip: LibrarySubChip) {
        if (subChip !in selectedChip().subChipOptions()) return
        val isAlreadySelected = stateStore[LibrarySubChipKey].value == subChip.name
        stateStore[LibrarySubChipKey] = if (isAlreadySelected) "" else subChip.name
    }

    fun onSortSelected(sort: CollectionSort) {
        val chip = selectedChip()
        if (sort !in chip.sortOptions()) return
        val sorts = stateStore[LibrarySortsKey].value
        stateStore[LibrarySortsKey] = sorts + (chip.sortKey() to sort.name)
    }

    fun onLayoutSelected(layout: LibraryLayout) {
        stateStore[LibraryLayoutKey] = layout.name
    }

    fun onSourceSelected(sourceId: SourceId?) {
        stateStore[LibrarySourceKey] = sourceId?.value.orEmpty()
    }

    fun onTrackClicked(trackId: TrackId) {
        val tracks = displayedTracks.value
        val index = tracks.indexOfFirst { track -> track.id == trackId }
        if (index < 0) return
        playbackController.playQueue(
            tracks = tracks,
            startIndex = index,
            origin = resolvePlaybackOrigin(stateStore),
        )
    }

    fun onShuffleAll() {
        val tracks = displayedTracks.value
        if (tracks.isEmpty()) return
        playbackController.playQueue(
            tracks = tracks.shuffled(random),
            startIndex = 0,
            origin = resolvePlaybackOrigin(stateStore),
        )
    }

    fun onRefresh() {
        localScanController.requestScan(LocalScanTrigger.REFRESH)
    }

    fun onCreatePlaylist(draft: PlaylistFormDraft) {
        launchPlaylistCreation(
            scope = activeScope,
            dispatchers = dispatchers,
            libraryRepository = libraryRepository,
            effectChannel = effectChannel,
            draft = draft,
        )
    }

    private fun selectedChip(): LibraryChip? = libraryChipOrNull(stateStore[LibraryChipKey].value)
}

private fun observeCollectionSnapshot(
    collectionRepository: LibraryCollectionRepository,
    chip: LibraryChip?,
): Flow<CollectionSnapshot> =
    when (chip) {
        LibraryChip.DOWNLOADS -> collectionRepository.observeDownloads()
        LibraryChip.DEVICE_FILES -> collectionRepository.observeDeviceFiles()
        LibraryChip.PODCASTS -> flowOf(emptyList())
        null,
        LibraryChip.PLAYLISTS,
        LibraryChip.SONGS,
        LibraryChip.ALBUMS,
        LibraryChip.ARTISTS -> collectionRepository.observeSavedCollection()
    }.map { entries -> CollectionSnapshot(chip = chip, entries = entries) }
