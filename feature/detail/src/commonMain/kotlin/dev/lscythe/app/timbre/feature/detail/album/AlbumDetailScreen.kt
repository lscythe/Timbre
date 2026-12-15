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

package dev.lscythe.app.timbre.feature.detail.album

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_album_not_found_message
import dev.lscythe.app.timbre.core.i18n.detail_album_not_found_title
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.album.component.AlbumCollapsingToolbar
import dev.lscythe.app.timbre.feature.detail.album.component.AlbumReleaseFooter
import dev.lscythe.app.timbre.feature.detail.album.component.AlbumTracklistSection
import dev.lscythe.app.timbre.feature.detail.album.component.MoreByArtistSection
import dev.lscythe.app.timbre.feature.detail.album.component.rememberAlbumCollapsingToolbarState
import dev.lscythe.app.timbre.feature.detail.common.DetailLoadingHeroPlaceholder
import dev.lscythe.app.timbre.feature.detail.common.component.DetailNotFoundState
import org.jetbrains.compose.resources.stringResource

private val AlbumContentTopPadding = 16.dp
private val AlbumContentBottomPadding = 104.dp
private val AlbumLoadingHeroHeight = 468.dp

@Immutable
data class AlbumDetailScreenActions(
    val onNavigateBack: () -> Unit,
    val onAction: (AlbumDetailAction) -> Unit,
    val onOpenOptions: () -> Unit,
    val onOpenTrackOptions: (TrackUi) -> Unit = {},
    val onOpenArtist: (() -> Unit)?,
    val onOpenAlbum: (AlbumId) -> Unit,
)

@Composable
fun AlbumDetailScreen(
    uiState: AlbumDetailUiState,
    snackbarHostState: SnackbarHostState,
    actions: AlbumDetailScreenActions,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val listState = rememberLazyListState()
    val toolbarState = rememberAlbumCollapsingToolbarState()
    TrackScrollJank(scrollableState = listState, stateName = "album_detail:scroll")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            uiState.isLoading -> {
                DetailLoadingHeroPlaceholder(heroHeight = AlbumLoadingHeroHeight)
            }
            !uiState.isFound -> {
                DetailNotFoundState(
                    title = stringResource(I18nRes.string.detail_album_not_found_title),
                    message = stringResource(I18nRes.string.detail_album_not_found_message),
                    onNavigateBack = actions.onNavigateBack,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            else -> {
                Column(
                    modifier =
                        Modifier.fillMaxSize().nestedScroll(toolbarState.nestedScrollConnection),
                ) {
                    AlbumCollapsingToolbar(
                        uiState = uiState,
                        toolbarState = toolbarState,
                        sharedTransitionHost = sharedTransitionHost,
                        actions = actions,
                    )

                    AlbumDetailScrollContent(
                        uiState = uiState,
                        listState = listState,
                        actions = actions,
                        sharedTransitionHost = sharedTransitionHost,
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
private fun AlbumDetailScrollContent(
    uiState: AlbumDetailUiState,
    listState: LazyListState,
    actions: AlbumDetailScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding =
            PaddingValues(
                top = AlbumContentTopPadding,
                bottom = AlbumContentBottomPadding + navBarBottom,
            ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(key = "album_tracklist", contentType = "album_tracklist") {
            AlbumTracklistSection(
                tracks = uiState.tracks,
                currentlyPlayingTrackId = uiState.currentlyPlayingTrackId,
                onTrackClick = { trackId ->
                    actions.onAction(AlbumDetailAction.PlayTrack(trackId))
                },
                onTrackMoreClick = actions.onOpenTrackOptions,
            )
        }

        item(key = "album_release_footer", contentType = "album_release_footer") {
            AlbumReleaseFooter(
                primaryLine = uiState.releaseFooterPrimary.asString(),
                secondaryLine = uiState.releaseFooterSecondary.asString(),
            )
        }

        if (uiState.moreByArtist.isNotEmpty()) {
            item(key = "album_more_by_artist", contentType = "album_more_by_artist") {
                MoreByArtistSection(
                    artistName = uiState.artistName,
                    releases = uiState.moreByArtist,
                    sharedTransitionHost = sharedTransitionHost,
                    onSeeAll = actions.onOpenArtist,
                    onOpenAlbum = actions.onOpenAlbum,
                    onQuickPlayAlbum = { albumId ->
                        actions.onAction(AlbumDetailAction.PlayRelatedAlbum(albumId))
                    },
                )
            }
        }
    }
}
