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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import dev.lscythe.app.timbre.core.designsystem.theme.rememberDotoFontFamily
import dev.lscythe.app.timbre.core.designsystem.theme.rememberSpaceMonoFontFamily
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.radio_for_you_subtitle
import kotlin.math.PI
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val TICK_COUNT = 73
private const val MAJOR_TICK_STEP = 6
private const val MAJOR_TICK_DOTS = 3
private const val BADGE_FILL = 0.8f
private const val SELECTED_GROWTH = 1.3f
private const val CENTER_TEXT_FILL = 1.35f
private val DialMargin = 14.dp
private val MaxDialRadius = 230.dp
private val MaxBadgeSize = 52.dp
private val MinLabelledBadgeSize = 30.dp
private val TickRingGap = 14.dp
private val TickRowStep = 7.dp
private val NeedleLength = 30.dp

@Composable
internal fun RadioForYouDialCard(
    stations: ImmutableList<RadioStationUi>,
    selectedIndex: Int,
    onSelectStation: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val currentOnSelect by rememberUpdatedState(onSelectStation)
    var dragTurn by remember(stations) { mutableStateOf<Float?>(null) }
    val tunedIndex = dragTurn?.let { stationAtTurn(it, stations.size) } ?: selectedIndex
    val needleTurn by
        animateFloatAsState(
            targetValue = dragTurn ?: stationTurn(selectedIndex, stations.size),
            animationSpec = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow),
            label = "needleTurn",
        )
    BoxWithConstraints(
        modifier =
            modifier
                .clip(RoundedCornerShape(RadioCardRadius))
                .background(RadioColors.DarkCanvas)
                .pointerInput(stations) {
                    detectDragGestures(
                        onDragEnd = {
                            dragTurn?.let { currentOnSelect(stationAtTurn(it, stations.size)) }
                            dragTurn = null
                        },
                        onDragCancel = { dragTurn = null },
                    ) { change, _ ->
                        change.consume()
                        val turn = turnTowards(change.position - size.toSize().center)
                        val previous = dragTurn?.let { stationAtTurn(it, stations.size) }
                        if (previous != stationAtTurn(turn, stations.size)) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                        dragTurn = turn
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        val outerRadius = minOf(minOf(maxWidth, maxHeight) / 2 - DialMargin, MaxDialRadius)
        val badgeSize = badgeSizeFor(outerRadius, stations.size)
        val badgeRadius = outerRadius - badgeSize * SELECTED_GROWTH / 2
        val tickRadius = badgeRadius - badgeSize * SELECTED_GROWTH / 2 - TickRingGap
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTicks(tickRadius.toPx(), needleTurn)
            if (stations.isNotEmpty()) drawNeedle(tickRadius.toPx(), needleTurn)
        }
        stations.forEachIndexed { index, station ->
            val place = pointAtTurn(stationTurn(index, stations.size), badgeRadius.value)
            StationBadge(
                station = station,
                isSelected = index == tunedIndex,
                size = badgeSize,
                onClick = { onSelectStation(index) },
                modifier = Modifier.offset(x = place.x.dp, y = place.y.dp),
            )
        }
        TunedStation(
            station = stations.getOrNull(tunedIndex),
            modifier = Modifier.width((tickRadius - NeedleLength) * CENTER_TEXT_FILL),
        )
        Text(
            text = stringResource(I18nRes.string.radio_for_you_subtitle),
            fontFamily = rememberSpaceMonoFontFamily(),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            color = RadioColors.OnDarkSecondary,
            modifier = Modifier.offset(y = badgeRadius),
        )
    }
}

@Composable
private fun TunedStation(station: RadioStationUi?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clearAndSetSemantics {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = station?.let { it.frequencyLabel ?: it.monogram }.orEmpty(),
            fontFamily = rememberDotoFontFamily(),
            fontWeight = FontWeight.Black,
            fontSize = 64.sp,
            lineHeight = 64.sp,
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = station?.name.orEmpty(),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            color = RadioColors.OnDarkSecondary,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StationBadge(
    station: RadioStationUi,
    isSelected: Boolean,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shownSize by
        animateDpAsState(
            targetValue = if (isSelected) size * SELECTED_GROWTH else size,
            animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
            label = "badgeSize",
        )
    val color by
        animateColorAsState(
            targetValue = if (isSelected) RadioColors.RadioRed else RadioColors.DarkControl,
            label = "badgeColor",
        )
    Box(
        modifier =
            modifier
                .size(shownSize)
                .clip(if (isSelected) ScallopedCircleShape() else CircleShape)
                .background(color)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = station.name },
        contentAlignment = Alignment.Center,
    ) {
        if (size >= MinLabelledBadgeSize) {
            Text(
                text = station.monogram,
                fontFamily = rememberDotoFontFamily(),
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
                color = Color.White,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

private fun badgeSizeFor(outerRadius: Dp, stationCount: Int): Dp {
    val sweepLength = (outerRadius - MaxBadgeSize / 2) * (DIAL_SWEEP_DEG * PI.toFloat() / 180f)
    return minOf(MaxBadgeSize, sweepLength / stationCount.coerceAtLeast(1) * BADGE_FILL)
}

private fun DrawScope.drawTicks(radius: Float, needleTurn: Float) {
    repeat(TICK_COUNT) { index ->
        val turn = DIAL_SWEEP_DEG * index / (TICK_COUNT - 1)
        val isMajor = index % MAJOR_TICK_STEP == 0
        val color =
            when {
                turn <= needleTurn -> RadioColors.MapDot
                isMajor -> RadioColors.OnDarkMuted
                else -> RadioColors.MinorTick
            }
        repeat(if (isMajor) MAJOR_TICK_DOTS else 1) { row ->
            drawCircle(
                color = color,
                radius = 2.dp.toPx(),
                center = center + pointAtTurn(turn, radius - (TickRowStep * row).toPx()),
            )
        }
    }
}

private fun DrawScope.drawNeedle(radius: Float, turn: Float) {
    drawLine(
        color = RadioColors.RadioRed,
        start = center + pointAtTurn(turn, radius - NeedleLength.toPx()),
        end = center + pointAtTurn(turn, radius + 6.dp.toPx()),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round,
    )
}
