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

package dev.lscythe.app.timbre.feature.detail.playlist.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_cd_drag_to_reorder
import dev.lscythe.app.timbre.core.i18n.detail_cd_more_options_for_track
import dev.lscythe.app.timbre.core.i18n.detail_filter_all
import dev.lscythe.app.timbre.core.i18n.detail_playlist_action_add_songs
import dev.lscythe.app.timbre.core.i18n.detail_playlist_empty_body
import dev.lscythe.app.timbre.core.i18n.detail_playlist_empty_filter
import dev.lscythe.app.timbre.core.i18n.detail_playlist_empty_title
import dev.lscythe.app.timbre.core.i18n.detail_section_songs
import dev.lscythe.app.timbre.core.resources.icons.DragHandle
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMoreVertButton
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailAction
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailScreenActions
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailUiState
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistSortOrder
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistTrackRowUi
import dev.lscythe.app.timbre.feature.detail.playlist.labelRes
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val SectionHorizontalPadding = 20.dp
private val FilterPillDotSize = 6.dp
private val TrackNumberColumnWidth = 28.dp

@Composable
internal fun PlaylistSubgenreFilterRow(
    subgenres: ImmutableList<String>,
    selectedSubgenre: String?,
    onSelectSubgenre: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = SectionHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "subgenre_all") {
            PlaylistFilterChip(
                label = stringResource(I18nRes.string.detail_filter_all),
                isSelected = selectedSubgenre == null,
                onClick = { onSelectSubgenre(null) },
            )
        }
        items(items = subgenres, key = { genre -> "subgenre_$genre" }) { genre ->
            PlaylistFilterChip(
                label = genre,
                isSelected = genre.equals(selectedSubgenre, ignoreCase = true),
                onClick = { onSelectSubgenre(genre) },
            )
        }
    }
}

@Composable
private fun PlaylistFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    val contentColor =
        if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
    val dotColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(FilterPillDotSize).clip(CircleShape).background(dotColor))
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PlaylistSongsHeaderRow(
    sortOrder: PlaylistSortOrder,
    onCycleSortOrder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SectionHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(I18nRes.string.detail_section_songs),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(sortOrder.labelRes()),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.9.sp,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onCycleSortOrder)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

@Stable
internal class PlaylistDragReorderState {
    var draggingIndex by mutableIntStateOf(-1)
        private set

    var dragOffsetY by mutableFloatStateOf(0f)
        private set

    private var rowHeightPx by mutableIntStateOf(1)

    fun recordRowHeight(height: Int) {
        if (height > 0) {
            rowHeightPx = height
        }
    }

    fun start(index: Int) {
        draggingIndex = index
        dragOffsetY = 0f
    }

    fun dragBy(deltaY: Float) {
        dragOffsetY += deltaY
    }

    fun finish(fromIndex: Int, lastIndex: Int): Int {
        val target = computeDropTargetIndex(fromIndex, dragOffsetY, rowHeightPx, lastIndex)
        draggingIndex = -1
        dragOffsetY = 0f
        return target
    }
}

@Composable
internal fun rememberPlaylistDragReorderState(
    tracks: ImmutableList<PlaylistTrackRowUi>,
): PlaylistDragReorderState = remember(tracks) { PlaylistDragReorderState() }

internal fun LazyListScope.playlistTracklistItems(
    uiState: PlaylistDetailUiState,
    canReorder: Boolean,
    reorderState: PlaylistDragReorderState,
    actions: PlaylistDetailScreenActions,
) {
    if (uiState.totalTrackCount == 0) {
        item(key = "playlist_tracks_empty", contentType = "playlist_tracks_empty") {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = SectionHorizontalPadding)) {
                PlaylistEmptyTracksCard(onAddSongs = actions.onOpenAddSongs)
            }
        }
        return
    }

    if (uiState.tracks.isEmpty()) {
        item(key = "playlist_tracks_empty_filter", contentType = "playlist_tracks_empty_filter") {
            Text(
                text = stringResource(I18nRes.string.detail_playlist_empty_filter),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = SectionHorizontalPadding, vertical = 12.dp),
            )
        }
        return
    }

    val tracks = uiState.tracks
    itemsIndexed(
        items = tracks,
        key = { index, row -> "playlist_track_${row.track.id.value}_$index" },
        contentType = { _, _ -> "playlist_track" },
    ) { index, row ->
        PlaylistTrackListEntry(
            index = index,
            lastIndex = tracks.lastIndex,
            row = row,
            isCurrent = row.track.id == uiState.currentlyPlayingTrackId,
            canReorder = canReorder,
            isDragging = reorderState.draggingIndex == index,
            dragOffsetY = reorderState.dragOffsetY,
            onClick = { actions.onAction(PlaylistDetailAction.PlayTrack(row.track.id)) },
            onMoreClick = { actions.onOpenTrackOptions(row.track) },
            onMeasuredHeight = reorderState::recordRowHeight,
            onDragStart = { reorderState.start(index) },
            onDragDelta = reorderState::dragBy,
            onDragEnd = {
                val target = reorderState.finish(fromIndex = index, lastIndex = tracks.lastIndex)
                if (target != index) {
                    actions.onAction(PlaylistDetailAction.MoveTrack(index, target))
                }
            },
        )
    }
}

private fun computeDropTargetIndex(
    fromIndex: Int,
    dragOffsetY: Float,
    rowHeightPx: Int,
    lastIndex: Int,
): Int {
    val step = if (rowHeightPx > 0) (dragOffsetY / rowHeightPx).roundToInt() else 0
    return (fromIndex + step).coerceIn(0, lastIndex)
}

@Composable
private fun PlaylistTrackListEntry(
    index: Int,
    lastIndex: Int,
    row: PlaylistTrackRowUi,
    isCurrent: Boolean,
    canReorder: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onMeasuredHeight: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    val dragModifier =
        if (isDragging) {
            Modifier.zIndex(1f).graphicsLayer {
                translationY = dragOffsetY
                shadowElevation = 8f
            }
        } else {
            Modifier
        }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = SectionHorizontalPadding)) {
        PlaylistTrackRow(
            row = row,
            isCurrent = isCurrent,
            canReorder = canReorder,
            isDragging = isDragging,
            onClick = onClick,
            onMoreClick = onMoreClick,
            onDragStart = onDragStart,
            onDragDelta = onDragDelta,
            onDragEnd = onDragEnd,
            modifier = dragModifier.onSizeChanged { size -> onMeasuredHeight(size.height) },
        )
        if (index < lastIndex) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 0.75.dp,
            )
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    row: PlaylistTrackRowUi,
    isCurrent: Boolean,
    canReorder: Boolean,
    isDragging: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val bgColor =
        if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canReorder) {
            PlaylistDragHandleIcon(
                onDragStart = onDragStart,
                onDragDelta = onDragDelta,
                onDragEnd = onDragEnd,
            )
        } else {
            Text(
                text = row.displayNumber.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(TrackNumberColumnWidth),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = row.track.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = row.track.formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TrackMoreVertButton(
            contentDescription =
                stringResource(I18nRes.string.detail_cd_more_options_for_track, row.track.title),
            onClick = onMoreClick,
        )
    }
}

@Composable
private fun PlaylistDragHandleIcon(
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    Box(
        modifier =
            Modifier.width(TrackNumberColumnWidth).height(32.dp).pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.y)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        PixelIcon(
            imageVector = TimbreIcons.DragHandle,
            contentDescription = stringResource(I18nRes.string.detail_cd_drag_to_reorder),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun PlaylistEmptyTracksCard(onAddSongs: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.detail_playlist_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(I18nRes.string.detail_playlist_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onAddSongs,
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.surface,
                    ),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(I18nRes.string.detail_playlist_action_add_songs),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
