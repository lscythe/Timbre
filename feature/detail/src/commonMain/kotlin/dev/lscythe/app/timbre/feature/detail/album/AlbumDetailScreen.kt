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

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import dev.lscythe.app.timbre.core.designsystem.motion.skeletonToContentTransitionSpec
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_album_not_found_message
import dev.lscythe.app.timbre.core.i18n.detail_album_not_found_title
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.detail.album.component.AlbumCollapsingToolbar
import dev.lscythe.app.timbre.feature.detail.album.component.AlbumReleaseFooter
import dev.lscythe.app.timbre.feature.detail.album.component.MoreByArtistSection
import dev.lscythe.app.timbre.feature.detail.album.component.albumTracklistItems
import dev.lscythe.app.timbre.feature.detail.album.component.rememberAlbumCollapsingToolbarState
import dev.lscythe.app.timbre.feature.detail.common.DetailLoadingHeroPlaceholder
import dev.lscythe.app.timbre.feature.detail.common.component.DetailNotFoundState
import org.jetbrains.compose.resources.stringResource

private val AlbumContentTopPadding = 16.dp
private val AlbumContentBottomPadding = 24.dp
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

private enum class AlbumDetailStage {
    LOADING,
    NOT_FOUND,
    CONTENT,
}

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
    val stage =
        when {
            uiState.isLoading -> {
                AlbumDetailStage.LOADING
            }
            !uiState.isFound -> {
                AlbumDetailStage.NOT_FOUND
            }
            else -> {
                AlbumDetailStage.CONTENT
            }
        }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = skeletonToContentTransitionSpec(),
            label = "album_detail_stage",
            modifier = Modifier.fillMaxSize(),
        ) { targetStage ->
            when (targetStage) {
                AlbumDetailStage.LOADING -> {
                    DetailLoadingHeroPlaceholder(heroHeight = AlbumLoadingHeroHeight)
                }
                AlbumDetailStage.NOT_FOUND -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        DetailNotFoundState(
                            title = stringResource(I18nRes.string.detail_album_not_found_title),
                            message = stringResource(I18nRes.string.detail_album_not_found_message),
                            onNavigateBack = actions.onNavigateBack,
                        )
                    }
                }
                AlbumDetailStage.CONTENT -> {
                    Column(
                        modifier =
                            Modifier.fillMaxSize()
                                .nestedScroll(toolbarState.nestedScrollConnection),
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
    val snackbarBottomPadding = LocalSnackbarBottomPadding.current
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding =
            PaddingValues(
                top = AlbumContentTopPadding,
                bottom = AlbumContentBottomPadding + snackbarBottomPadding,
            ),
        verticalArrangement = Arrangement.Top,
    ) {
        albumTracklistItems(
            tracks = uiState.tracks,
            currentlyPlayingTrackId = uiState.currentlyPlayingTrackId,
            onTrackClick = { trackId -> actions.onAction(AlbumDetailAction.PlayTrack(trackId)) },
            onTrackMoreClick = actions.onOpenTrackOptions,
        )

        item(key = "album_release_footer", contentType = "album_release_footer") {
            AlbumReleaseFooter(
                primaryLine = uiState.releaseFooterPrimary.asString(),
                secondaryLine = uiState.releaseFooterSecondary.asString(),
                modifier = Modifier.padding(top = 24.dp),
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
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
    }
}
