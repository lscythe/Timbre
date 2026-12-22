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

package dev.lscythe.app.timbre.feature.library.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.track.TrackPlaybackState
import dev.lscythe.app.timbre.feature.library.LibraryItemUi
import dev.lscythe.app.timbre.feature.library.LibraryLayout
import dev.lscythe.app.timbre.feature.library.LibraryScreenActions
import dev.lscythe.app.timbre.feature.library.LibraryUiState

private val GridMinCell = 148.dp
private val ContentHorizontalPadding = 16.dp
private val ListBottomExtraPadding = 64.dp
private const val ITEM_FADE_IN_MS = 180
private const val ITEM_FADE_OUT_MS = 150
private const val LAYOUT_ENTER_MS = 220
private const val LAYOUT_EXIT_MS = 150
private const val LAYOUT_SCALE = 0.96f

@Composable
internal fun LibraryEntriesContent(
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
    topBarState: LibraryTopBarState,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val emptyState = uiState.emptyState
    when {
        uiState.isLoading ->
            LibrarySkeletonContent(
                layout = uiState.layout,
                chip = uiState.chip,
                topInset = topInset,
                modifier = modifier,
            )
        emptyState != null ->
            LibraryEmptyContent(
                emptyState = emptyState,
                hasTracksInAnySource = uiState.hasTracksInAnySource,
                onAddSource = actions.onAddSource,
                onScanDevice = actions.onScanDevice,
                modifier = modifier.fillMaxSize().padding(top = topInset),
            )
        else ->
            AnimatedContent(
                targetState = uiState.layout,
                transitionSpec = {
                    (fadeIn(tween(LAYOUT_ENTER_MS)) +
                            scaleIn(
                                initialScale = LAYOUT_SCALE,
                                animationSpec = tween(LAYOUT_ENTER_MS),
                            ))
                        .togetherWith(
                            fadeOut(tween(LAYOUT_EXIT_MS)) +
                                scaleOut(
                                    targetScale = LAYOUT_SCALE,
                                    animationSpec = tween(LAYOUT_EXIT_MS),
                                ),
                        )
                },
                label = "library_layout",
            ) { targetLayout ->
                if (targetLayout == LibraryLayout.GRID) {
                    LibraryEntriesGrid(
                        uiState = uiState,
                        actions = actions,
                        topBarState = topBarState,
                        topInset = topInset,
                        modifier = modifier,
                    )
                } else {
                    LibraryEntriesList(
                        uiState = uiState,
                        actions = actions,
                        topBarState = topBarState,
                        topInset = topInset,
                        modifier = modifier,
                    )
                }
            }
    }
}

@Composable
private fun LibraryEntriesList(
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
    topBarState: LibraryTopBarState,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK)
    TrackScrollJank(scrollableState = listState, stateName = "library:list")
    RevealTopBarAtListTop(listState = listState, topBarState = topBarState)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                top = topInset,
                bottom = LocalSnackbarBottomPadding.current + ListBottomExtraPadding,
            ),
    ) {
        items(
            items = uiState.items,
            key = { item -> item.key },
            contentType = { item -> item.contentType() },
        ) { item ->
            LibraryListEntry(
                item = item,
                uiState = uiState,
                actions = actions,
                artworkDefaults = artworkDefaults,
                modifier =
                    Modifier.animateItem(
                        fadeInSpec = tween(ITEM_FADE_IN_MS),
                        fadeOutSpec = tween(ITEM_FADE_OUT_MS),
                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ),
            )
        }
    }
}

@Composable
private fun LibraryListEntry(
    item: LibraryItemUi,
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
    artworkDefaults: TimbreArtworkDefaults,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        LibraryEntryRow(
            item = item,
            playbackState =
                if (item is LibraryItemUi.Track) {
                    resolveTrackPlaybackState(
                        trackId = item.track.id,
                        playingTrackId = uiState.currentlyPlayingTrackId,
                        isPlaying = uiState.isPlaybackActive,
                    )
                } else {
                    TrackPlaybackState.INACTIVE
                },
            artworkDefaults = artworkDefaults,
            onClick = { actions.open(item) },
            onTrackMoreClick = actions.onTrackMoreClick,
        )
        LibraryRowDivider()
    }
}

@Composable
private fun LibraryEntriesGrid(
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
    topBarState: LibraryTopBarState,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK)
    TrackScrollJank(scrollableState = gridState, stateName = "library:grid")
    RevealTopBarAtGridTop(gridState = gridState, topBarState = topBarState)

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = GridMinCell),
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = ContentHorizontalPadding,
                end = ContentHorizontalPadding,
                top = topInset,
                bottom = LocalSnackbarBottomPadding.current + ListBottomExtraPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        items(
            items = uiState.items,
            key = { item -> item.key },
            contentType = { item -> item.contentType() },
        ) { item ->
            LibraryEntryCard(
                item = item,
                artworkDefaults = artworkDefaults,
                onClick = { actions.open(item) },
                modifier =
                    Modifier.animateItem(
                        fadeInSpec = tween(ITEM_FADE_IN_MS),
                        fadeOutSpec = tween(ITEM_FADE_OUT_MS),
                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ),
            )
        }
    }
}

private fun LibraryScreenActions.open(item: LibraryItemUi) {
    when (item) {
        is LibraryItemUi.LikedSongs -> onLikedSongsClick()
        is LibraryItemUi.Playlist -> onPlaylistClick(item.playlist)
        is LibraryItemUi.Album -> onAlbumClick(item.album)
        is LibraryItemUi.Artist -> onArtistClick(item.artist)
        is LibraryItemUi.Track -> onTrackClick(item.track.id)
    }
}

private fun LibraryItemUi.contentType(): String =
    when (this) {
        is LibraryItemUi.LikedSongs -> "liked_songs"
        is LibraryItemUi.Playlist -> "playlist"
        is LibraryItemUi.Album -> "album"
        is LibraryItemUi.Artist -> "artist"
        is LibraryItemUi.Track -> "track"
    }
