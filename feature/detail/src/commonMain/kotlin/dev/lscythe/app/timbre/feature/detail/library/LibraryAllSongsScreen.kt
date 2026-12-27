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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_action_play_all
import dev.lscythe.app.timbre.core.i18n.detail_action_shuffle
import dev.lscythe.app.timbre.core.i18n.detail_cd_download_songs
import dev.lscythe.app.timbre.core.i18n.detail_cd_more_options_for_track
import dev.lscythe.app.timbre.core.i18n.detail_empty_matching_songs
import dev.lscythe.app.timbre.core.i18n.detail_eyebrow_your_collection
import dev.lscythe.app.timbre.core.i18n.detail_eyebrow_your_library
import dev.lscythe.app.timbre.core.i18n.detail_filter_liked_tag
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_sort
import dev.lscythe.app.timbre.core.i18n.detail_filter_show_songs
import dev.lscythe.app.timbre.core.i18n.detail_filter_title_songs
import dev.lscythe.app.timbre.core.i18n.detail_library_all_songs_title
import dev.lscythe.app.timbre.core.i18n.detail_library_songs_search_placeholder
import dev.lscythe.app.timbre.core.i18n.detail_section_songs
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.resources.icons.Download
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Track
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
import dev.lscythe.app.timbre.feature.detail.common.component.LikedOnlyToggleCard
import dev.lscythe.app.timbre.feature.detail.common.detailTrackSkeletonItems
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val LIBRARY_SONG_DECODE_PX = 144
private val SongsBannerBadgeSize = 64.dp
private val SongsActionHeight = 48.dp
private val SongsRowArtSize = 46.dp
private val SongsRowArtCorner = 12.dp
private val SongsBottomPadding = 24.dp

@Composable
fun LibraryAllSongsScreen(
    uiState: LibraryCatalogUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenTrackOptions: (TrackUi) -> Unit,
    onAction: (LibraryCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val isTopBarTitleVisible by
        remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    var isSearchOpen by rememberSaveable { mutableStateOf(uiState.songSearchQuery.isNotEmpty()) }
    var isFilterOpen by rememberSaveable { mutableStateOf(false) }
    val isSearchVisible = isSearchOpen || uiState.songSearchQuery.isNotEmpty()
    val snackbarBottomPadding = LocalSnackbarBottomPadding.current
    TrackScrollJank(scrollableState = listState, stateName = "library_all_songs:scroll")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailExpandingSearchTopBarRow(
                isSearchOpen = isSearchVisible,
                query = uiState.songSearchQuery,
                placeholder =
                    stringResource(I18nRes.string.detail_library_songs_search_placeholder),
                onQueryChange = { q -> onAction(LibraryCatalogAction.UpdateSongSearch(q)) },
                onOpenSearch = { isSearchOpen = true },
                onCloseSearch = {
                    onAction(LibraryCatalogAction.UpdateSongSearch(""))
                    isSearchOpen = false
                },
                onNavigateBack = onNavigateBack,
                modifier =
                    Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                CatalogTopBarTitle(
                    title = stringResource(I18nRes.string.detail_section_songs),
                    subtitle = stringResource(I18nRes.string.detail_eyebrow_your_library),
                    isVisible = isTopBarTitleVisible,
                )
            }

            LibraryAllSongsList(
                uiState = uiState,
                listState = listState,
                bottomPadding = SongsBottomPadding + snackbarBottomPadding,
                onOpenFilter = { isFilterOpen = true },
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

    if (isFilterOpen) {
        LibraryAllSongsFilterSheet(
            uiState = uiState,
            onAction = onAction,
            onDismiss = { isFilterOpen = false },
        )
    }
}

@Composable
private fun LibraryAllSongsList(
    uiState: LibraryCatalogUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    onOpenFilter: () -> Unit,
    onOpenTrackOptions: (TrackUi) -> Unit,
    onAction: (LibraryCatalogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    MaybeSkeletonWaveScope(isActive = uiState.isLoading) {
        AnimatedContent(
            targetState = uiState.isLoading,
            transitionSpec = skeletonToContentTransitionSpec(),
            label = "library_all_songs_loading",
            modifier = modifier,
        ) { loading ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
            ) {
                item(key = "library_songs_banner", contentType = "banner") {
                    LibraryAllSongsBanner(metaLine = uiState.songsMetaLine)
                    Spacer(modifier = Modifier.height(16.dp))
                    LibraryAllSongsActionRow(
                        isDownloadVisible = !uiState.isAllLocal && uiState.totalSongCount > 0,
                        onPlayAll = { onAction(LibraryCatalogAction.PlayAllSongs) },
                        onShuffle = { onAction(LibraryCatalogAction.ShuffleAllSongs) },
                        onDownload = { onAction(LibraryCatalogAction.DownloadAllSongs) },
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LibraryAllSongsSubHeader(uiState = uiState, onOpenFilter = onOpenFilter)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                when {
                    loading -> {
                        detailTrackSkeletonItems()
                    }
                    uiState.songs.isEmpty() -> {
                        item(key = "library_songs_empty", contentType = "empty") {
                            Text(
                                text = stringResource(I18nRes.string.detail_empty_matching_songs),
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
                            contentType = { _, _ -> "library_song_row" },
                        ) { index, item ->
                            LibraryAllSongRow(
                                item = item,
                                isCurrent = item.track.id == uiState.currentlyPlayingTrackId,
                                showDivider = index < uiState.songs.lastIndex,
                                onClick = {
                                    onAction(LibraryCatalogAction.PlaySong(item.track.id))
                                },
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
private fun LibraryAllSongsBanner(metaLine: UiText) {
    val badgeShape = MaterialShapes.Sunny.toShape()
    val resolvedMetaLine = metaLine.asString()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier =
                Modifier.size(SongsBannerBadgeSize)
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.onSurface),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Track,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(26.dp),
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
                text = stringResource(I18nRes.string.detail_library_all_songs_title),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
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
private fun LibraryAllSongsActionRow(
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
            modifier = Modifier.weight(1f).height(SongsActionHeight),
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
                modifier = Modifier.size(SongsActionHeight),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PixelIcon(
                        imageVector = TimbreIcons.Download,
                        contentDescription =
                            stringResource(I18nRes.string.detail_cd_download_songs),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryAllSongsSubHeader(
    uiState: LibraryCatalogUiState,
    onOpenFilter: () -> Unit,
) {
    val countLabel =
        pluralStringResource(
            I18nRes.plurals.detail_song_count_upper,
            uiState.songs.size,
            uiState.songs.size,
        )
    val sortLabel = stringResource(uiState.songSort.labelRes())
    val likedTag = stringResource(I18nRes.string.detail_filter_liked_tag)
    val summary = buildList {
        add(sortLabel)
        if (uiState.isLikedOnly) add(likedTag)
    }
        .joinToString(separator = " · ")
    val hasCustom = uiState.songSort != LibraryCatalogSongSort.RECENT || uiState.isLikedOnly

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
                text = summary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        CatalogFilterButton(onClick = onOpenFilter, hasActiveFilter = hasCustom)
    }
}

@Composable
private fun LibraryAllSongRow(
    item: LibraryCatalogSongUi,
    isCurrent: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                decodeSizePx = LIBRARY_SONG_DECODE_PX,
                glyphSeed = item.track.glyphSeed,
                shapeOverride = RoundedCornerShape(SongsRowArtCorner),
                modifier = Modifier.size(SongsRowArtSize),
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
            Text(
                text = item.track.formattedDuration,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TrackMoreVertButton(
                contentDescription =
                    stringResource(
                        I18nRes.string.detail_cd_more_options_for_track,
                        item.track.title,
                    ),
                onClick = onMoreClick,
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
private fun LibraryAllSongsFilterSheet(
    uiState: LibraryCatalogUiState,
    onAction: (LibraryCatalogAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val sortLabels =
        LibraryCatalogSongSort.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    CatalogFilterSheet(
        title = stringResource(I18nRes.string.detail_filter_title_songs),
        ctaLabel =
            pluralStringResource(
                I18nRes.plurals.detail_filter_show_songs,
                uiState.songs.size,
                uiState.songs.size,
            ),
        onReset = {
            if (uiState.songSort != LibraryCatalogSongSort.RECENT) {
                onAction(LibraryCatalogAction.SelectSongSort(LibraryCatalogSongSort.RECENT))
            }
            if (uiState.isLikedOnly) {
                onAction(LibraryCatalogAction.ToggleLikedOnly)
            }
        },
        onDismiss = onDismiss,
    ) {
        CatalogFilterSegmentSection(
            eyebrow = stringResource(I18nRes.string.detail_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.songSort.ordinal,
            onSelect = { idx ->
                onAction(LibraryCatalogAction.SelectSongSort(LibraryCatalogSongSort.entries[idx]))
            },
        )
        if (uiState.likedSongCount > 0) {
            LikedOnlyToggleCard(
                likedCount = uiState.likedSongCount,
                isChecked = uiState.isLikedOnly,
                onCheckedChange = { onAction(LibraryCatalogAction.ToggleLikedOnly) },
            )
        }
    }
}
