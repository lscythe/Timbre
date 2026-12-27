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

package dev.lscythe.app.timbre.feature.detail.liked

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.motion.skeletonToContentTransitionSpec
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveGlyphTileColors
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_action_play_all
import dev.lscythe.app.timbre.core.i18n.detail_action_shuffle
import dev.lscythe.app.timbre.core.i18n.detail_cd_download_liked_songs
import dev.lscythe.app.timbre.core.i18n.detail_cd_liked_songs
import dev.lscythe.app.timbre.core.i18n.detail_cd_more_options_for_track
import dev.lscythe.app.timbre.core.i18n.detail_eyebrow_your_collection
import dev.lscythe.app.timbre.core.i18n.detail_eyebrow_your_library
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_sort
import dev.lscythe.app.timbre.core.i18n.detail_filter_show_songs
import dev.lscythe.app.timbre.core.i18n.detail_liked_empty_collection
import dev.lscythe.app.timbre.core.i18n.detail_liked_empty_search
import dev.lscythe.app.timbre.core.i18n.detail_liked_search_placeholder
import dev.lscythe.app.timbre.core.i18n.detail_liked_title
import dev.lscythe.app.timbre.core.i18n.detail_liked_title_upper
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.resources.icons.Download
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMoreVertButton
import dev.lscythe.app.timbre.feature.detail.common.DetailExpandingSearchTopBarRow
import dev.lscythe.app.timbre.feature.detail.common.MaybeSkeletonWaveScope
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterButton
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSegmentSection
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSheet
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogTopBarTitle
import dev.lscythe.app.timbre.feature.detail.common.detailTrackSkeletonItems
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val LIKED_ROW_ARTWORK_DECODE_PX = 144
private val LikedBannerAvatarSize = 64.dp
private val LikedActionHeight = 48.dp
private val LikedSongArtworkSize = 46.dp
private val LikedSongArtworkCorner = 12.dp
private val LikedBottomPadding = 24.dp

@Composable
fun LikedSongsScreen(
    uiState: LikedSongsUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenTrackOptions: (TrackUi) -> Unit,
    onAction: (LikedSongsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val isTopBarTitleVisible by
        remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    var isSearchOpen by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }
    val isSearchVisible = isSearchOpen || uiState.searchQuery.isNotEmpty()
    val snackbarBottomPadding = LocalSnackbarBottomPadding.current
    TrackScrollJank(scrollableState = listState, stateName = "liked_songs:scroll")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailExpandingSearchTopBarRow(
                isSearchOpen = isSearchVisible,
                query = uiState.searchQuery,
                placeholder = stringResource(I18nRes.string.detail_liked_search_placeholder),
                onQueryChange = { query -> onAction(LikedSongsAction.UpdateSearchQuery(query)) },
                onOpenSearch = { isSearchOpen = true },
                onCloseSearch = {
                    onAction(LikedSongsAction.UpdateSearchQuery(""))
                    isSearchOpen = false
                },
                onNavigateBack = onNavigateBack,
                modifier =
                    Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                CatalogTopBarTitle(
                    title = stringResource(I18nRes.string.detail_liked_title),
                    subtitle = stringResource(I18nRes.string.detail_eyebrow_your_library),
                    isVisible = isTopBarTitleVisible,
                )
            }

            LikedSongsList(
                uiState = uiState,
                listState = listState,
                bottomPadding = LikedBottomPadding + snackbarBottomPadding,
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
        LikedSongsFilterSheet(
            uiState = uiState,
            onAction = onAction,
            onDismiss = { isFilterSheetOpen = false },
        )
    }
}

@Composable
private fun LikedSongsList(
    uiState: LikedSongsUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    onOpenFilter: () -> Unit,
    onOpenTrackOptions: (TrackUi) -> Unit,
    onAction: (LikedSongsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    MaybeSkeletonWaveScope(isActive = uiState.isLoading) {
        AnimatedContent(
            targetState = uiState.isLoading,
            transitionSpec = skeletonToContentTransitionSpec(),
            label = "liked_songs_loading",
            modifier = modifier,
        ) { loading ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
            ) {
                item(key = "liked_banner", contentType = "banner") {
                    LikedSongsIdentityBanner(metaLine = uiState.metaLine)
                    Spacer(modifier = Modifier.height(16.dp))
                    LikedSongsActionRow(
                        isDownloadVisible = !uiState.isAllLocal && uiState.totalSongCount > 0,
                        onPlayAll = { onAction(LikedSongsAction.PlayAll) },
                        onShuffle = { onAction(LikedSongsAction.ShuffleAll) },
                        onDownload = { onAction(LikedSongsAction.DownloadAll) },
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LikedSongsSubHeader(uiState = uiState, onOpenFilter = onOpenFilter)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                when {
                    loading -> {
                        detailTrackSkeletonItems()
                    }
                    uiState.songs.isEmpty() -> {
                        item(key = "liked_empty", contentType = "empty") {
                            val emptyText =
                                stringResource(
                                    if (uiState.searchQuery.isNotBlank()) {
                                        I18nRes.string.detail_liked_empty_search
                                    } else {
                                        I18nRes.string.detail_liked_empty_collection
                                    },
                                )
                            Text(
                                text = emptyText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                            )
                        }
                    }
                    else -> {
                        itemsIndexed(
                            items = uiState.songs,
                            key = { _, item -> item.track.id.value },
                            contentType = { _, _ -> "liked_song_row" },
                        ) { index, item ->
                            LikedSongRow(
                                item = item,
                                isCurrent = item.track.id == uiState.currentlyPlayingTrackId,
                                showDivider = index < uiState.songs.lastIndex,
                                onClick = { onAction(LikedSongsAction.PlaySong(item.track.id)) },
                                onMoreClick = { onOpenTrackOptions(item.track) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LikedSongsIdentityBanner(metaLine: UiText) {
    val badgeShape = MaterialShapes.Cookie6Sided.toShape()
    val resolvedMetaLine = metaLine.asString()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier =
                Modifier.size(LikedBannerAvatarSize)
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.HeartFilled,
                contentDescription = stringResource(I18nRes.string.detail_cd_liked_songs),
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(I18nRes.string.detail_eyebrow_your_collection),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = stringResource(I18nRes.string.detail_liked_title_upper),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (resolvedMetaLine.isNotEmpty()) {
                Text(
                    text = resolvedMetaLine,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LikedSongsActionRow(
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
            modifier = Modifier.weight(1f).height(LikedActionHeight),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(I18nRes.string.detail_action_play_all),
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
            modifier = Modifier.weight(1f).height(LikedActionHeight),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = stringResource(I18nRes.string.detail_action_shuffle),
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
                modifier = Modifier.size(LikedActionHeight),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PixelIcon(
                        imageVector = TimbreIcons.Download,
                        contentDescription =
                            stringResource(I18nRes.string.detail_cd_download_liked_songs),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LikedSongsSubHeader(
    uiState: LikedSongsUiState,
    onOpenFilter: () -> Unit,
) {
    val countLabel =
        pluralStringResource(
            I18nRes.plurals.detail_song_count_upper,
            uiState.songs.size,
            uiState.songs.size,
        )
    val hasCustomSort = uiState.sortOrder != LikedSongSortOrder.RECENTLY_ADDED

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
                text = stringResource(uiState.sortOrder.labelRes()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        CatalogFilterButton(onClick = onOpenFilter, hasActiveFilter = hasCustomSort)
    }
}

@Composable
private fun LikedSongRow(
    item: LikedSongRowUi,
    isCurrent: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artSeed = item.track.glyphSeed
    val tileColors = rememberExpressiveGlyphTileColors(artSeed)

    val rankColor =
        if (isCurrent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val titleColor =
        if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        item.groupHeader?.let { header ->
            Text(
                text = header.asString(),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
            )
        }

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
                color = rankColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(24.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            TimbreArtwork(
                artworkUri = item.track.artworkUri,
                contentDescription = item.track.title,
                decodeSizePx = LIKED_ROW_ARTWORK_DECODE_PX,
                glyphSeed = artSeed,
                shapeOverride = RoundedCornerShape(LikedSongArtworkCorner),
                containerColorOverride = tileColors.containerColor,
                glyphPaletteOverride =
                    GlyphPalette(
                        dotColor = tileColors.dotColor,
                        accentColor = tileColors.accentColor,
                    ),
                modifier = Modifier.size(LikedSongArtworkSize),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.track.title,
                    style =
                        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            LikedSongTrailingMetrics(
                playCount = item.formattedPlayCount,
                duration = item.track.formattedDuration,
                title = item.track.title,
                onMoreClick = onMoreClick,
            )
        }

        if (showDivider) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 0.75.dp,
            )
        }
    }
}

@Composable
private fun LikedSongTrailingMetrics(
    playCount: String?,
    duration: String,
    title: String,
    onMoreClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (playCount != null) {
            Text(
                text = playCount,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        Text(
            text = duration,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TrackMoreVertButton(
            contentDescription =
                stringResource(I18nRes.string.detail_cd_more_options_for_track, title),
            onClick = onMoreClick,
        )
    }
}

@Composable
private fun LikedSongsFilterSheet(
    uiState: LikedSongsUiState,
    onAction: (LikedSongsAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val sortLabels =
        LikedSongSortOrder.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    CatalogFilterSheet(
        title = stringResource(I18nRes.string.detail_liked_title_upper),
        ctaLabel =
            pluralStringResource(
                I18nRes.plurals.detail_filter_show_songs,
                uiState.songs.size,
                uiState.songs.size,
            ),
        onReset = {
            if (uiState.sortOrder != LikedSongSortOrder.RECENTLY_ADDED) {
                onAction(LikedSongsAction.SelectSort(LikedSongSortOrder.RECENTLY_ADDED))
            }
        },
        onDismiss = onDismiss,
    ) {
        CatalogFilterSegmentSection(
            eyebrow = stringResource(I18nRes.string.detail_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.sortOrder.ordinal,
            onSelect = { idx ->
                onAction(LikedSongsAction.SelectSort(LikedSongSortOrder.entries[idx]))
            },
        )
    }
}
