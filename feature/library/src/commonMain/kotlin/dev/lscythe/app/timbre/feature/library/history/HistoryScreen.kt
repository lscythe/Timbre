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

package dev.lscythe.app.timbre.feature.library.history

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.history_cd_more_options_for_track
import dev.lscythe.app.timbre.core.i18n.history_empty_filtered
import dev.lscythe.app.timbre.core.i18n.history_empty_subtitle
import dev.lscythe.app.timbre.core.i18n.history_empty_title
import dev.lscythe.app.timbre.core.resources.icons.Clock
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMoreVertButton
import org.jetbrains.compose.resources.stringResource

private const val HISTORY_ART_DECODE_PX = 144
private val RowArtSize = 46.dp
private val RowArtCorner = 12.dp
private val ListBottomPadding = 24.dp

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onEntryClick: (HistoryEntryUi) -> Unit,
    onEntryMoreClick: (HistoryEntryUi) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val isTopBarTitleVisible by
        remember(listState) {
            derivedStateOf { listState.firstVisibleItemIndex > 0 }
        }
    var isSearchOpen by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    val isSearchVisible = isSearchOpen || uiState.searchQuery.isNotEmpty()
    val snackbarBottomPadding = LocalSnackbarBottomPadding.current
    TrackScrollJank(scrollableState = listState, stateName = "library_history:scroll")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            HistoryTopBar(
                isSearchOpen = isSearchVisible,
                showTitle = isTopBarTitleVisible,
                query = uiState.searchQuery,
                canClear = uiState.totalPlayCount > 0,
                onNavigateBack = onNavigateBack,
                onQueryChange = onSearchQueryChange,
                onOpenSearch = { isSearchOpen = true },
                onCloseSearch = {
                    onSearchQueryChange("")
                    isSearchOpen = false
                },
                onClearClick = onClearClick,
                modifier = Modifier.statusBarsPadding(),
            )

            HistoryListContent(
                uiState = uiState,
                listState = listState,
                bottomPadding = ListBottomPadding + snackbarBottomPadding,
                onPlayAll = onPlayAll,
                onShuffleAll = onShuffleAll,
                onEntryClick = onEntryClick,
                onEntryMoreClick = onEntryMoreClick,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter).padding(bottom = snackbarBottomPadding),
        )
    }
}

@Composable
private fun HistoryListContent(
    uiState: HistoryUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onEntryClick: (HistoryEntryUi) -> Unit,
    onEntryMoreClick: (HistoryEntryUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
    ) {
        item(key = "history_banner", contentType = "banner") {
            HistoryBanner(totalPlayCount = uiState.totalPlayCount)
            if (uiState.entries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HistoryActionRow(onPlayAll = onPlayAll, onShuffleAll = onShuffleAll)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (!uiState.isLoading) {
            when {
                uiState.totalPlayCount == 0 -> {
                    item(key = "history_empty", contentType = "empty") {
                        HistoryEmptyState()
                    }
                }
                uiState.entries.isEmpty() -> {
                    item(key = "history_empty_filtered", contentType = "empty") {
                        Text(
                            text = stringResource(I18nRes.string.history_empty_filtered),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                        )
                    }
                }
                else -> {
                    itemsIndexed(
                        items = uiState.entries,
                        key = { _, entry -> entry.eventId },
                        contentType = { _, _ -> "history_row" },
                    ) { index, entry ->
                        HistoryRow(
                            entry = entry,
                            showDivider = index < uiState.entries.lastIndex,
                            onClick = { onEntryClick(entry) },
                            onMoreClick = { onEntryMoreClick(entry) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PixelIcon(
            imageVector = TimbreIcons.Clock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(I18nRes.string.history_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(I18nRes.string.history_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntryUi,
    showDivider: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val titleColor =
        if (entry.isCurrent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        entry.groupHeader?.let { header ->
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
            TimbreArtwork(
                artworkUri = entry.track.artworkUri,
                contentDescription = entry.track.title,
                decodeSizePx = HISTORY_ART_DECODE_PX,
                glyphSeed = entry.track.glyphSeed,
                shapeOverride = RoundedCornerShape(RowArtCorner),
                modifier = Modifier.size(RowArtSize),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = entry.track.title,
                    style =
                        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = entry.relativeTime.asString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            TrackMoreVertButton(
                contentDescription =
                    stringResource(
                        I18nRes.string.history_cd_more_options_for_track,
                        entry.track.title,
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
