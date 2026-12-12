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

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.feature.player.QueueTrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay

private const val NO_DRAG_INDEX = -1
private const val UPCOMING_KEY_PREFIX = "upcoming_"
private const val UNCOMMITTED_PREVIEW_TIMEOUT_MS = 1_000L
private val AutoScrollEdgeZone = 72.dp
private val MaxAutoScrollPerFrame = 18.dp

internal fun upcomingQueueItemKey(entryKey: String): String = "$UPCOMING_KEY_PREFIX$entryKey"

internal fun List<QueueTrackUi>.withQueueIndicesFrom(firstQueueIndex: Int): List<QueueTrackUi> =
    mapIndexed { position, item ->
        item.copy(index = firstQueueIndex + position)
    }

@Composable
internal fun rememberQueueDragReorderState(
    listState: LazyListState,
    upcomingItems: ImmutableList<QueueTrackUi>,
    onCommitMove: (fromIndex: Int, toIndex: Int) -> Unit,
): QueueDragReorderState {
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val edgeZonePx = remember(density) { with(density) { AutoScrollEdgeZone.toPx() } }
    val maxScrollPx = remember(density) { with(density) { MaxAutoScrollPerFrame.toPx() } }
    val state =
        remember(listState, edgeZonePx, maxScrollPx) {
            QueueDragReorderState(
                listState = listState,
                hapticFeedback = hapticFeedback,
                edgeZonePx = edgeZonePx,
                maxScrollPx = maxScrollPx,
            )
        }
    SideEffect { state.updateCallbacks(upcomingItems = upcomingItems, onCommitMove = onCommitMove) }

    LaunchedEffect(state.isAwaitingCommit) {
        if (!state.isAwaitingCommit) return@LaunchedEffect
        delay(UNCOMMITTED_PREVIEW_TIMEOUT_MS)
        state.dropUncommittedPreview()
    }

    LaunchedEffect(state.draggedEntryKey) {
        if (state.draggedEntryKey == null) return@LaunchedEffect
        while (state.isDragging) {
            withFrameMillis { /* sync auto-scroll with display frames */ }
            val scrollDelta = state.computeAutoScrollDeltaPx()
            if (scrollDelta != 0f) {
                val consumed = listState.scrollBy(scrollDelta)
                if (consumed != 0f) {
                    state.onAutoScrolled(consumed)
                }
            }
        }
    }

    return state
}

/**
 * Synchronous multi-slot drag-to-reorder controller for the upcoming section of the Up Next sheet.
 *
 * Swaps rows immediately in a local preview list as the dragged row crosses neighboring midpoints,
 * auto-scrolls when held near viewport edges, and commits a single final queue move on drop.
 */
@Stable
internal class QueueDragReorderState(
    private val listState: LazyListState,
    private val hapticFeedback: HapticFeedback,
    private val edgeZonePx: Float,
    private val maxScrollPx: Float,
) {
    private var latestSourceItems: List<QueueTrackUi> = emptyList()
    private var latestOnCommitMove: (Int, Int) -> Unit = { _, _ -> }
    private var workingItems: List<QueueTrackUi>? by mutableStateOf(null)
    private var startQueueIndex: Int = NO_DRAG_INDEX
    private var startPreviewIndex: Int = NO_DRAG_INDEX
    private var currentPreviewIndex: Int = NO_DRAG_INDEX

    var draggedEntryKey: String? by mutableStateOf(null)
        private set

    var dragOffsetY: Float by mutableFloatStateOf(0f)
        private set

    var isAwaitingCommit: Boolean by mutableStateOf(false)
        private set

    val isDragging: Boolean
        get() = draggedEntryKey != null

    fun displayedItems(sourceItems: ImmutableList<QueueTrackUi>): List<QueueTrackUi> =
        workingItems ?: sourceItems

    fun updateCallbacks(
        upcomingItems: ImmutableList<QueueTrackUi>,
        onCommitMove: (Int, Int) -> Unit,
    ) {
        val hasSourceChanged = upcomingItems != latestSourceItems
        latestSourceItems = upcomingItems
        latestOnCommitMove = onCommitMove
        if (hasSourceChanged && !isDragging) {
            workingItems = null
            isAwaitingCommit = false
        }
    }

    fun dropUncommittedPreview() {
        if (isAwaitingCommit && !isDragging) {
            workingItems = null
            isAwaitingCommit = false
        }
    }

    fun startDrag(entryKey: String) {
        val source = workingItems ?: latestSourceItems
        val previewIndex = source.indexOfFirst { item -> item.entryKey == entryKey }
        if (previewIndex < 0) return
        val baseQueueIndex = latestSourceItems.firstOrNull()?.index ?: source.first().index
        workingItems = source.toList()
        startQueueIndex = baseQueueIndex + previewIndex
        startPreviewIndex = previewIndex
        currentPreviewIndex = previewIndex
        isAwaitingCommit = false
        draggedEntryKey = entryKey
        dragOffsetY = 0f
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun onDragBy(deltaY: Float) {
        if (!isDragging) return
        dragOffsetY += deltaY
        trySwapWithNeighbor()
    }

    fun finishDrag() {
        if (!isDragging) return
        val fromIndex = startQueueIndex
        val toIndex = startQueueIndex + (currentPreviewIndex - startPreviewIndex)
        val isCommitting = fromIndex != toIndex && fromIndex >= 0 && toIndex >= 0
        resetActiveDrag(clearWorkingItems = !isCommitting)
        if (isCommitting) {
            isAwaitingCommit = true
            latestOnCommitMove(fromIndex, toIndex)
        }
    }

    fun cancelDrag() {
        if (!isDragging) return
        resetActiveDrag(clearWorkingItems = true)
    }

    fun computeAutoScrollDeltaPx(): Float {
        val items = workingItems ?: return 0f
        val draggedInfo = listState.findUpcomingItemInfo(draggedEntryKey) ?: return 0f
        val layoutInfo = listState.layoutInfo
        val viewportTop = layoutInfo.viewportStartOffset.toFloat()
        val viewportBottom = layoutInfo.viewportEndOffset.toFloat()
        val draggedTop = draggedInfo.offset + dragOffsetY
        val draggedBottom = draggedTop + draggedInfo.size

        val bottomOverlap = draggedBottom - (viewportBottom - edgeZonePx)
        if (bottomOverlap > 0f && currentPreviewIndex < items.lastIndex) {
            return (bottomOverlap / edgeZonePx).coerceIn(0f, 1f) * maxScrollPx
        }
        val topOverlap = viewportTop + edgeZonePx - draggedTop
        if (topOverlap > 0f && currentPreviewIndex > 0) {
            return -(topOverlap / edgeZonePx).coerceIn(0f, 1f) * maxScrollPx
        }
        return 0f
    }

    fun onAutoScrolled(consumedPx: Float) {
        if (!isDragging) return
        dragOffsetY += consumedPx
        trySwapWithNeighbor()
    }

    private fun trySwapWithNeighbor() {
        val items = workingItems ?: return
        val draggedInfo = listState.findUpcomingItemInfo(draggedEntryKey) ?: return
        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val draggedCenterY = draggedInfo.offset + dragOffsetY + draggedInfo.size / 2f

        if (currentPreviewIndex < items.lastIndex) {
            val nextKey = upcomingQueueItemKey(items[currentPreviewIndex + 1].entryKey)
            val nextInfo = visibleItems.firstOrNull { info -> info.key == nextKey }
            if (
                nextInfo != null &&
                    nextInfo.index == draggedInfo.index + 1 &&
                    draggedCenterY > nextInfo.offset + nextInfo.size / 2f
            ) {
                performSwap(
                    targetPreviewIndex = currentPreviewIndex + 1,
                    draggedInfo = draggedInfo,
                    targetInfo = nextInfo,
                )
                return
            }
        }

        if (currentPreviewIndex > 0) {
            val prevKey = upcomingQueueItemKey(items[currentPreviewIndex - 1].entryKey)
            val prevInfo = visibleItems.firstOrNull { info -> info.key == prevKey }
            if (
                prevInfo != null &&
                    prevInfo.index == draggedInfo.index - 1 &&
                    draggedCenterY < prevInfo.offset + prevInfo.size / 2f
            ) {
                performSwap(
                    targetPreviewIndex = currentPreviewIndex - 1,
                    draggedInfo = draggedInfo,
                    targetInfo = prevInfo,
                )
            }
        }
    }

    private fun performSwap(
        targetPreviewIndex: Int,
        draggedInfo: LazyListItemInfo,
        targetInfo: LazyListItemInfo,
    ) {
        val items = workingItems?.toMutableList() ?: return
        val moving = items.removeAt(currentPreviewIndex)
        items.add(targetPreviewIndex, moving)
        workingItems = items.withQueueIndicesFrom(startQueueIndex - startPreviewIndex)

        val firstVisible = listState.firstVisibleItemIndex
        if (draggedInfo.index == firstVisible || targetInfo.index == firstVisible) {
            listState.requestScrollToItem(firstVisible, listState.firstVisibleItemScrollOffset)
        }

        dragOffsetY -= (targetInfo.offset - draggedInfo.offset).toFloat()
        currentPreviewIndex = targetPreviewIndex
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    private fun resetActiveDrag(clearWorkingItems: Boolean) {
        draggedEntryKey = null
        dragOffsetY = 0f
        startQueueIndex = NO_DRAG_INDEX
        startPreviewIndex = NO_DRAG_INDEX
        currentPreviewIndex = NO_DRAG_INDEX
        if (clearWorkingItems) {
            workingItems = null
        }
    }
}

private fun LazyListState.findUpcomingItemInfo(entryKey: String?): LazyListItemInfo? {
    val targetKey = entryKey?.let(::upcomingQueueItemKey) ?: return null
    return layoutInfo.visibleItemsInfo.firstOrNull { info -> info.key == targetKey }
}
