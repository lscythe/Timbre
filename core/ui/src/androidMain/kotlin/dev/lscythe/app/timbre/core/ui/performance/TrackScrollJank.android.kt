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

package dev.lscythe.app.timbre.core.ui.performance

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import androidx.metrics.performance.PerformanceMetricsState
import kotlinx.coroutines.flow.distinctUntilChanged

private const val SCROLLING_STATE_VALUE = "true"

@Composable
actual fun TrackScrollJank(scrollableState: ScrollableState, stateName: String) {
    val view = LocalView.current
    val metricsStateHolder = remember(view) { PerformanceMetricsState.getHolderForHierarchy(view) }

    LaunchedEffect(metricsStateHolder, scrollableState, stateName) {
        try {
            snapshotFlow { scrollableState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { isScrolling ->
                    if (isScrolling) {
                        metricsStateHolder.state?.putState(stateName, SCROLLING_STATE_VALUE)
                    } else {
                        metricsStateHolder.state?.removeState(stateName)
                    }
                }
        } finally {
            metricsStateHolder.state?.removeState(stateName)
        }
    }
}
