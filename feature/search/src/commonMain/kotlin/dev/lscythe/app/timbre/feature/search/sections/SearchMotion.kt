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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill

private const val RISE_MS = 320
private const val BLINK_MS = 600
private const val BLINK_DIM_ALPHA = 0.25f
private val RiseDistance = 10.dp
private val LiveDotSize = 8.dp

@Composable
internal fun rememberRiseIn(order: Int): Modifier {
    var hasRisen by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasRisen) 1f else 0f) }
    LaunchedEffect(Unit) {
        hasRisen = true
        progress.animateTo(
            targetValue = 1f,
            animationSpec =
                tween(
                    durationMillis = RISE_MS,
                    delayMillis = riseDelayMillis(order),
                    easing = FastOutSlowInEasing,
                ),
        )
    }
    return Modifier.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * RiseDistance.toPx()
    }
}

@Composable
internal fun SearchBlinkingDot(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "search_live_dot")
    val alphaState =
        transition.animateFloat(
            initialValue = BLINK_DIM_ALPHA,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(BLINK_MS), RepeatMode.Reverse),
            label = "search_live_dot_alpha",
        )
    Box(
        modifier =
            modifier
                .size(LiveDotSize)
                .graphicsLayer { alpha = alphaState.value }
                .background(timbreAccentFill(), CircleShape),
    )
}
