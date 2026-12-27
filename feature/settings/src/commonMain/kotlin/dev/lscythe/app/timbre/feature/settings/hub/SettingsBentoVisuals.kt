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

package dev.lscythe.app.timbre.feature.settings.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreBrandAccent
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreBrandAccent
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.app_name
import dev.lscythe.app.timbre.core.resources.icons.App
import dev.lscythe.app.timbre.core.resources.icons.AppFoss
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.settings.sources.SourceMark
import dev.lscythe.app.timbre.feature.settings.sources.icon
import dev.lscythe.app.timbre.feature.settings.sources.toSourceMark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val BentoDarkInk = Color(0xFF141416)
private val BentoSoftStone = Color(0xFFE7E4DC)
private val BentoAppIconCanvas = Color(0xFFF5F4F0)
private val BentoGreenBadge = Color(0xFF289652)
private val BentoMutedDarkDot = Color(0xFF3E3E42)
private val BentoOverflowBadgeBg = Color(0xFF343438)
private val BentoLightGreyDot = Color(0xFFD9D6CE)

private val AudioLabsHeights = intArrayOf(4, 5, 4, 2, 3, 6, 7, 6)
private val VisualizerHeights = intArrayOf(6, 5, 2, 2, 4, 3, 1)
private val VisualizerPeakRows = intArrayOf(6, 6, -1, -1, 4, -1, 1)

private val StarfieldPoints: List<StarPoint> =
    listOf(
        StarPoint(0.50f, 0.14f, 0.25f),
        StarPoint(0.32f, 0.20f, 0.30f),
        StarPoint(0.68f, 0.20f, 0.25f),
        StarPoint(0.20f, 0.30f, 0.65f),
        StarPoint(0.42f, 0.28f, 0.72f),
        StarPoint(0.58f, 0.30f, 0.25f),
        StarPoint(0.79f, 0.30f, 0.32f),
        StarPoint(0.14f, 0.44f, 0.25f),
        StarPoint(0.28f, 0.42f, 0.35f),
        StarPoint(0.44f, 0.44f, 0.28f),
        StarPoint(0.70f, 0.42f, 0.28f),
        StarPoint(0.84f, 0.44f, 0.68f),
        StarPoint(0.22f, 0.58f, 0.30f),
        StarPoint(0.38f, 0.56f, 0.60f),
        StarPoint(0.52f, 0.62f, 0.28f),
        StarPoint(0.74f, 0.58f, 0.32f),
        StarPoint(0.86f, 0.60f, 0.25f),
        StarPoint(0.16f, 0.72f, 0.65f),
        StarPoint(0.34f, 0.74f, 0.28f),
        StarPoint(0.50f, 0.78f, 0.25f),
        StarPoint(0.66f, 0.72f, 0.30f),
        StarPoint(0.80f, 0.74f, 0.28f),
        StarPoint(0.28f, 0.86f, 0.22f),
        StarPoint(0.46f, 0.88f, 0.24f),
        StarPoint(0.64f, 0.86f, 0.24f),
    )

@Immutable
private data class StarPoint(
    val xFraction: Float,
    val yFraction: Float,
    val alpha: Float,
)

@Immutable
internal data class SourceBadgeSpec(
    val mark: SourceMark?,
    val containerColor: Color,
    val contentColor: Color,
    val overflowLabel: String = "",
)

@Composable
internal fun TimbreAppIconBadge(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val appIcon =
        when (LocalTimbreBrandAccent.current) {
            TimbreBrandAccent.RED -> TimbreIcons.App
            TimbreBrandAccent.PURPLE -> TimbreIcons.AppFoss
        }
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = BentoAppIconCanvas,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier,
    ) {
        Image(
            imageVector = appIcon,
            contentDescription = stringResource(I18nRes.string.app_name),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProfileCookieGlyph(
    containerColor: Color,
    dotColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val cookieShape = MaterialShapes.Cookie12Sided.toShape()
    Box(
        modifier = modifier.clip(cookieShape).background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val minDim = minOf(size.width, size.height)
            drawCircle(color = accentColor, radius = minDim * 0.07f, center = center)
            drawConcentricDotRing(
                center = center,
                ringRadius = minDim * 0.17f,
                dotRadius = minDim * 0.032f,
                count = 8,
                color = dotColor,
            )
            drawConcentricDotRing(
                center = center,
                ringRadius = minDim * 0.29f,
                dotRadius = minDim * 0.034f,
                count = 14,
                color = dotColor,
            )
            drawConcentricDotRing(
                center = center,
                ringRadius = minDim * 0.39f,
                dotRadius = minDim * 0.025f,
                count = 18,
                color = dotColor.copy(alpha = 0.55f),
            )
        }
    }
}

private fun DrawScope.drawConcentricDotRing(
    center: Offset,
    ringRadius: Float,
    dotRadius: Float,
    count: Int,
    color: Color,
) {
    for (index in 0 until count) {
        val angle = (2.0 * PI * index / count).toFloat()
        val dotCenter =
            Offset(
                x = center.x + cos(angle) * ringRadius,
                y = center.y + sin(angle) * ringRadius,
            )
        drawCircle(color = color, radius = dotRadius, center = dotCenter)
    }
}

@Composable
internal fun AudioLabsDotMatrix(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val columns = AudioLabsHeights.size
        val rows = 8
        val stepX = size.width / columns
        val stepY = size.height / rows
        val radius = minOf(stepX, stepY) * 0.36f
        for (col in 0 until columns) {
            val activeHeight = AudioLabsHeights[col]
            for (row in 0 until rows) {
                val levelFromBottom = rows - row
                val dotColor =
                    when {
                        levelFromBottom == activeHeight -> BentoDarkInk
                        levelFromBottom < activeHeight -> Color.White
                        else -> Color.White.copy(alpha = 0.34f)
                    }
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset((col + 0.5f) * stepX, (row + 0.5f) * stepY),
                )
            }
        }
    }
}

@Composable
internal fun SourcesBadgeStack(
    servers: ImmutableList<ServerAccountUi>,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    val accentColor = timbreAccentFill()
    val badges = remember(servers, accentColor) { buildSourceBadges(servers, accentColor) }
    val shapes = remember {
        listOf<Shape>(
            RoundedCornerShape(10.dp),
            CircleShape,
            RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 16.dp,
                bottomEnd = 16.dp,
                bottomStart = 16.dp,
            ),
        )
    }
    val overlapPx = (-6).dp
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        badges.forEachIndexed { index, badge ->
            val shape = shapes[index % shapes.size]
            Box(
                modifier =
                    Modifier.offset { IntOffset((overlapPx * index).roundToPx(), 0) }
                        .size(34.dp)
                        .clip(shape)
                        .background(badge.containerColor)
                        .border(width = 2.dp, color = borderColor, shape = shape),
                contentAlignment = Alignment.Center,
            ) {
                SourceBadgeContent(badge)
            }
        }
    }
}

@Composable
private fun SourceBadgeContent(badge: SourceBadgeSpec) {
    if (badge.mark != null) {
        PixelIcon(
            imageVector = badge.mark.icon,
            contentDescription = null,
            tint = badge.contentColor,
            modifier = Modifier.size(18.dp),
        )
    } else {
        Text(
            text = badge.overflowLabel,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                ),
            color = badge.contentColor,
            maxLines = 1,
        )
    }
}

internal fun buildSourceBadges(
    servers: List<ServerAccountUi>,
    accentColor: Color,
): List<SourceBadgeSpec> {
    val enabledServers = servers.filter(ServerAccountUi::isEnabled)
    val badges = mutableListOf<SourceBadgeSpec>()
    val localFiles = SourceBadgeSpec(SourceMark.LOCAL_FILES, BentoSoftStone, BentoDarkInk)
    if (enabledServers.size <= 2) {
        enabledServers.forEachIndexed { index, server ->
            val fill = if (index == 0) accentColor else BentoGreenBadge
            badges += SourceBadgeSpec(server.toSourceMark(), fill, Color.White)
        }
        badges += localFiles
    } else {
        badges += SourceBadgeSpec(enabledServers[0].toSourceMark(), accentColor, Color.White)
        badges += SourceBadgeSpec(enabledServers[1].toSourceMark(), BentoGreenBadge, Color.White)
        val remaining = enabledServers.size - 1
        badges +=
            SourceBadgeSpec(
                mark = null,
                containerColor = BentoOverflowBadgeBg,
                contentColor = Color.White,
                overflowLabel = "+$remaining",
            )
    }
    return badges
}

@Composable
internal fun AppearanceThemeSwatches(
    lightBorderColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(width = 20.dp, height = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BentoSoftStone)
                    .border(1.dp, lightBorderColor, RoundedCornerShape(6.dp)),
        )
        Box(
            modifier =
                Modifier.size(width = 20.dp, height = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BentoDarkInk),
        )
    }
}

@Composable
internal fun DownloadsDotGauge(
    activeDotColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    mutedDotColor: Color = BentoLightGreyDot,
) {
    Canvas(modifier = modifier) {
        val columns = 5
        val rows = 3
        val stepX = size.width / columns
        val stepY = size.height / rows
        val radius = minOf(stepX, stepY) * 0.34f
        for (row in 0 until rows) {
            for (col in 0 until columns) {
                val color =
                    when {
                        row == 0 -> activeDotColor
                        row == 1 && col < 2 -> accentColor
                        else -> mutedDotColor
                    }
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset((col + 0.5f) * stepX, (row + 0.5f) * stepY),
                )
            }
        }
    }
}

@Composable
internal fun VisualizerDotMatrix(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val columns = VisualizerHeights.size
        val rows = 6
        val stepX = size.width / columns
        val stepY = size.height / rows
        val radius = minOf(stepX, stepY) * 0.34f
        for (col in 0 until columns) {
            val activeHeight = VisualizerHeights[col]
            val peakRow = VisualizerPeakRows[col]
            for (row in 0 until rows) {
                val levelFromBottom = rows - row
                val color =
                    when {
                        levelFromBottom == peakRow -> accentColor
                        levelFromBottom <= activeHeight -> Color.White
                        else -> BentoMutedDarkDot
                    }
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset((col + 0.5f) * stepX, (row + 0.5f) * stepY),
                )
            }
        }
    }
}

@Composable
internal fun RadioHomeStarfield(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val baseRadius = minOf(size.width, size.height) * 0.022f
        StarfieldPoints.forEach { star ->
            drawCircle(
                color = Color.White.copy(alpha = star.alpha),
                radius = baseRadius,
                center = Offset(size.width * star.xFraction, size.height * star.yFraction),
            )
        }
        drawCircle(
            color = accentColor,
            radius = baseRadius * 2.7f,
            center = Offset(size.width * 0.58f, size.height * 0.52f),
        )
    }
}
