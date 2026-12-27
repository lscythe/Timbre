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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val PressedGrowth = 16.dp
private val NeighbourShrink = 8.dp
private val PressedRadius = 12.dp
private val PressSpring =
    spring<Dp>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

@Stable
internal class RadioPressGroup {
    var pressedIndex: Int? by mutableStateOf(null)
}

@Composable internal fun rememberRadioPressGroup(): RadioPressGroup = remember { RadioPressGroup() }

@Composable
internal fun RadioPressButton(
    group: RadioPressGroup,
    index: Int,
    color: Color,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    restingRadius: Dp = height / 2,
    isEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    SideEffect(isPressed) {
        if (isPressed) {
            group.pressedIndex = index
        } else if (group.pressedIndex == index) {
            group.pressedIndex = null
        }
    }
    val pressedIndex = group.pressedIndex
    val growth by
        animateDpAsState(
            targetValue =
                when (pressedIndex) {
                    index -> PressedGrowth
                    index - 1,
                    index + 1 -> -NeighbourShrink
                    else -> 0.dp
                },
            animationSpec = PressSpring,
            label = "pressGrowth",
        )
    val radius by
        animateDpAsState(
            targetValue = if (pressedIndex == index) PressedRadius else restingRadius,
            animationSpec = PressSpring,
            label = "pressRadius",
        )
    Box(
        modifier =
            modifier
                .then(if (width != null) Modifier.width(width + growth) else Modifier)
                .height(height)
                .clip(RoundedCornerShape(radius.coerceAtLeast(0.dp)))
                .background(color)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = isEnabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
