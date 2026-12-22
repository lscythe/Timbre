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

package dev.lscythe.app.timbre.core.designsystem.component.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val DEFAULT_PRESSED_SCALE = 0.97f
private const val MIN_PRESSED_SCALE = 0.85f
private const val PRESS_SPRING_DAMPING = 0.72f
private const val PRESS_SPRING_STIFFNESS = 700f

internal fun resolvePressScale(
    isPressed: Boolean,
    pressedScale: Float = DEFAULT_PRESSED_SCALE,
): Float = if (isPressed) pressedScale.coerceIn(MIN_PRESSED_SCALE, 1f) else 1f

fun Modifier.timbrePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = DEFAULT_PRESSED_SCALE,
): Modifier = this then PressScaleElement(interactionSource, pressedScale)

private data class PressScaleElement(
    private val interactionSource: InteractionSource,
    private val pressedScale: Float,
) : ModifierNodeElement<PressScaleNode>() {
    override fun create(): PressScaleNode = PressScaleNode(interactionSource, pressedScale)

    override fun update(node: PressScaleNode) {
        node.update(interactionSource, pressedScale)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "timbrePressScale"
        properties["interactionSource"] = interactionSource
        properties["pressedScale"] = pressedScale
    }
}

private class PressScaleNode(
    private var interactionSource: InteractionSource,
    private var pressedScale: Float,
) : Modifier.Node(), LayoutModifierNode {
    private val scale = Animatable(1f)
    private val springSpec =
        spring<Float>(
            dampingRatio = PRESS_SPRING_DAMPING,
            stiffness = PRESS_SPRING_STIFFNESS,
        )
    private var collectJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
    }

    fun update(
        interactionSource: InteractionSource,
        pressedScale: Float,
    ) {
        val isSourceChanged = this.interactionSource != interactionSource
        this.interactionSource = interactionSource
        this.pressedScale = pressedScale
        if (isSourceChanged && isAttached) {
            startCollecting()
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val currentScale = scale.value
                scaleX = currentScale
                scaleY = currentScale
            }
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob = coroutineScope.launch {
            var pressCount = 0
            interactionSource.interactions.collect { interaction ->
                pressCount = nextPressCount(pressCount, interaction)
                animateScale(isPressed = pressCount > 0)
            }
        }
    }

    private fun nextPressCount(current: Int, interaction: Any): Int =
        when (interaction) {
            is PressInteraction.Press -> current + 1
            is PressInteraction.Release,
            is PressInteraction.Cancel -> (current - 1).coerceAtLeast(0)
            else -> current
        }

    private fun animateScale(isPressed: Boolean) {
        coroutineScope.launch {
            scale.animateTo(resolvePressScale(isPressed, pressedScale), springSpec)
        }
    }
}
