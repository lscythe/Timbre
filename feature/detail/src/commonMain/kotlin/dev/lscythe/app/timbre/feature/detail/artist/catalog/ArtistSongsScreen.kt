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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.resources.icons.Download
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.GlyphPalette
import dev.lscythe.app.timbre.core.ui.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.TrackMoreVertButton
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.artist.catalog.component.ArtistCatalogIdentityBanner
import dev.lscythe.app.timbre.feature.detail.artist.catalog.component.ArtistSongsFilterSheet
import dev.lscythe.app.timbre.feature.detail.common.DetailExpandingSearchTopBarRow
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterButton
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogTopBarTitle
import dev.lscythe.app.timbre.feature.detail.common.formatDetailCountLabel

private const val SONG_ROW_ARTWORK_DECODE_PX = 144
private val SongsActionHeight = 48.dp
private val SongArtworkSize = 46.dp
private val SongArtworkCorner = 12.dp
private val SongsBottomPadding = 104.dp

@Composable
fun ArtistSongsScreen(
    uiState: ArtistCatalogUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenTrackOptions: (TrackUi) -> Unit,
    onAction: (ArtistCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var isSearchOpen by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }
    val isSearchVisible = isSearchOpen || uiState.searchQuery.isNotEmpty()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    TrackScrollJank(scrollableState = listState, stateName = "artist_songs:scroll")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailExpandingSearchTopBarRow(
                isSearchOpen = isSearchVisible,
                query = uiState.searchQuery,
                placeholder = "Search ${uiState.artistName} songs",
                onQueryChange = { query ->
                    onAction(ArtistCatalogAction.UpdateSearchQuery(query))
                },
                onOpenSearch = { isSearchOpen = true },
                onCloseSearch = {
                    onAction(ArtistCatalogAction.UpdateSearchQuery(""))
                    isSearchOpen = false
                },
                onNavigateBack = onNavigateBack,
                modifier =
                    Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                CatalogTopBarTitle(title = "Songs", subtitle = uiState.artistName)
            }

            ArtistSongsList(
                uiState = uiState,
                listState = listState,
                bottomPadding = SongsBottomPadding + navBarBottom,
                onOpenFilter = { isFilterSheetOpen = true },
                onOpenTrackOptions = onOpenTrackOptions,
                onAction = onAction,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }

    if (isFilterSheetOpen) {
        ArtistSongsFilterSheet(
            uiState = uiState,
            onAction = onAction,
            onDismiss = { isFilterSheetOpen = false },
        )
    }
}

@Composable
private fun ArtistSongsList(
    uiState: ArtistCatalogUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    onOpenFilter: () -> Unit,
    onOpenTrackOptions: (TrackUi) -> Unit,
    onAction: (ArtistCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
    ) {
        item(key = "songs_banner", contentType = "banner") {
            ArtistCatalogIdentityBanner(
                eyebrow = "ALL SONGS BY",
                artistName = uiState.artistName,
                artworkUri = uiState.artworkUri,
                metaLine = uiState.songsMetaLine,
            )
            Spacer(modifier = Modifier.height(16.dp))
            ArtistSongsActionRow(
                isDownloadVisible = !uiState.isAllLocal && uiState.totalSongCount > 0,
                onPlayAll = { onAction(ArtistCatalogAction.PlayAllSongs) },
                onShuffle = { onAction(ArtistCatalogAction.ShuffleAllSongs) },
                onDownload = { onAction(ArtistCatalogAction.DownloadAllSongs) },
            )
            Spacer(modifier = Modifier.height(16.dp))
            ArtistSongsControlsBar(uiState = uiState, onOpenFilter = onOpenFilter)
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (uiState.songs.isEmpty() && !uiState.isLoading) {
            item(key = "songs_empty", contentType = "empty") {
                Text(
                    text = "No matching songs found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                )
            }
        } else {
            itemsIndexed(
                items = uiState.songs,
                key = { _, item -> item.track.id.value },
                contentType = { _, _ -> "artist_song_row" },
            ) { index, item ->
                ArtistCatalogSongEntry(
                    item = item,
                    isCurrent = item.track.id == uiState.currentlyPlayingTrackId,
                    showDivider = index < uiState.songs.lastIndex,
                    onClick = { onAction(ArtistCatalogAction.PlaySong(item.track.id)) },
                    onMoreClick = { onOpenTrackOptions(item.track) },
                )
            }
        }
    }
}

@Composable
private fun ArtistSongsActionRow(
    isDownloadVisible: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onDownload: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onPlayAll,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier.weight(1f).height(SongsActionHeight),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "PLAY ALL",
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                )
            }
        }

        Surface(
            onClick = onShuffle,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).height(SongsActionHeight),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = TimbreIcons.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = "SHUFFLE",
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                )
            }
        }

        if (isDownloadVisible) {
            Surface(
                onClick = onDownload,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(SongsActionHeight),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = TimbreIcons.Download,
                        contentDescription = "Download all songs",
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistSongsControlsBar(
    uiState: ArtistCatalogUiState,
    onOpenFilter: () -> Unit,
) {
    val countLabel = formatDetailCountLabel(uiState.songs.size, "SONG", "SONGS")
    val activeFilterSummary = buildList {
        add(uiState.songSortOrder.label)
        if (uiState.isLikedOnly) add("LIKED")
    }
        .joinToString(separator = " · ")
    val hasCustomFilter =
        uiState.songSortOrder != ArtistSongSortOrder.POPULAR || uiState.isLikedOnly

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = activeFilterSummary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        CatalogFilterButton(onClick = onOpenFilter, hasActiveFilter = hasCustomFilter)
    }
}

@Composable
private fun ArtistCatalogSongEntry(
    item: ArtistCatalogSongUi,
    isCurrent: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        if (item.albumGroupHeader != null) {
            Text(
                text = item.albumGroupHeader,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
            )
        }
        ArtistCatalogSongRow(
            item = item,
            isCurrent = isCurrent,
            onClick = onClick,
            onMoreClick = onMoreClick,
        )
        if (showDivider) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 0.75.dp,
            )
        }
    }
}

@Composable
private fun ArtistCatalogSongRow(
    item: ArtistCatalogSongUi,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val isDark = LocalTimbreDarkTheme.current
    val tileColors =
        remember(item.track.glyphSeed, isDark) {
            expressiveGlyphTileColorsFor(seed = item.track.glyphSeed, isDarkTheme = isDark)
        }
    val activeColor = MaterialTheme.colorScheme.primary

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.rank.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(26.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        TimbreArtwork(
            artworkUri = item.track.artworkUri,
            contentDescription = item.track.title,
            decodeSizePx = SONG_ROW_ARTWORK_DECODE_PX,
            glyphSeed = item.track.glyphSeed,
            shapeOverride = RoundedCornerShape(SongArtworkCorner),
            containerColorOverride = tileColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(dotColor = tileColors.dotColor, accentColor = tileColors.accentColor),
            modifier = Modifier.size(SongArtworkSize),
        )
        Spacer(modifier = Modifier.width(12.dp))
        ArtistCatalogSongTextColumn(
            item = item,
            isCurrent = isCurrent,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        ArtistCatalogSongMetaTrailing(
            formattedPlayCount = item.formattedPlayCount,
            formattedDuration = item.track.formattedDuration,
            title = item.track.title,
            onMoreClick = onMoreClick,
        )
    }
}

@Composable
private fun ArtistCatalogSongTextColumn(
    item: ArtistCatalogSongUi,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = item.track.title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (item.track.isFavorite) {
                Icon(
                    imageVector = TimbreIcons.HeartFilled,
                    contentDescription = "Liked",
                    tint = activeColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = item.albumSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtistCatalogSongMetaTrailing(
    formattedPlayCount: String?,
    formattedDuration: String,
    title: String,
    onMoreClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (formattedPlayCount != null) {
            Text(
                text = formattedPlayCount,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TrackMoreVertButton(
            contentDescription = "More options for $title",
            onClick = onMoreClick,
        )
    }
}
