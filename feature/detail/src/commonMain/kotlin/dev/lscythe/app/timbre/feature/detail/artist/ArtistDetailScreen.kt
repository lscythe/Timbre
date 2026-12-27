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

package dev.lscythe.app.timbre.feature.detail.artist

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
import dev.lscythe.app.timbre.core.i18n.detail_artist_not_found_message
import dev.lscythe.app.timbre.core.i18n.detail_artist_not_found_title
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistBiographySection
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistCollapsingToolbar
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistDiscographySection
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistFansAlsoLikeSection
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistGenreMapCard
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistLatestReleaseCard
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistPopularSection
import dev.lscythe.app.timbre.feature.detail.artist.component.rememberArtistCollapsingToolbarState
import dev.lscythe.app.timbre.feature.detail.common.DetailLoadingHeroPlaceholder
import dev.lscythe.app.timbre.feature.detail.common.component.DetailNotFoundState
import org.jetbrains.compose.resources.stringResource

private val ArtistContentTopPadding = 22.dp
private val ArtistContentBottomPadding = 24.dp
private val ArtistLoadingHeroHeight = 428.dp

@Immutable
data class ArtistDetailScreenActions(
    val onNavigateBack: () -> Unit,
    val onAction: (ArtistDetailAction) -> Unit,
    val onOpenOptions: () -> Unit,
    val onOpenTrackOptions: (TrackUi) -> Unit = {},
    val onOpenArtist: (ArtistUi) -> Unit,
    val onOpenAlbum: (AlbumId) -> Unit,
    val onOpenAllSongs: () -> Unit = {},
    val onOpenAllAlbums: () -> Unit = {},
)

private enum class ArtistDetailStage {
    LOADING,
    NOT_FOUND,
    CONTENT,
}

@Composable
fun ArtistDetailScreen(
    uiState: ArtistDetailUiState,
    snackbarHostState: SnackbarHostState,
    actions: ArtistDetailScreenActions,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val listState = rememberLazyListState()
    val toolbarState = rememberArtistCollapsingToolbarState()
    TrackScrollJank(scrollableState = listState, stateName = "artist_detail:scroll")
    val stage =
        when {
            uiState.isLoading -> {
                ArtistDetailStage.LOADING
            }
            !uiState.isFound -> {
                ArtistDetailStage.NOT_FOUND
            }
            else -> {
                ArtistDetailStage.CONTENT
            }
        }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = skeletonToContentTransitionSpec(),
            label = "artist_detail_stage",
            modifier = Modifier.fillMaxSize(),
        ) { targetStage ->
            when (targetStage) {
                ArtistDetailStage.LOADING -> {
                    DetailLoadingHeroPlaceholder(
                        heroHeight = ArtistLoadingHeroHeight,
                        isCircularArtwork = true,
                    )
                }
                ArtistDetailStage.NOT_FOUND -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        DetailNotFoundState(
                            title = stringResource(I18nRes.string.detail_artist_not_found_title),
                            message =
                                stringResource(I18nRes.string.detail_artist_not_found_message),
                            onNavigateBack = actions.onNavigateBack,
                        )
                    }
                }
                ArtistDetailStage.CONTENT -> {
                    Column(
                        modifier =
                            Modifier.fillMaxSize()
                                .nestedScroll(toolbarState.nestedScrollConnection),
                    ) {
                        ArtistCollapsingToolbar(
                            uiState = uiState,
                            toolbarState = toolbarState,
                            sharedTransitionHost = sharedTransitionHost,
                            onNavigateBack = actions.onNavigateBack,
                            onPlayAll = { actions.onAction(ArtistDetailAction.PlayAll) },
                            onToggleFollow = { actions.onAction(ArtistDetailAction.ToggleFollow) },
                            onOpenOptions = actions.onOpenOptions,
                        )

                        ArtistDetailScrollContent(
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
private fun ArtistDetailScrollContent(
    uiState: ArtistDetailUiState,
    listState: LazyListState,
    actions: ArtistDetailScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    val snackbarBottomPadding = LocalSnackbarBottomPadding.current
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding =
            PaddingValues(
                top = ArtistContentTopPadding,
                bottom = ArtistContentBottomPadding + snackbarBottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        item(key = "artist_popular", contentType = "artist_popular") {
            ArtistPopularSection(
                tracks = uiState.popularTracks,
                showSeeAll = uiState.hasMorePopularSongs,
                currentlyPlayingTrackId = uiState.currentlyPlayingTrackId,
                onTrackClick = { trackId ->
                    actions.onAction(ArtistDetailAction.PlayTrack(trackId))
                },
                onTrackMoreClick = actions.onOpenTrackOptions,
                onSeeAllSongs = actions.onOpenAllSongs,
            )
        }

        val latest = uiState.latestRelease
        if (latest != null) {
            item(key = "artist_latest_release", contentType = "artist_latest_release") {
                ArtistLatestReleaseCard(
                    release = latest,
                    onClick = { actions.onOpenAlbum(latest.id) },
                )
            }
        }

        if (uiState.latestRelease != null || uiState.discography.isNotEmpty()) {
            item(key = "artist_discography", contentType = "artist_discography") {
                ArtistDiscographySection(
                    releases = uiState.discography,
                    showSeeAll = uiState.hasMoreReleases,
                    selectedFilter = uiState.discographyFilter,
                    onSelectFilter = { filter ->
                        actions.onAction(ArtistDetailAction.SelectDiscographyFilter(filter))
                    },
                    onReleaseClick = actions.onOpenAlbum,
                    onQuickPlayRelease = { albumId ->
                        actions.onAction(ArtistDetailAction.PlayRelease(albumId))
                    },
                    onSeeAllAlbums = actions.onOpenAllAlbums,
                    sharedTransitionHost = sharedTransitionHost,
                )
            }
        }

        item(key = "artist_genre_map", contentType = "artist_genre_map") {
            ArtistGenreMapCard(
                artistName = uiState.artistName,
                clusterLabel = uiState.genreMapClusterLabel,
                onOpenMap = { actions.onAction(ArtistDetailAction.OpenGenreMap) },
            )
        }

        if (uiState.relatedArtists.isNotEmpty()) {
            item(key = "artist_fans_also_like", contentType = "artist_fans_also_like") {
                ArtistFansAlsoLikeSection(
                    relatedArtists = uiState.relatedArtists,
                    sharedTransitionHost = sharedTransitionHost,
                    onArtistClick = actions.onOpenArtist,
                )
            }
        }

        item(key = "artist_biography", contentType = "artist_biography") {
            ArtistBiographySection(
                artistName = uiState.artistName,
                biography = uiState.biography,
            )
        }
    }
}
