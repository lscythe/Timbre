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

package dev.lscythe.app.timbre.feature.player.queue

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_autoplay_section_header
import dev.lscythe.app.timbre.core.i18n.player_autoplay_subtitle
import dev.lscythe.app.timbre.core.i18n.player_autoplay_title
import dev.lscythe.app.timbre.core.i18n.player_cd_add_to_queue
import dev.lscythe.app.timbre.core.i18n.player_cd_remove_from_queue
import dev.lscythe.app.timbre.core.i18n.player_cd_reorder_track
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.DragHandle
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.track.PlayingIndicator
import dev.lscythe.app.timbre.feature.player.QueueTrackUi
import dev.lscythe.app.timbre.feature.player.audiodetails.AudioSectionCaption
import org.jetbrains.compose.resources.stringResource

private const val UNSELECTED_DOT_ALPHA = 0.45f
private const val DRAG_HANDLE_ALPHA = 0.55f
private const val DRAG_BORDER_ALPHA = 0.55f
private const val DRAG_ROW_SCALE = 1.02f
private const val DIMMED_SIBLING_ALPHA = 0.55f
private const val PLAYED_ROW_ALPHA = 0.6f

private val SheetHorizontalPadding = 20.dp
private val DragCardOuterPadding = 12.dp
private val DragCardInnerPadding = 8.dp
private val DragCardCornerRadius = 16.dp
private val DragCardBorderWidth = 1.dp
private val DragCardElevation = 10.dp
private val ChipSpacing = 10.dp
private val ChipHorizontalPadding = 16.dp
private val ChipVerticalPadding = 10.dp
private val ChipDotSize = 6.dp
private val ChipDotSpacing = 8.dp
private val NowPlayingCardCornerRadius = 20.dp
private val NowPlayingCardPadding = 12.dp
private val QueueArtworkSize = 48.dp
private val QueueRowHorizontalSpacing = 14.dp
private val QueueRowVerticalPadding = 8.dp
private val QueueRemoveIconSize = 18.dp
private val QueueRemoveButtonSize = 36.dp
private val DragHandleTouchSize = 44.dp
private val DragHandleIconSize = 24.dp
private val AddButtonSize = 42.dp
private val AddButtonCornerRadius = 14.dp
private val QueuePlayingIndicatorSize = 24.dp
private val AddButtonIconSize = 18.dp

@Composable
internal fun AutoplayToggleRow(
    isEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = SheetHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(I18nRes.string.player_autoplay_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(I18nRes.string.player_autoplay_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = isEnabled, onCheckedChange = onEnabledChange)
    }
}

@Composable
internal fun AutoplayMoodChipsRow(
    selectedMood: AutoplayMood,
    onSelectMood: (AutoplayMood) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = SheetHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
    ) {
        items(
            items = AutoplayMood.entries,
            key = { mood -> mood.name },
        ) { mood ->
            AutoplayMoodChip(
                mood = mood,
                isSelected = mood == selectedMood,
                onClick = { onSelectMood(mood) },
            )
        }
    }
}

@Composable
private fun AutoplayMoodChip(
    mood: AutoplayMood,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val labelColor =
        if (isSelected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val dotColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = UNSELECTED_DOT_ALPHA)
        }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.semantics { selected = isSelected },
    ) {
        Row(
            modifier =
                Modifier.padding(
                    horizontal = ChipHorizontalPadding,
                    vertical = ChipVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChipDotSpacing),
        ) {
            Canvas(modifier = Modifier.size(ChipDotSize)) { drawCircle(color = dotColor) }
            Text(
                text = stringResource(mood.labelRes()),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = labelColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun NowPlayingQueueCard(
    track: TrackUi,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NowPlayingCardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(NowPlayingCardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QueueRowHorizontalSpacing),
        ) {
            TimbreArtwork(
                artworkUri = track.artworkUri,
                contentDescription = track.title,
                glyphSeed = track.glyphSeed,
                modifier = Modifier.size(QueueArtworkSize),
            )
            QueueTrackLabels(
                title = track.title,
                artistDisplayName = track.artistDisplayName,
                modifier = Modifier.weight(1f),
            )
            PlayingIndicator(
                isPlaying = isPlaying,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 6.dp).size(QueuePlayingIndicatorSize),
            )
        }
    }
}

@Composable
internal fun PlayedQueueTrackRow(
    item: QueueTrackUi,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = DragCardOuterPadding)
                .graphicsLayer { alpha = PLAYED_ROW_ALPHA }
                .clickable(role = Role.Button, onClick = onSelect)
                .padding(horizontal = DragCardInnerPadding, vertical = QueueRowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QueueRowHorizontalSpacing),
    ) {
        TimbreArtwork(
            artworkUri = item.artworkUri,
            contentDescription = null,
            glyphSeed = item.title.ifBlank { item.albumTitle.orEmpty() },
            modifier = Modifier.size(QueueArtworkSize),
        )
        QueueTrackLabels(
            title = item.title,
            artistDisplayName = item.artistDisplayName,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun UpcomingQueueTrackRow(
    item: QueueTrackUi,
    reorderState: QueueDragReorderState,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDragged = reorderState.draggedEntryKey == item.entryKey
    val isAnyDragging = reorderState.isDragging
    val dragOffsetY = if (isDragged) reorderState.dragOffsetY else 0f
    val scale by animateFloatAsState(targetValue = if (isDragged) DRAG_ROW_SCALE else 1f)
    val rowAlpha by
        animateFloatAsState(
            targetValue = if (isAnyDragging && !isDragged) DIMMED_SIBLING_ALPHA else 1f,
        )
    val elevation by animateDpAsState(targetValue = if (isDragged) DragCardElevation else 0.dp)
    val containerColor =
        if (isDragged) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
    val border =
        if (isDragged) {
            BorderStroke(
                width = DragCardBorderWidth,
                color = MaterialTheme.colorScheme.primary.copy(alpha = DRAG_BORDER_ALPHA),
            )
        } else {
            null
        }

    Surface(
        modifier =
            modifier.fillMaxWidth().padding(horizontal = DragCardOuterPadding).graphicsLayer {
                translationY = dragOffsetY
                scaleX = scale
                scaleY = scale
                alpha = rowAlpha
            },
        shape = RoundedCornerShape(DragCardCornerRadius),
        color = containerColor,
        border = border,
        shadowElevation = elevation,
    ) {
        UpcomingQueueTrackRowContent(
            item = item,
            isDragged = isDragged,
            isAnyDragging = isAnyDragging,
            reorderState = reorderState,
            onSelect = onSelect,
            onRemove = onRemove,
        )
    }
}

@Composable
private fun UpcomingQueueTrackRowContent(
    item: QueueTrackUi,
    isDragged: Boolean,
    isAnyDragging: Boolean,
    reorderState: QueueDragReorderState,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
) {
    val removeDescription = stringResource(I18nRes.string.player_cd_remove_from_queue, item.title)
    val reorderDescription = stringResource(I18nRes.string.player_cd_reorder_track, item.title)

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(enabled = !isAnyDragging, role = Role.Button, onClick = onSelect)
                .padding(horizontal = DragCardInnerPadding, vertical = QueueRowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QueueRowHorizontalSpacing),
    ) {
        TimbreArtwork(
            artworkUri = item.artworkUri,
            contentDescription = null,
            glyphSeed = item.title.ifBlank { item.albumTitle.orEmpty() },
            modifier = Modifier.size(QueueArtworkSize),
        )
        QueueTrackLabels(
            title = item.title,
            artistDisplayName = item.artistDisplayName,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onRemove,
            enabled = !isAnyDragging,
            modifier =
                Modifier.size(QueueRemoveButtonSize).semantics {
                    contentDescription = removeDescription
                },
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(QueueRemoveIconSize),
            )
        }
        DragHandle(
            isDragged = isDragged,
            modifier =
                Modifier.size(DragHandleTouchSize)
                    .semantics { contentDescription = reorderDescription }
                    .pointerInput(item.entryKey, reorderState) {
                        detectVerticalDragGestures(
                            onDragStart = { reorderState.startDrag(item.entryKey) },
                            onDragEnd = { reorderState.finishDrag() },
                            onDragCancel = { reorderState.cancelDrag() },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                reorderState.onDragBy(dragAmount)
                            },
                        )
                    },
        )
    }
}

@Composable
internal fun AutoplaySectionHeader(
    mood: AutoplayMood,
    modifier: Modifier = Modifier,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChipDotSpacing),
        ) {
            Canvas(modifier = Modifier.size(ChipDotSize)) { drawCircle(color = accentColor) }
            AudioSectionCaption(
                text =
                    stringResource(
                        I18nRes.string.player_autoplay_section_header,
                        stringResource(mood.labelRes()),
                    ),
            )
        }
        Text(
            text = stringResource(mood.captionRes()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun AutoplaySuggestionRow(
    track: AutoplayTrackUi,
    onPlay: () -> Unit,
    onAddToQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val addToQueueDescription = stringResource(I18nRes.string.player_cd_add_to_queue, track.title)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onPlay)
                .padding(
                    horizontal = SheetHorizontalPadding,
                    vertical = QueueRowVerticalPadding,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QueueRowHorizontalSpacing),
    ) {
        TimbreArtwork(
            artworkUri = track.artworkUri,
            contentDescription = null,
            glyphSeed = track.glyphSeed,
            modifier = Modifier.size(QueueArtworkSize),
        )
        QueueTrackLabels(
            title = track.title,
            artistDisplayName = track.artistDisplayName,
            modifier = Modifier.weight(1f),
        )
        Surface(
            onClick = onAddToQueue,
            shape = RoundedCornerShape(AddButtonCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier.size(AddButtonSize).semantics {
                    contentDescription = addToQueueDescription
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                PixelIcon(
                    imageVector = TimbreIcons.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(AddButtonIconSize),
                )
            }
        }
    }
}

@Composable
private fun QueueTrackLabels(
    title: String,
    artistDisplayName: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (artistDisplayName.isNotBlank()) {
            Text(
                text = artistDisplayName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DragHandle(
    isDragged: Boolean,
    modifier: Modifier = Modifier,
) {
    val tint =
        if (isDragged) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DRAG_HANDLE_ALPHA)
        }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        PixelIcon(
            imageVector = TimbreIcons.DragHandle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(DragHandleIconSize),
        )
    }
}
