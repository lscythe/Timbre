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

package dev.lscythe.app.timbre.feature.settings.sources

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.loading.TimbreLoadingDots
import dev.lscythe.app.timbre.core.designsystem.component.motion.timbrePressScale
import kotlinx.collections.immutable.ImmutableList

internal const val DISABLED_ALPHA = 0.38f
private const val SEGMENT_COLOR_MS = 180
private val PrimaryButtonHeight = 60.dp
private val SegmentHeight = 44.dp
private val SegmentOuterRadius = 22.dp
private val SegmentInnerRadius = 6.dp

private fun buttonLabelStyle(base: TextStyle): TextStyle =
    base.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

@Composable
internal fun SourcesPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        modifier =
            modifier.timbrePressScale(interactionSource).fillMaxWidth().height(PrimaryButtonHeight),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = text, style = buttonLabelStyle(MaterialTheme.typography.labelMedium))
        }
    }
}

@Composable
internal fun SourcesPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isProminent: Boolean = false,
    isEnabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = isEnabled && !isLoading,
        shape = CircleShape,
        color =
            if (isProminent && isEnabled) {
                colorScheme.inverseSurface
            } else {
                colorScheme.surfaceContainerHigh
            },
        contentColor =
            when {
                !isEnabled -> colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
                isProminent -> colorScheme.inverseOnSurface
                else -> colorScheme.onSurface
            },
        modifier = modifier.heightIn(min = 44.dp),
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = buttonLabelStyle(MaterialTheme.typography.labelSmall),
                maxLines = 1,
                modifier = Modifier.alpha(if (isLoading) 0f else 1f),
            )
            if (isLoading) {
                TimbreLoadingDots()
            }
        }
    }
}

@Composable
internal fun SourcesIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = isEnabled && !isLoading,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh,
        modifier = modifier.size(48.dp).semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isLoading) {
                TimbreLoadingDots(color = colorScheme.onSurface)
            } else {
                PixelIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint =
                        if (isEnabled) {
                            colorScheme.onSurface
                        } else {
                            colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
                        },
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun SourcesOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
            Text(text = text, style = buttonLabelStyle(MaterialTheme.typography.labelMedium))
        }
    }
}

@Composable
internal fun <T> SourcesSegmentedChoice(
    options: ImmutableList<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEachIndexed { index, option ->
            Segment(
                text = label(option),
                isSelected = option == selected,
                isFirst = index == 0,
                isLast = index == options.lastIndex,
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Segment(
    text: String,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by
        animateColorAsState(
            targetValue =
                if (isSelected) colorScheme.inverseSurface else colorScheme.surfaceContainerHigh,
            animationSpec = tween(SEGMENT_COLOR_MS),
            label = "segment_container_color",
        )
    val contentColor by
        animateColorAsState(
            targetValue = if (isSelected) colorScheme.inverseOnSurface else colorScheme.onSurface,
            animationSpec = tween(SEGMENT_COLOR_MS),
            label = "segment_content_color",
        )
    val radiusSpec =
        spring<Dp>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        )
    val startRadius by
        animateDpAsState(
            targetValue = if (isSelected || isFirst) SegmentOuterRadius else SegmentInnerRadius,
            animationSpec = radiusSpec,
            label = "segment_start_radius",
        )
    val endRadius by
        animateDpAsState(
            targetValue = if (isSelected || isLast) SegmentOuterRadius else SegmentInnerRadius,
            animationSpec = radiusSpec,
            label = "segment_end_radius",
        )
    Surface(
        onClick = onClick,
        shape =
            RoundedCornerShape(
                topStart = startRadius,
                bottomStart = startRadius,
                topEnd = endRadius,
                bottomEnd = endRadius,
            ),
        color = containerColor,
        contentColor = contentColor,
        modifier =
            modifier.height(SegmentHeight).semantics {
                role = Role.RadioButton
                selected = isSelected
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
