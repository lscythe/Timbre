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

package dev.lscythe.app.timbre.feature.detail.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme

private val LoadingHeroObsidianLight = Color(0xFF0A0A0C)
private val LoadingHeroObsidianDark = Color(0xFF141418)
private val LoadingHeroCorner = 32.dp

@Stable
internal class DetailCollapsingToolbarState(
    private val maxCollapsePx: Float,
    initialCollapseFraction: Float = 0f,
) {
    var heightOffsetPx: Float by
        mutableFloatStateOf(-(initialCollapseFraction.coerceIn(0f, 1f) * maxCollapsePx))
        private set

    val collapseFraction: Float
        get() =
            if (maxCollapsePx > 0f) {
                (-heightOffsetPx / maxCollapsePx).coerceIn(0f, 1f)
            } else {
                0f
            }

    val nestedScrollConnection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.y >= 0f) return Offset.Zero
                return consumeVerticalDelta(available.y)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.y <= 0f) return Offset.Zero
                return consumeVerticalDelta(available.y)
            }
        }

    internal fun consumeVerticalDelta(deltaY: Float): Offset {
        val previous = heightOffsetPx
        val next = (previous + deltaY).coerceIn(-maxCollapsePx, 0f)
        heightOffsetPx = next
        return Offset(x = 0f, y = next - previous)
    }

    companion object {
        fun saver(maxCollapsePx: Float): Saver<DetailCollapsingToolbarState, Float> =
            Saver(
                save = { state -> state.collapseFraction },
                restore = { savedFraction ->
                    DetailCollapsingToolbarState(
                        maxCollapsePx = maxCollapsePx,
                        initialCollapseFraction = savedFraction,
                    )
                },
            )
    }
}

@Composable
internal fun rememberDetailCollapsingToolbarState(
    expandedHeight: Dp,
    collapsedHeight: Dp,
): DetailCollapsingToolbarState {
    val maxCollapsePx = with(LocalDensity.current) { (expandedHeight - collapsedHeight).toPx() }
    return rememberSaveable(
        maxCollapsePx,
        saver = DetailCollapsingToolbarState.saver(maxCollapsePx),
    ) {
        DetailCollapsingToolbarState(maxCollapsePx = maxCollapsePx)
    }
}

/**
 * Obsidian hero frame shown during the brief initial ViewModel hydration frame so navigating
 * between detail destinations never flashes a blank white screen.
 */
@Composable
internal fun DetailLoadingHeroPlaceholder(
    heroHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val heroBackground = if (isDark) LoadingHeroObsidianDark else LoadingHeroObsidianLight
    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            shape =
                RoundedCornerShape(bottomStart = LoadingHeroCorner, bottomEnd = LoadingHeroCorner),
            color = heroBackground,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth().statusBarsPadding().height(heroHeight))
        }
    }
}
