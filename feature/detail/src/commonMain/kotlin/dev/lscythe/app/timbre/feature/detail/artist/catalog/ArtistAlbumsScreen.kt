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

package dev.lscythe.app.timbre.feature.detail.artist.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveGlyphTileColors
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_artist_discography_eyebrow
import dev.lscythe.app.timbre.core.i18n.detail_badge_new
import dev.lscythe.app.timbre.core.i18n.detail_cd_play_item
import dev.lscythe.app.timbre.core.i18n.detail_filter_chip_count
import dev.lscythe.app.timbre.core.i18n.detail_release_count_upper
import dev.lscythe.app.timbre.core.i18n.detail_section_albums
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.track.AlbumQuickPlayButton
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.artist.catalog.component.ArtistAlbumsFilterSheet
import dev.lscythe.app.timbre.feature.detail.artist.catalog.component.ArtistCatalogIdentityBanner
import dev.lscythe.app.timbre.feature.detail.artist.catalog.component.ArtistCatalogTopBar
import dev.lscythe.app.timbre.feature.detail.artist.labelRes
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import dev.lscythe.app.timbre.feature.detail.common.MaybeSkeletonWaveScope
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterButton
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogOutlineChip
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogViewMode
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogViewModeContent
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogViewModeToggle
import dev.lscythe.app.timbre.feature.detail.common.detailCatalogListSkeletonItems
import dev.lscythe.app.timbre.feature.detail.common.detailGridSkeletonItems
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val ALBUM_GRID_DECODE_PX = 384
private const val ALBUM_LIST_DECODE_PX = 192
private val AlbumsBottomPadding = 24.dp
private val AlbumListArtSize = 60.dp
private val NewBadgeBg = Color(0xE6141418)

@Composable
fun ArtistAlbumsScreen(
    uiState: ArtistCatalogUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onAction: (ArtistCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    var viewMode by rememberSaveable { mutableStateOf(CatalogViewMode.GRID) }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val isTopBarTitleVisible by
        remember(gridState, listState, viewMode) {
            derivedStateOf {
                if (viewMode == CatalogViewMode.GRID) {
                    gridState.firstVisibleItemIndex > 0
                } else {
                    listState.firstVisibleItemIndex > 0
                }
            }
        }
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }
    val snackbarBottomPadding = LocalSnackbarBottomPadding.current

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ArtistCatalogTopBar(
                title = stringResource(I18nRes.string.detail_section_albums),
                artistName = uiState.artistName,
                onNavigateBack = onNavigateBack,
                trailingContent = {},
                isTitleVisible = isTopBarTitleVisible,
            )

            CatalogViewModeContent(
                viewMode = viewMode,
                isLoading = uiState.isLoading,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { targetMode ->
                if (targetMode == CatalogViewMode.GRID) {
                    ArtistAlbumsGridContent(
                        uiState = uiState,
                        gridState = gridState,
                        viewMode = targetMode,
                        bottomPadding = AlbumsBottomPadding + snackbarBottomPadding,
                        sharedTransitionHost = sharedTransitionHost,
                        onSelectViewMode = { viewMode = it },
                        onOpenFilter = { isFilterSheetOpen = true },
                        onOpenAlbum = onOpenAlbum,
                        onAction = onAction,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    ArtistAlbumsListContent(
                        uiState = uiState,
                        listState = listState,
                        viewMode = targetMode,
                        bottomPadding = AlbumsBottomPadding + snackbarBottomPadding,
                        sharedTransitionHost = sharedTransitionHost,
                        onSelectViewMode = { viewMode = it },
                        onOpenFilter = { isFilterSheetOpen = true },
                        onOpenAlbum = onOpenAlbum,
                        onAction = onAction,
                        modifier = Modifier.fillMaxSize(),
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

    if (isFilterSheetOpen) {
        ArtistAlbumsFilterSheet(
            uiState = uiState,
            onAction = onAction,
            onDismiss = { isFilterSheetOpen = false },
        )
    }
}

@Composable
private fun ArtistAlbumsGridContent(
    uiState: ArtistCatalogUiState,
    gridState: LazyGridState,
    viewMode: CatalogViewMode,
    bottomPadding: Dp,
    sharedTransitionHost: SharedTransitionHost?,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    onOpenFilter: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onAction: (ArtistCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    TrackScrollJank(scrollableState = gridState, stateName = "artist_albums:grid")

    MaybeSkeletonWaveScope(isActive = uiState.isLoading) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            modifier = modifier,
            contentPadding =
                PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(
                key = "albums_header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "header",
            ) {
                ArtistAlbumsHeaderBlock(
                    uiState = uiState,
                    viewMode = viewMode,
                    horizontalPadding = 0.dp,
                    onSelectViewMode = onSelectViewMode,
                    onOpenFilter = onOpenFilter,
                    onAction = onAction,
                )
            }

            if (uiState.isLoading) {
                detailGridSkeletonItems()
            } else {
                items(
                    items = uiState.releases,
                    key = { release -> release.id.value },
                    contentType = { "artist_album_grid_tile" },
                ) { release ->
                    ArtistAlbumGridTile(
                        release = release,
                        isLatest = release.id == uiState.latestReleaseId,
                        sharedTransitionHost = sharedTransitionHost,
                        onClick = { onOpenAlbum(release.id) },
                        onQuickPlay = { onAction(ArtistCatalogAction.PlayRelease(release.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistAlbumsListContent(
    uiState: ArtistCatalogUiState,
    listState: LazyListState,
    viewMode: CatalogViewMode,
    bottomPadding: Dp,
    sharedTransitionHost: SharedTransitionHost?,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    onOpenFilter: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onAction: (ArtistCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    TrackScrollJank(scrollableState = listState, stateName = "artist_albums:list")

    MaybeSkeletonWaveScope(isActive = uiState.isLoading) {
        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "albums_header", contentType = "header") {
                ArtistAlbumsHeaderBlock(
                    uiState = uiState,
                    viewMode = viewMode,
                    horizontalPadding = 20.dp,
                    onSelectViewMode = onSelectViewMode,
                    onOpenFilter = onOpenFilter,
                    onAction = onAction,
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (uiState.isLoading) {
                detailCatalogListSkeletonItems()
            } else {
                items(
                    items = uiState.releases,
                    key = { release -> release.id.value },
                    contentType = { "artist_album_list_row" },
                ) { release ->
                    ArtistAlbumListRow(
                        release = release,
                        sharedTransitionHost = sharedTransitionHost,
                        onClick = { onOpenAlbum(release.id) },
                        onQuickPlay = { onAction(ArtistCatalogAction.PlayRelease(release.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistAlbumsHeaderBlock(
    uiState: ArtistCatalogUiState,
    viewMode: CatalogViewMode,
    horizontalPadding: Dp,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    onOpenFilter: () -> Unit,
    onAction: (ArtistCatalogAction) -> Unit,
) {
    val countLabel =
        pluralStringResource(
            I18nRes.plurals.detail_release_count_upper,
            uiState.releases.size,
            uiState.releases.size,
        )
    val hasCustomFilter =
        uiState.albumSortOrder != ArtistAlbumSortOrder.NEWEST ||
            uiState.discographyFilter != DiscographyFilter.ALL

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ArtistCatalogIdentityBanner(
            eyebrow = stringResource(I18nRes.string.detail_artist_discography_eyebrow),
            artistName = uiState.artistName,
            artworkUri = uiState.artworkUri,
            metaLine = uiState.albumsMetaLine,
            horizontalPadding = horizontalPadding,
        )

        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DiscographyFilter.entries.forEach { filter ->
                val count =
                    when (filter) {
                        DiscographyFilter.ALL -> uiState.totalReleaseCount
                        DiscographyFilter.ALBUMS -> uiState.albumReleaseCount
                        DiscographyFilter.SINGLES_AND_EPS -> uiState.singlesAndEpCount
                    }
                val isSelected = filter == uiState.discographyFilter
                CatalogOutlineChip(
                    label =
                        stringResource(
                            I18nRes.string.detail_filter_chip_count,
                            stringResource(filter.labelRes()),
                            count,
                        ),
                    isSelected = isSelected,
                    leadingDotColor =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                    onClick = { onAction(ArtistCatalogAction.SelectDiscographyFilter(filter)) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(uiState.albumSortOrder.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CatalogFilterButton(
                    onClick = onOpenFilter,
                    hasActiveFilter = hasCustomFilter,
                )
                CatalogViewModeToggle(
                    viewMode = viewMode,
                    onSelectViewMode = onSelectViewMode,
                )
            }
        }
    }
}

@Composable
private fun ArtistAlbumGridTile(
    release: ArtistReleaseUi,
    isLatest: Boolean,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val shape = rememberExpressiveShape(seed = release.title, role = ExpressiveShapeRole.ALBUM)
    val tileColors = rememberExpressiveGlyphTileColors(release.title)

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            TimbreArtwork(
                artworkUri = release.artworkUri,
                contentDescription = release.title,
                decodeSizePx = ALBUM_GRID_DECODE_PX,
                glyphSeed = release.title,
                shapeOverride = shape,
                containerColorOverride = tileColors.containerColor,
                glyphPaletteOverride =
                    GlyphPalette(
                        dotColor = tileColors.dotColor,
                        accentColor = tileColors.accentColor,
                    ),
                modifier =
                    Modifier.matchParentSize()
                        .sharedAlbumArtwork(
                            albumId = release.id.value,
                            host = sharedTransitionHost,
                        )
                        .clip(shape)
                        .indication(interactionSource = interactionSource, indication = ripple()),
            )
            if (isLatest) {
                Surface(
                    shape = CircleShape,
                    color = NewBadgeBg,
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                ) {
                    Text(
                        text = stringResource(I18nRes.string.detail_badge_new),
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            AlbumQuickPlayButton(
                contentDescription =
                    stringResource(I18nRes.string.detail_cd_play_item, release.title),
                onClick = onQuickPlay,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = release.title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = release.metaLine.asString(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ArtistAlbumListRow(
    release: ArtistReleaseUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val shape = rememberExpressiveShape(seed = release.title, role = ExpressiveShapeRole.ALBUM)
    val tileColors = rememberExpressiveGlyphTileColors(release.title)

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TimbreArtwork(
            artworkUri = release.artworkUri,
            contentDescription = release.title,
            decodeSizePx = ALBUM_LIST_DECODE_PX,
            glyphSeed = release.title,
            shapeOverride = shape,
            containerColorOverride = tileColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(dotColor = tileColors.dotColor, accentColor = tileColors.accentColor),
            modifier =
                Modifier.size(AlbumListArtSize)
                    .sharedAlbumArtwork(albumId = release.id.value, host = sharedTransitionHost),
        )
        val baseMetaLine = release.metaLine.asString()
        val listMetaLine =
            if (release.releaseYear != null) {
                val songCountLabel =
                    pluralStringResource(
                        I18nRes.plurals.detail_song_count_upper,
                        release.trackCount,
                        release.trackCount,
                    )
                "$baseMetaLine · $songCountLabel"
            } else {
                baseMetaLine
            }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = release.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listMetaLine,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AlbumQuickPlayButton(
            contentDescription = stringResource(I18nRes.string.detail_cd_play_item, release.title),
            onClick = onQuickPlay,
        )
    }
}
