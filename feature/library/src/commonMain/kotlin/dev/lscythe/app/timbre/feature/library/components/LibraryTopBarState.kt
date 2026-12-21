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

package dev.lscythe.app.timbre.feature.library.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlinx.coroutines.flow.filter

@Stable
internal class LibraryTopBarState {
    var heightPx by mutableFloatStateOf(0f)
        private set

    var offsetPx by mutableFloatStateOf(0f)
        private set

    val connection =
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                offsetPx = (offsetPx + consumed.y).coerceIn(-heightPx, 0f)
                return Offset.Zero
            }
        }

    fun updateHeight(newHeightPx: Float) {
        heightPx = newHeightPx
        offsetPx = offsetPx.coerceIn(-newHeightPx, 0f)
    }

    fun reveal() {
        offsetPx = 0f
    }
}

@Composable
internal fun rememberLibraryTopBarState(): LibraryTopBarState = remember {
    LibraryTopBarState()
}

@Composable
internal fun RevealTopBarAtListTop(listState: LazyListState, topBarState: LibraryTopBarState) {
    LaunchedEffect(listState, topBarState) {
        snapshotFlow {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
            .filter { isAtTop -> isAtTop }
            .collect { topBarState.reveal() }
    }
}

@Composable
internal fun RevealTopBarAtGridTop(gridState: LazyGridState, topBarState: LibraryTopBarState) {
    LaunchedEffect(gridState, topBarState) {
        snapshotFlow {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        }
            .filter { isAtTop -> isAtTop }
            .collect { topBarState.reveal() }
    }
}
