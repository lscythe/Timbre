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

package dev.lscythe.app.timbre.feature.detail.library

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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_cd_play_item
import dev.lscythe.app.timbre.core.i18n.detail_eyebrow_your_collection
import dev.lscythe.app.timbre.core.i18n.detail_eyebrow_your_library
import dev.lscythe.app.timbre.core.i18n.detail_filter_chip_count
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_sort
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_type
import dev.lscythe.app.timbre.core.i18n.detail_filter_show_releases
import dev.lscythe.app.timbre.core.i18n.detail_filter_title_albums
import dev.lscythe.app.timbre.core.i18n.detail_library_albums_search_placeholder
import dev.lscythe.app.timbre.core.i18n.detail_library_all_albums_title
import dev.lscythe.app.timbre.core.i18n.detail_release_count_upper
import dev.lscythe.app.timbre.core.i18n.detail_section_albums
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.resources.icons.Album
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.track.AlbumQuickPlayButton
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.artist.labelRes
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import dev.lscythe.app.timbre.feature.detail.common.DetailExpandingSearchTopBarRow
import dev.lscythe.app.timbre.feature.detail.common.MaybeSkeletonWaveScope
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterButton
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSegmentSection
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSheet
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogOutlineChip
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogTopBarTitle
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogViewMode
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogViewModeContent
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogViewModeToggle
import dev.lscythe.app.timbre.feature.detail.common.detailCatalogListSkeletonItems
import dev.lscythe.app.timbre.feature.detail.common.detailGridSkeletonItems
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val LIBRARY_ALBUM_GRID_DECODE_PX = 384
private const val LIBRARY_ALBUM_LIST_DECODE_PX = 192
private val AlbumsBannerBadgeSize = 64.dp
private val AlbumsListArtSize = 60.dp
private val AlbumsBottomPadding = 24.dp

@Composable
fun LibraryAllAlbumsScreen(
    uiState: LibraryCatalogUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onAction: (LibraryCatalogAction) -> Unit,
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
    var isSearchOpen by rememberSaveable { mutableStateOf(uiState.albumSearchQuery.isNotEmpty()) }
    var isFilterOpen by rememberSaveable { mutableStateOf(false) }
    val isSearchVisible = isSearchOpen || uiState.albumSearchQuery.isNotEmpty()
    val snackbarBottomPadding = LocalSnackbarBottomPadding.current

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailExpandingSearchTopBarRow(
                isSearchOpen = isSearchVisible,
                query = uiState.albumSearchQuery,
                placeholder =
                    stringResource(I18nRes.string.detail_library_albums_search_placeholder),
                onQueryChange = { q -> onAction(LibraryCatalogAction.UpdateAlbumSearch(q)) },
                onOpenSearch = { isSearchOpen = true },
                onCloseSearch = {
                    onAction(LibraryCatalogAction.UpdateAlbumSearch(""))
                    isSearchOpen = false
                },
                onNavigateBack = onNavigateBack,
                modifier =
                    Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                CatalogTopBarTitle(
                    title = stringResource(I18nRes.string.detail_section_albums),
                    subtitle = stringResource(I18nRes.string.detail_eyebrow_your_library),
                    isVisible = isTopBarTitleVisible,
                )
            }

            CatalogViewModeContent(
                viewMode = viewMode,
                isLoading = uiState.isLoading,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { targetMode ->
                if (targetMode == CatalogViewMode.GRID) {
                    LibraryAlbumsGrid(
                        uiState = uiState,
                        gridState = gridState,
                        viewMode = targetMode,
                        bottomPadding = AlbumsBottomPadding + snackbarBottomPadding,
                        sharedTransitionHost = sharedTransitionHost,
                        onSelectViewMode = { viewMode = it },
                        onOpenFilter = { isFilterOpen = true },
                        onOpenAlbum = onOpenAlbum,
                        onAction = onAction,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LibraryAlbumsList(
                        uiState = uiState,
                        listState = listState,
                        viewMode = targetMode,
                        bottomPadding = AlbumsBottomPadding + snackbarBottomPadding,
                        sharedTransitionHost = sharedTransitionHost,
                        onSelectViewMode = { viewMode = it },
                        onOpenFilter = { isFilterOpen = true },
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

    if (isFilterOpen) {
        LibraryAllAlbumsFilterSheet(
            uiState = uiState,
            onAction = onAction,
            onDismiss = { isFilterOpen = false },
        )
    }
}

@Composable
private fun LibraryAlbumsGrid(
    uiState: LibraryCatalogUiState,
    gridState: LazyGridState,
    viewMode: CatalogViewMode,
    bottomPadding: Dp,
    sharedTransitionHost: SharedTransitionHost?,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    onOpenFilter: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onAction: (LibraryCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    TrackScrollJank(scrollableState = gridState, stateName = "library_all_albums:grid")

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
                key = "lib_albums_header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "hdr",
            ) {
                LibraryAlbumsHeaderBlock(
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
                    contentType = { "library_album_grid_tile" },
                ) { release ->
                    LibraryAlbumGridTile(
                        release = release,
                        sharedTransitionHost = sharedTransitionHost,
                        onClick = { onOpenAlbum(release.id) },
                        onQuickPlay = { onAction(LibraryCatalogAction.PlayAlbum(release.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryAlbumsList(
    uiState: LibraryCatalogUiState,
    listState: LazyListState,
    viewMode: CatalogViewMode,
    bottomPadding: Dp,
    sharedTransitionHost: SharedTransitionHost?,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    onOpenFilter: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onAction: (LibraryCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    TrackScrollJank(scrollableState = listState, stateName = "library_all_albums:list")

    MaybeSkeletonWaveScope(isActive = uiState.isLoading) {
        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "lib_albums_header", contentType = "hdr") {
                LibraryAlbumsHeaderBlock(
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
                    contentType = { "library_album_list_row" },
                ) { release ->
                    LibraryAlbumListRow(
                        release = release,
                        sharedTransitionHost = sharedTransitionHost,
                        onClick = { onOpenAlbum(release.id) },
                        onQuickPlay = { onAction(LibraryCatalogAction.PlayAlbum(release.id)) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryAlbumsHeaderBlock(
    uiState: LibraryCatalogUiState,
    viewMode: CatalogViewMode,
    horizontalPadding: Dp,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    onOpenFilter: () -> Unit,
    onAction: (LibraryCatalogAction) -> Unit,
) {
    val countLabel =
        pluralStringResource(
            I18nRes.plurals.detail_release_count_upper,
            uiState.releases.size,
            uiState.releases.size,
        )
    val hasCustom =
        uiState.albumSort != LibraryCatalogAlbumSort.RECENT ||
            uiState.albumFilter != DiscographyFilter.ALL
    val badgeShape = MaterialShapes.Cookie9Sided.toShape()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(AlbumsBannerBadgeSize)
                        .clip(badgeShape)
                        .background(MaterialTheme.colorScheme.onSurface),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Album,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(I18nRes.string.detail_eyebrow_your_collection),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(I18nRes.string.detail_library_all_albums_title),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = uiState.albumsMetaLine.asString(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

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
                val isSelected = filter == uiState.albumFilter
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
                    onClick = { onAction(LibraryCatalogAction.SelectAlbumFilter(filter)) },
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
                    text = stringResource(uiState.albumSort.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CatalogFilterButton(onClick = onOpenFilter, hasActiveFilter = hasCustom)
                CatalogViewModeToggle(
                    viewMode = viewMode,
                    onSelectViewMode = onSelectViewMode,
                )
            }
        }
    }
}

@Composable
private fun LibraryAlbumGridTile(
    release: ArtistReleaseUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val shape = rememberExpressiveShape(seed = release.title, role = ExpressiveShapeRole.ALBUM)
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
                decodeSizePx = LIBRARY_ALBUM_GRID_DECODE_PX,
                glyphSeed = release.title,
                shapeOverride = shape,
                modifier =
                    Modifier.fillMaxSize()
                        .sharedAlbumArtwork(
                            albumId = release.id.value,
                            host = sharedTransitionHost,
                        )
                        .clip(shape)
                        .indication(interactionSource = interactionSource, indication = ripple()),
            )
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
private fun LibraryAlbumListRow(
    release: ArtistReleaseUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val shape = rememberExpressiveShape(seed = release.title, role = ExpressiveShapeRole.ALBUM)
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
            decodeSizePx = LIBRARY_ALBUM_LIST_DECODE_PX,
            glyphSeed = release.title,
            shapeOverride = shape,
            modifier =
                Modifier.size(AlbumsListArtSize)
                    .sharedAlbumArtwork(albumId = release.id.value, host = sharedTransitionHost),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = release.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = release.metaLine.asString(),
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

@Composable
private fun LibraryAllAlbumsFilterSheet(
    uiState: LibraryCatalogUiState,
    onAction: (LibraryCatalogAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val sortLabels =
        LibraryCatalogAlbumSort.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    val typeLabels =
        DiscographyFilter.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    CatalogFilterSheet(
        title = stringResource(I18nRes.string.detail_filter_title_albums),
        ctaLabel =
            pluralStringResource(
                I18nRes.plurals.detail_filter_show_releases,
                uiState.releases.size,
                uiState.releases.size,
            ),
        onReset = {
            if (uiState.albumSort != LibraryCatalogAlbumSort.RECENT) {
                onAction(LibraryCatalogAction.SelectAlbumSort(LibraryCatalogAlbumSort.RECENT))
            }
            if (uiState.albumFilter != DiscographyFilter.ALL) {
                onAction(LibraryCatalogAction.SelectAlbumFilter(DiscographyFilter.ALL))
            }
        },
        onDismiss = onDismiss,
    ) {
        CatalogFilterSegmentSection(
            eyebrow = stringResource(I18nRes.string.detail_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.albumSort.ordinal,
            onSelect = { idx ->
                onAction(LibraryCatalogAction.SelectAlbumSort(LibraryCatalogAlbumSort.entries[idx]))
            },
        )
        CatalogFilterSegmentSection(
            eyebrow = stringResource(I18nRes.string.detail_filter_section_type),
            labels = typeLabels,
            selectedIndex = uiState.albumFilter.ordinal,
            onSelect = { idx ->
                onAction(LibraryCatalogAction.SelectAlbumFilter(DiscographyFilter.entries[idx]))
            },
        )
    }
}
