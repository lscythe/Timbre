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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.rememberDotoFontFamily
import dev.lscythe.app.timbre.core.designsystem.theme.rememberSpaceMonoFontFamily
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

private const val TICKS_PER_STATION = 4
private val StationSpacing = 64.dp
private val StripHeight = 68.dp
private val EdgeFade = 70.dp
private val TapeSpring = spring<Float>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)

@Composable
internal fun RadioFmTunerStrip(
    stations: ImmutableList<RadioStationUi>,
    selectedIndex: Int,
    onSelectStation: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(StripHeight)
                .clip(RoundedCornerShape(StripHeight / 2))
                .background(RadioColors.CardSurface),
    ) {
        TunerTape(
            stations = stations,
            selectedIndex = selectedIndex,
            onSelectStation = onSelectStation,
            modifier = Modifier.fillMaxSize(),
        )
        if (stations.getOrNull(selectedIndex)?.frequencyLabel != null) {
            StripLabel("FM", Modifier.align(Alignment.CenterStart))
            StripLabel("MHz", Modifier.align(Alignment.CenterEnd))
        }
    }
}

@Composable
private fun StripLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = rememberSpaceMonoFontFamily(),
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
        color = RadioColors.OnDarkMuted,
        modifier = modifier.padding(horizontal = 18.dp),
    )
}

@Composable
private fun TunerTape(
    stations: ImmutableList<RadioStationUi>,
    selectedIndex: Int,
    onSelectStation: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastIndex = stations.lastIndex.coerceAtLeast(0)
    val spacingPx = with(LocalDensity.current) { StationSpacing.toPx() }
    val position = remember { Animatable(selectedIndex.toFloat()) }
    val scope = rememberCoroutineScope()
    val currentOnSelect by rememberUpdatedState(onSelectStation)
    val textMeasurer = rememberTextMeasurer()
    val labelStyle =
        TextStyle(
            fontFamily = rememberDotoFontFamily(),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
    val labels =
        remember(stations, labelStyle, textMeasurer) {
            stations.map { station ->
                textMeasurer.measure(station.frequencyLabel ?: station.monogram, labelStyle)
            }
        }
    LaunchedEffect(selectedIndex, stations) {
        position.animateTo(selectedIndex.toFloat(), TapeSpring)
    }
    Canvas(
        modifier =
            modifier
                .pointerInput(stations) {
                    detectTapGestures { tap ->
                        val offset = (tap.x - size.width / 2f) / StationSpacing.toPx()
                        val index = (position.value + offset).roundToInt()
                        if (index in stations.indices) currentOnSelect(index)
                    }
                }
                .draggable(
                    state =
                        rememberDraggableState { delta ->
                            scope.launch {
                                val moved = position.value - delta / spacingPx
                                position.snapTo(moved.coerceIn(0f, lastIndex.toFloat()))
                            }
                        },
                    orientation = Orientation.Horizontal,
                    enabled = stations.size > 1,
                    onDragStopped = {
                        val index = position.value.roundToInt()
                        currentOnSelect(index)
                        position.animateTo(index.toFloat(), TapeSpring)
                    },
                ),
    ) {
        drawTape(position.value)
        drawStations(position.value, selectedIndex, labels)
        drawEdgeFades()
        drawNeedle()
    }
}

private fun DrawScope.drawTape(position: Float) {
    val spacing = StationSpacing.toPx() / TICKS_PER_STATION
    val centerTick = position * TICKS_PER_STATION
    val halfVisible = size.width / 2f / spacing
    val first = floor(centerTick - halfVisible).toInt()
    val last = ceil(centerTick + halfVisible).toInt()
    for (tick in first..last) {
        val distance = tick - centerTick
        val isMajor = tick.mod(TICKS_PER_STATION) == 0
        val dotCount =
            when {
                isMajor -> 3
                tick.mod(2) == 0 -> 2
                else -> 1
            }
        val color =
            when {
                abs(distance) < 0.5f -> Color.White
                isMajor -> RadioColors.OnDarkMuted
                else -> RadioColors.MinorTick
            }
        repeat(dotCount) { row ->
            drawCircle(
                color = color,
                radius = 2.dp.toPx(),
                center = Offset(center.x + distance * spacing, (36.dp - 7.dp * row).toPx()),
            )
        }
    }
}

private fun DrawScope.drawStations(
    position: Float,
    selectedIndex: Int,
    labels: List<TextLayoutResult>,
) {
    val spacing = StationSpacing.toPx()
    labels.forEachIndexed { index, label ->
        val x = center.x + (index - position) * spacing
        if (x in -spacing..size.width + spacing) {
            drawStation(x, isSelected = index == selectedIndex, label = label)
        }
    }
}

private fun DrawScope.drawStation(x: Float, isSelected: Boolean, label: TextLayoutResult) {
    val markWidth = (if (isSelected) 22.dp else 8.dp).toPx()
    drawRoundRect(
        color = if (isSelected) RadioColors.RadioRed else RadioColors.MapDot,
        topLeft = Offset(x - markWidth / 2f, 46.dp.toPx()),
        size = Size(markWidth, 8.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx()),
    )
    drawText(
        textLayoutResult = label,
        color = if (isSelected) Color.White else RadioColors.OnDarkMuted,
        topLeft = Offset(x - label.size.width / 2f, 3.dp.toPx()),
    )
}

private fun DrawScope.drawEdgeFades() {
    val fade = EdgeFade.toPx()
    val solid = RadioColors.CardSurface
    val clear = solid.copy(alpha = 0f)
    drawRect(
        brush = Brush.horizontalGradient(listOf(solid, clear), startX = fade / 2f, endX = fade),
        size = Size(fade, size.height),
    )
    drawRect(
        brush =
            Brush.horizontalGradient(
                listOf(clear, solid),
                startX = size.width - fade,
                endX = size.width - fade / 2f,
            ),
        topLeft = Offset(size.width - fade, 0f),
        size = Size(fade, size.height),
    )
}

private fun DrawScope.drawNeedle() {
    drawNeedleBar(width = 12.dp, alpha = 0.12f)
    drawNeedleBar(width = 8.dp, alpha = 0.2f)
    drawNeedleBar(width = 4.dp, alpha = 1f)
}

private fun DrawScope.drawNeedleBar(width: Dp, alpha: Float) {
    drawRoundRect(
        color = RadioColors.RadioRed,
        topLeft = Offset(center.x - width.toPx() / 2f, 20.dp.toPx()),
        size = Size(width.toPx(), 40.dp.toPx()),
        cornerRadius = CornerRadius(width.toPx() / 2f),
        alpha = alpha,
    )
}
