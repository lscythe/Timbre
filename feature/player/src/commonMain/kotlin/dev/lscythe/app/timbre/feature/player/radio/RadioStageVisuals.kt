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

package dev.lscythe.app.timbre.feature.player.radio

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_mini_live
import dev.lscythe.app.timbre.feature.player.miniplayer.PlayerSheetMorphBridge
import dev.lscythe.app.timbre.feature.player.miniplayer.RadioLiveAccentRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import org.jetbrains.compose.resources.stringResource

private val RadioStageSurface = Color(0xFF111111)
private val RadioBorderColor = Color(0xFF282828)
private val RadioDimDot = Color(0xFF3A3A3A)
private val RadioBadgeInk = Color(0xFF111111)
private val RadioStageCorner = 28.dp

private const val EQUALIZER_COLUMNS = 15
private const val EQUALIZER_ROWS = 9
private const val RING_COUNT = 3
private const val PULSE_CYCLE_MS = 2_400
private const val SCALLOP_LOBES = 12
private const val SCALLOP_SAMPLES = 96
private const val SCALLOP_BASE = 0.88f
private const val SCALLOP_AMP = 0.08f

@Composable
internal fun RadioStageCard(
    monogram: String,
    selectedTab: RadioStageTab,
    isPlaying: Boolean,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isHidingShared = morphBridge?.isHidingSharedElements == true
    val infiniteTransition = rememberInfiniteTransition(label = "radio_stage")
    val phase by
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = PULSE_CYCLE_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "radio_stage_phase",
        )
    val activePhase = if (isPlaying) phase else 0f

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(RadioStageCorner))
                .background(RadioStageSurface)
                .onGloballyPositioned { coords ->
                    morphBridge?.updateExpandedArtwork(coords, density)
                },
        contentAlignment = Alignment.Center,
    ) {
        if (selectedTab == RadioStageTab.STATION) {
            RadioConcentricDots(phase = activePhase, isPlaying = isPlaying)
            RadioScallopedBadge(
                monogram = monogram,
                sizeDp = 148,
                isActive = true,
                modifier = Modifier.alpha(if (isHidingShared) 0f else 1f),
            )
        } else {
            RadioDotEqualizer(phase = activePhase, isPlaying = isPlaying)
        }
        RadioLiveBadge(
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
        )
    }
}

@Composable
private fun RadioLiveBadge(modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .clip(CircleShape)
                .background(RadioLiveAccentRed)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.White))
        Text(
            text = stringResource(I18nRes.string.player_mini_live),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun RadioConcentricDots(phase: Float, isPlaying: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(size.width, size.height)
        val dotRadius = minDim * 0.009f
        for (ring in 1..RING_COUNT) {
            val radiusFactor = 0.28f + ring * 0.095f
            val count = 16 + ring * 8
            val ringPulse =
                if (isPlaying) {
                    (sin(phase * 2 * PI - ring * 0.9) * 0.5 + 0.5).toFloat()
                } else {
                    0.25f
                }
            val color = Color.White.copy(alpha = 0.16f + ringPulse * 0.55f)
            for (index in 0 until count) {
                val angle = 2.0 * PI * index / count
                val r = minDim * radiusFactor
                drawCircle(
                    color = color,
                    radius = dotRadius,
                    center =
                        Offset(
                            x = center.x + r * cos(angle).toFloat(),
                            y = center.y + r * sin(angle).toFloat(),
                        ),
                )
            }
        }
    }
}

@Composable
private fun RadioDotEqualizer(phase: Float, isPlaying: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 48.dp)) {
        val cellW = size.width / EQUALIZER_COLUMNS
        val cellH = size.height / EQUALIZER_ROWS
        val dotR = minOf(cellW, cellH) * 0.28f
        for (col in 0 until EQUALIZER_COLUMNS) {
            val level =
                if (isPlaying) {
                    val wave = sin(phase * 2 * PI + col * 0.65) * 0.5 + 0.5
                    val harmonic = cos(phase * 4 * PI - col * 0.4) * 0.5 + 0.5
                    ((wave * 0.6 + harmonic * 0.4) * (EQUALIZER_ROWS - 1)).roundToInt() + 1
                } else {
                    1
                }
            for (row in 0 until EQUALIZER_ROWS) {
                val fromBottom = EQUALIZER_ROWS - row
                val isLit = fromBottom <= level
                val isPeak = isLit && fromBottom == level && isPlaying
                val color =
                    when {
                        isPeak -> RadioLiveAccentRed
                        isLit -> Color.White
                        else -> RadioDimDot
                    }
                drawCircle(
                    color = color,
                    radius = dotR,
                    center = Offset(x = (col + 0.5f) * cellW, y = (row + 0.5f) * cellH),
                )
            }
        }
    }
}

@Composable
internal fun RadioScallopedBadge(
    monogram: String,
    sizeDp: Int,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isActive) Color.White else RadioBorderColor
    val inkColor = if (isActive) RadioBadgeInk else Color.White
    Box(
        modifier = modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = minOf(size.width, size.height) / 2f
            val path = Path()
            for (step in 0..SCALLOP_SAMPLES) {
                val angle = 2.0 * PI * step / SCALLOP_SAMPLES
                val wave = cos(angle * SCALLOP_LOBES).toFloat()
                val r = maxR * (SCALLOP_BASE + SCALLOP_AMP * wave)
                val x = center.x + r * cos(angle).toFloat()
                val y = center.y + r * sin(angle).toFloat()
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = bgColor)
        }
        Text(
            text = monogram,
            style =
                if (sizeDp >= 100) {
                    MaterialTheme.typography.displayMedium
                } else {
                    MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                },
            color = inkColor,
            maxLines = 1,
        )
    }
}
