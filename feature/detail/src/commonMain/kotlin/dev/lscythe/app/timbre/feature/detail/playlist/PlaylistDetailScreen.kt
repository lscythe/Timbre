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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_playlist_not_found_message
import dev.lscythe.app.timbre.core.i18n.detail_playlist_not_found_title
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.common.DetailLoadingHeroPlaceholder
import dev.lscythe.app.timbre.feature.detail.common.component.DetailNotFoundState
import dev.lscythe.app.timbre.feature.detail.playlist.component.PlaylistCollapsingToolbar
import dev.lscythe.app.timbre.feature.detail.playlist.component.PlaylistSongsHeaderRow
import dev.lscythe.app.timbre.feature.detail.playlist.component.PlaylistSubgenreFilterRow
import dev.lscythe.app.timbre.feature.detail.playlist.component.PlaylistTracklistSection
import dev.lscythe.app.timbre.feature.detail.playlist.component.rememberPlaylistCollapsingToolbarState
import org.jetbrains.compose.resources.stringResource

private val PlaylistContentTopPadding = 16.dp
private val PlaylistContentBottomPadding = 104.dp
private val PlaylistLoadingHeroHeight = 304.dp

@Immutable
data class PlaylistDetailScreenActions(
    val onNavigateBack: () -> Unit,
    val onAction: (PlaylistDetailAction) -> Unit,
    val onOpenOptions: () -> Unit,
    val onOpenAddSongs: () -> Unit,
    val onOpenEditPlaylist: () -> Unit,
    val onOpenSortSheet: () -> Unit = {},
    val onOpenTrackOptions: (TrackUi) -> Unit = {},
)

@Composable
fun PlaylistDetailScreen(
    uiState: PlaylistDetailUiState,
    snackbarHostState: SnackbarHostState,
    actions: PlaylistDetailScreenActions,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val listState = rememberLazyListState()
    val toolbarState = rememberPlaylistCollapsingToolbarState()
    var isSearchOpen by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    val isSearchVisible = isSearchOpen || uiState.searchQuery.isNotEmpty()
    TrackScrollJank(scrollableState = listState, stateName = "playlist_detail:scroll")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            uiState.isLoading -> {
                DetailLoadingHeroPlaceholder(heroHeight = PlaylistLoadingHeroHeight)
            }
            !uiState.isFound -> {
                DetailNotFoundState(
                    title = stringResource(I18nRes.string.detail_playlist_not_found_title),
                    message = stringResource(I18nRes.string.detail_playlist_not_found_message),
                    onNavigateBack = actions.onNavigateBack,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            else -> {
                Column(
                    modifier =
                        Modifier.fillMaxSize().nestedScroll(toolbarState.nestedScrollConnection),
                ) {
                    PlaylistCollapsingToolbar(
                        uiState = uiState,
                        toolbarState = toolbarState,
                        isSearchOpen = isSearchVisible,
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = { next ->
                            actions.onAction(PlaylistDetailAction.UpdateSearchQuery(next))
                        },
                        onOpenSearch = { isSearchOpen = true },
                        onCloseSearch = {
                            actions.onAction(PlaylistDetailAction.UpdateSearchQuery(""))
                            isSearchOpen = false
                        },
                        sharedTransitionHost = sharedTransitionHost,
                        actions = actions,
                    )

                    PlaylistDetailScrollContent(
                        uiState = uiState,
                        listState = listState,
                        actions = actions,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

@Composable
private fun PlaylistDetailScrollContent(
    uiState: PlaylistDetailUiState,
    listState: LazyListState,
    actions: PlaylistDetailScreenActions,
    modifier: Modifier = Modifier,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding =
            PaddingValues(
                top = PlaylistContentTopPadding,
                bottom = PlaylistContentBottomPadding + navBarBottom,
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.availableSubgenres.isNotEmpty()) {
            item(key = "playlist_subgenres", contentType = "playlist_subgenres") {
                PlaylistSubgenreFilterRow(
                    subgenres = uiState.availableSubgenres,
                    selectedSubgenre = uiState.selectedSubgenre,
                    onSelectSubgenre = { genre ->
                        actions.onAction(PlaylistDetailAction.SelectSubgenre(genre))
                    },
                )
            }
        }

        item(key = "playlist_songs_header", contentType = "playlist_songs_header") {
            PlaylistSongsHeaderRow(
                sortOrder = uiState.sortOrder,
                onCycleSortOrder = actions.onOpenSortSheet,
            )
        }

        val isReorderable =
            uiState.isEditable &&
                uiState.sortOrder == PlaylistSortOrder.CUSTOM_ORDER &&
                uiState.selectedSubgenre == null &&
                uiState.searchQuery.isBlank() &&
                uiState.tracks.size > 1
        item(key = "playlist_tracklist", contentType = "playlist_tracklist") {
            PlaylistTracklistSection(
                tracks = uiState.tracks,
                totalTrackCount = uiState.totalTrackCount,
                currentlyPlayingTrackId = uiState.currentlyPlayingTrackId,
                canReorder = isReorderable,
                onTrackClick = { trackId ->
                    actions.onAction(PlaylistDetailAction.PlayTrack(trackId))
                },
                onTrackMoreClick = actions.onOpenTrackOptions,
                onMoveTrack = { from, to ->
                    actions.onAction(PlaylistDetailAction.MoveTrack(from, to))
                },
                onAddSongs = actions.onOpenAddSongs,
            )
        }
    }
}
