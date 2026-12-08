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

package dev.lscythe.app.timbre.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.TrackRowStyle
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.formatDurationMs
import dev.lscythe.app.timbre.core.ui.rememberTrackRowStyle
import kotlinx.collections.immutable.ImmutableList

private const val QUEUE_ITEM_CONTENT_TYPE = "queue_item"
private val QueueArtworkSize = 44.dp
private val QueueRowMinHeight = 60.dp
private val QueueRowHorizontalPadding = 16.dp
private val QueueRowVerticalPadding = 8.dp
private val QueueRowContentSpacing = 12.dp
private val QueueMetadataSpacing = 2.dp
private val QueueHeaderHorizontalPadding = 20.dp
private val QueueHeaderVerticalPadding = 12.dp
private val QueueEmptyPadding = 32.dp
private val QueueBottomPadding = 24.dp
private val QueueTrailingSpacing = 4.dp

/** Modal bottom sheet displaying the active playback queue with track jump and removal actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queueItems: ImmutableList<QueueTrackUi>,
    onQueueItemSelect: (Int) -> Unit,
    onQueueItemRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Up Next (${queueItems.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(
                            horizontal = QueueHeaderHorizontalPadding,
                            vertical = QueueHeaderVerticalPadding,
                        ),
            )
            if (queueItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(QueueEmptyPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Queue is empty",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                QueueTrackList(
                    queueItems = queueItems,
                    onQueueItemSelect = onQueueItemSelect,
                    onQueueItemRemove = onQueueItemRemove,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun QueueTrackList(
    queueItems: ImmutableList<QueueTrackUi>,
    onQueueItemSelect: (Int) -> Unit,
    onQueueItemRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val trackRowStyle = rememberTrackRowStyle()
    val colorScheme = MaterialTheme.colorScheme
    val currentRowColor = colorScheme.surfaceContainerHighest
    val defaultRowColor = colorScheme.surfaceContainerLow
    TrackScrollJank(scrollableState = listState, stateName = "player_queue")

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = QueueBottomPadding),
    ) {
        items(
            items = queueItems,
            key = { item -> "${item.index}_${item.trackId.value}" },
            contentType = { QUEUE_ITEM_CONTENT_TYPE },
        ) { item ->
            QueueTrackRow(
                item = item,
                containerColor = if (item.isCurrent) currentRowColor else defaultRowColor,
                rowStyle = trackRowStyle,
                onSelect = { onQueueItemSelect(item.index) },
                onRemove = { onQueueItemRemove(item.index) },
            )
        }
    }
}

@Composable
private fun QueueTrackRow(
    item: QueueTrackUi,
    containerColor: Color,
    rowStyle: TrackRowStyle,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val durationLabel = remember(item.durationMs) { formatDurationMs(item.durationMs) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(QueueRowMinHeight)
                .background(containerColor)
                .clickable(onClick = onSelect)
                .padding(
                    horizontal = QueueRowHorizontalPadding,
                    vertical = QueueRowVerticalPadding,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QueueRowContentSpacing),
    ) {
        TimbreArtwork(
            artworkUri = item.artworkUri,
            contentDescription = null,
            modifier = Modifier.size(QueueArtworkSize),
            defaults = rowStyle.artworkDefaults,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(QueueMetadataSpacing),
        ) {
            BasicText(
                text = item.title,
                style = if (item.isCurrent) rowStyle.playingTitleStyle else rowStyle.titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.artistDisplayName.isNotBlank()) {
                BasicText(
                    text = item.artistDisplayName,
                    style = rowStyle.subtitleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QueueTrailingSpacing),
        ) {
            BasicText(
                text = durationLabel,
                style = rowStyle.durationStyle,
                maxLines = 1,
            )
            TextButton(
                onClick = onRemove,
                modifier = Modifier.semantics { contentDescription = "Remove ${item.title}" },
            ) {
                Text(text = "×")
            }
        }
    }
}
