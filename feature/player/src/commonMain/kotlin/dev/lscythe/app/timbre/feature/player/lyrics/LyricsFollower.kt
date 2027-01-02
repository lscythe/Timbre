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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import dev.lscythe.app.timbre.core.model.LyricsLine
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first

private const val HAND_SCROLL_PAUSE_MS = 3_000L
private const val LINE_GLIDE_MS = 600

@Stable
internal class LyricsFollower(
    private val lines: List<LyricsLine>,
    val listState: LazyListState,
    time: () -> Long,
) {
    var isFollowing by mutableStateOf(true)

    val activeIndex by derivedStateOf { activeLineIndex(lines, time()) }

    private val visibleActiveItem: LazyListItemInfo?
        get() = listState.layoutInfo.visibleItemsInfo.find { item -> item.index == activeIndex }

    fun isLit(index: Int, time: () -> Long): Boolean =
        isLineLit(
            lines = lines,
            index = index,
            activeIndex = activeIndex,
            timeMs = if (lines[index].isBackground) time() else 0L,
        )

    suspend fun followActiveLine() {
        snapshotFlow { activeIndex.takeIf { isFollowing } }
            .collectLatest { index ->
                if (index != null) glideTo(index.coerceAtLeast(0))
            }
    }

    private suspend fun glideTo(index: Int) {
        val item = listState.layoutInfo.visibleItemsInfo.find { item -> item.index == index }
        if (item == null) {
            listState.animateScrollToItem(index)
        } else {
            listState.animateScrollBy(item.offset.toFloat(), tween(LINE_GLIDE_MS))
        }
    }

    suspend fun pauseWhileHandScrolling() {
        listState.interactionSource.interactions
            .filterIsInstance<DragInteraction>()
            .collectLatest { interaction ->
                isFollowing = false
                if (interaction !is DragInteraction.Start) {
                    delay(HAND_SCROLL_PAUSE_MS)
                    val _ = snapshotFlow { visibleActiveItem }.first { item -> item != null }
                    isFollowing = true
                }
            }
    }
}

@Composable
internal fun rememberLyricsFollower(
    lines: ImmutableList<LyricsLine>,
    isTimed: Boolean,
    time: () -> Long,
): LyricsFollower {
    val firstIndex =
        remember(lines) { if (isTimed) activeLineIndex(lines, time()).coerceAtLeast(0) else 0 }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = firstIndex)
    val follower = remember(lines, listState) { LyricsFollower(lines, listState, time) }
    if (isTimed) {
        LaunchedEffect(follower) { follower.followActiveLine() }
        LaunchedEffect(follower) { follower.pauseWhileHandScrolling() }
    }
    return follower
}
