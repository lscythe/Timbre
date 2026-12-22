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

package dev.lscythe.app.timbre.feature.player.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_cd_playback_progress
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AudioStreamUi
import dev.lscythe.app.timbre.core.ui.track.formatDurationMs
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val SCRUBBER_DOT_COUNT = 29
private const val UNPLAYED_DOT_ALPHA = 0.28f
private const val STREAM_BADGE_FADE_MS = 160
private const val STREAM_BADGE_HIDE_DEBOUNCE_MS = 350L
private val ScrubberTouchHeight = 36.dp
private val StreamMetaRowHeight = 28.dp
private val ScrubberDotRadius = 2.6.dp
private val ScrubberThumbRadius = 6.dp
private val ScrubberThumbDraggingRadius = 7.5.dp
private val ScrubberMetaSpacing = 6.dp
private val StreamBadgeBorderWidth = 1.dp
private val StreamBadgeHorizontalPadding = 12.dp
private val StreamBadgeVerticalPadding = 5.dp
private val StreamBadgeItemSpacing = 8.dp
private val StreamBadgeDotSize = 6.dp
private val TimeMetaHorizontalSpacing = 8.dp

@Composable
internal fun DotMatrixSeekBarSection(
    trackId: TrackId,
    positionMs: Long,
    durationMs: Long,
    activeStream: AudioStreamUi?,
    onSeek: (Long) -> Unit,
    onOpenAudioDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    var isDragging by remember(trackId) { mutableStateOf(false) }
    var dragFraction by remember(trackId) { mutableFloatStateOf(0f) }
    var lastCommittedMs by remember(trackId) { mutableLongStateOf(0L) }

    val playbackFraction =
        if (safeDurationMs > 0L) {
            (positionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val activeFraction = if (isDragging) dragFraction else playbackFraction
    val displayPositionMs =
        if (isDragging) {
            (dragFraction * safeDurationMs).roundToLong().coerceIn(0L, safeDurationMs)
        } else {
            positionMs.coerceIn(0L, safeDurationMs)
        }
    val remainingMs = (safeDurationMs - displayPositionMs).coerceAtLeast(0L)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ScrubberMetaSpacing),
    ) {
        DotMatrixTrackScrubber(
            fraction = activeFraction,
            isEnabled = safeDurationMs > 0L,
            isDragging = isDragging,
            onFractionChange = { updatedFraction ->
                isDragging = true
                dragFraction = updatedFraction
                lastCommittedMs =
                    (updatedFraction * safeDurationMs).roundToLong().coerceIn(0L, safeDurationMs)
            },
            onCommit = { committedFraction ->
                val targetMs =
                    (committedFraction * safeDurationMs).roundToLong().coerceIn(0L, safeDurationMs)
                lastCommittedMs = targetMs
                isDragging = false
                onSeek(targetMs)
            },
            onCancel = {
                isDragging = false
                if (lastCommittedMs > 0L) {
                    onSeek(lastCommittedMs)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth().height(StreamMetaRowHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TimeMetaHorizontalSpacing),
        ) {
            Text(
                text = formatDurationMs(displayPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                NowPlayingStreamPillBadge(
                    chipLabel = activeStream?.chipLabel.orEmpty(),
                    onClick = onOpenAudioDetails,
                )
            }

            Text(
                text = "-${formatDurationMs(remainingMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DotMatrixTrackScrubber(
    fraction: Float,
    isEnabled: Boolean,
    isDragging: Boolean,
    onFractionChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playedColor = MaterialTheme.colorScheme.onSurface
    val unplayedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = UNPLAYED_DOT_ALPHA)
    val accentColor = MaterialTheme.colorScheme.primary
    val isScrubEnabled by rememberUpdatedState(isEnabled)
    val latestOnFractionChange by rememberUpdatedState(onFractionChange)
    val latestOnCommit by rememberUpdatedState(onCommit)
    val latestOnCancel by rememberUpdatedState(onCancel)
    val dragTracker = remember { DragFractionRef(fraction) }
    val playbackProgressDescription = stringResource(I18nRes.string.player_cd_playback_progress)

    Canvas(
        modifier =
            modifier
                .height(ScrubberTouchHeight)
                .semantics {
                    contentDescription = playbackProgressDescription
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                }
                .scrubberTapInput(
                    isEnabledProvider = { isScrubEnabled },
                    onCommit = { latestOnCommit(it) },
                )
                .scrubberDragInput(
                    isEnabledProvider = { isScrubEnabled },
                    dragTracker = dragTracker,
                    onFractionChange = { latestOnFractionChange(it) },
                    onCommit = { latestOnCommit(it) },
                    onCancel = { latestOnCancel() },
                ),
    ) {
        drawDotMatrixScrubber(
            fraction = fraction,
            isDragging = isDragging,
            playedColor = playedColor,
            unplayedColor = unplayedColor,
            accentColor = accentColor,
        )
    }
}

private class DragFractionRef(var value: Float)

private fun Modifier.scrubberTapInput(
    isEnabledProvider: () -> Boolean,
    onCommit: (Float) -> Unit,
): Modifier =
    pointerInput(Unit) {
        detectTapGestures { offset ->
            if (!isEnabledProvider()) return@detectTapGestures
            val tapped =
                pixelToScrubberFraction(
                    x = offset.x,
                    widthPx = size.width.toFloat(),
                    horizontalInsetPx = ScrubberThumbDraggingRadius.toPx(),
                )
            onCommit(tapped)
        }
    }

private fun Modifier.scrubberDragInput(
    isEnabledProvider: () -> Boolean,
    dragTracker: DragFractionRef,
    onFractionChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onCancel: () -> Unit,
): Modifier =
    pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragStart = { startOffset ->
                if (!isEnabledProvider()) return@detectHorizontalDragGestures
                val startFraction =
                    pixelToScrubberFraction(
                        x = startOffset.x,
                        widthPx = size.width.toFloat(),
                        horizontalInsetPx = ScrubberThumbDraggingRadius.toPx(),
                    )
                dragTracker.value = startFraction
                onFractionChange(startFraction)
            },
            onHorizontalDrag = { change, _ ->
                if (!isEnabledProvider()) return@detectHorizontalDragGestures
                change.consume()
                val updated =
                    pixelToScrubberFraction(
                        x = change.position.x,
                        widthPx = size.width.toFloat(),
                        horizontalInsetPx = ScrubberThumbDraggingRadius.toPx(),
                    )
                dragTracker.value = updated
                onFractionChange(updated)
            },
            onDragEnd = {
                if (isEnabledProvider()) {
                    onCommit(dragTracker.value)
                }
            },
            onDragCancel = {
                if (isEnabledProvider()) {
                    onCancel()
                }
            },
        )
    }

private fun DrawScope.drawDotMatrixScrubber(
    fraction: Float,
    isDragging: Boolean,
    playedColor: Color,
    unplayedColor: Color,
    accentColor: Color,
) {
    val insetPx = ScrubberThumbDraggingRadius.toPx()
    val usableWidth = (size.width - insetPx * 2f).coerceAtLeast(1f)
    val centerY = size.height / 2f
    val dotRadiusPx = ScrubberDotRadius.toPx()
    val thumbRadiusPx =
        if (isDragging) ScrubberThumbDraggingRadius.toPx() else ScrubberThumbRadius.toPx()
    val thumbX = insetPx + fraction.coerceIn(0f, 1f) * usableWidth
    val clearancePx = thumbRadiusPx + dotRadiusPx * 0.75f

    for (index in 0 until SCRUBBER_DOT_COUNT) {
        val dotFraction = index.toFloat() / (SCRUBBER_DOT_COUNT - 1).toFloat()
        val dotX = insetPx + dotFraction * usableWidth
        if (abs(dotX - thumbX) < clearancePx) continue
        drawCircle(
            color = if (dotX < thumbX) playedColor else unplayedColor,
            radius = dotRadiusPx,
            center = Offset(x = dotX, y = centerY),
        )
    }

    drawCircle(
        color = accentColor,
        radius = thumbRadiusPx,
        center = Offset(x = thumbX, y = centerY),
    )
}

@Composable
private fun NowPlayingStreamPillBadge(
    chipLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var displayedText by remember { mutableStateOf(chipLabel) }
    var isBadgeVisible by remember { mutableStateOf(chipLabel.isNotBlank()) }
    LaunchedEffect(chipLabel) {
        if (chipLabel.isNotBlank()) {
            displayedText = chipLabel
            isBadgeVisible = true
        } else {
            delay(STREAM_BADGE_HIDE_DEBOUNCE_MS)
            isBadgeVisible = false
        }
    }
    val badgeAlpha by
        animateFloatAsState(
            targetValue = if (isBadgeVisible) 1f else 0f,
            animationSpec = tween(durationMillis = STREAM_BADGE_FADE_MS),
            label = "now_playing_stream_badge_alpha",
        )
    if (displayedText.isBlank() || badgeAlpha <= 0f) return

    val accentColor = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        modifier = modifier.graphicsLayer { alpha = badgeAlpha },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(StreamBadgeBorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier =
                Modifier.padding(
                    horizontal = StreamBadgeHorizontalPadding,
                    vertical = StreamBadgeVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StreamBadgeItemSpacing),
        ) {
            Canvas(modifier = Modifier.size(StreamBadgeDotSize)) {
                drawCircle(color = accentColor)
            }
            Text(
                text = displayedText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun pixelToScrubberFraction(
    x: Float,
    widthPx: Float,
    horizontalInsetPx: Float,
): Float {
    val usableWidth = (widthPx - horizontalInsetPx * 2f).coerceAtLeast(1f)
    return ((x - horizontalInsetPx) / usableWidth).coerceIn(0f, 1f)
}
