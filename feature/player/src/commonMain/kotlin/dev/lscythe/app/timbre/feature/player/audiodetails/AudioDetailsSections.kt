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

package dev.lscythe.app.timbre.feature.player.audiodetails

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery
import dev.lscythe.app.timbre.core.i18n.player_audio_details_file
import dev.lscythe.app.timbre.core.i18n.player_audio_details_meter_idle
import dev.lscythe.app.timbre.core.i18n.player_audio_details_meter_peak
import dev.lscythe.app.timbre.core.i18n.player_audio_details_output_level
import dev.lscythe.app.timbre.core.i18n.player_audio_details_signal_path
import dev.lscythe.app.timbre.core.resources.icons.CircleFilled
import dev.lscythe.app.timbre.core.resources.icons.SquareFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val METER_DOT_COUNT = 24
private const val METER_TICK_MS = 140L
private const val METER_UNLIT_ALPHA = 0.22f
private const val SIGNAL_CONNECTOR_DOT_COUNT = 3
private const val SIGNAL_CONNECTOR_ALPHA = 0.45f
private const val METER_MIN_ACTIVE_DOTS = 10
private const val METER_SWING_DOTS = 9
private const val METER_PHASE_STEP = 0.72
private const val METER_RIGHT_PHASE_OFFSET = 1.4
private const val METER_DB_BASE = -14.0
private const val METER_DB_RANGE = 11.5
private const val TENTHS_FACTOR = 10

private val CardCornerRadius = 22.dp
private val SectionHeaderLetterSpacing = 1.2.sp
private val SignalNodeColumnWidth = 24.dp
private val SignalNodeSize = 12.dp
private val SignalConnectorHeight = 18.dp
private val SignalConnectorDotSize = 4.dp
private val SignalRowSpacing = 14.dp
private val SignalRowBottomPadding = 10.dp
private val TelemetryCardPadding = 18.dp
private val TelemetryCardSpacing = 12.dp
private val TelemetryInnerSpacing = 6.dp
private val MeterCardPadding = 18.dp
private val MeterRowSpacing = 10.dp
private val MeterChannelLabelWidth = 18.dp
private val MeterDotHeight = 14.dp
private val MeterDotSize = 8.dp
private val SpecRowVerticalPadding = 13.dp
private val SpecValueStartPadding = 16.dp

@Composable
internal fun SignalPathSection(
    stages: ImmutableList<SignalPathStageUi>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(SignalRowBottomPadding),
    ) {
        AudioSectionCaption(text = stringResource(I18nRes.string.player_audio_details_signal_path))
        Column(modifier = Modifier.fillMaxWidth()) {
            stages.forEachIndexed { index, stage ->
                SignalPathRow(
                    stage = stage,
                    showConnector = index < stages.lastIndex,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SignalPathRow(
    stage: SignalPathStageUi,
    showConnector: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(SignalRowSpacing),
    ) {
        SignalPathIndicatorColumn(shape = stage.shape, showConnector = showConnector)
        SignalPathStageContent(stage = stage, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SignalPathStageContent(
    stage: SignalPathStageUi,
    modifier: Modifier = Modifier,
) {
    val trailingColor =
        if (stage.isTrailingAccented) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = SignalRowBottomPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SignalRowSpacing),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stage.title.asString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stage.subtitle.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stage.trailingValue.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = trailingColor,
                maxLines = 1,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SignalPathIndicatorColumn(
    shape: SignalNodeShape,
    showConnector: Boolean,
    modifier: Modifier = Modifier,
) {
    val nodeColor =
        if (shape == SignalNodeShape.ACCENT_CIRCLE) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val connectorColor =
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = SIGNAL_CONNECTOR_ALPHA)

    Column(
        modifier = modifier.width(SignalNodeColumnWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PixelIcon(
            imageVector =
                if (shape == SignalNodeShape.SQUARE) {
                    TimbreIcons.SquareFilled
                } else {
                    TimbreIcons.CircleFilled
                },
            contentDescription = null,
            tint = nodeColor,
            modifier = Modifier.padding(top = 4.dp).size(SignalNodeSize),
        )
        if (showConnector) {
            val dotPainter = rememberVectorPainter(TimbreIcons.CircleFilled)
            val connectorTint = remember(connectorColor) { ColorFilter.tint(connectorColor) }
            Canvas(
                modifier =
                    Modifier.padding(vertical = 4.dp)
                        .height(SignalConnectorHeight)
                        .width(SignalConnectorDotSize),
            ) {
                val dotSize = SignalConnectorDotSize.toPx()
                val step = size.height / (SIGNAL_CONNECTOR_DOT_COUNT + 1).toFloat()
                for (dotIndex in 1..SIGNAL_CONNECTOR_DOT_COUNT) {
                    drawPixelDot(
                        painter = dotPainter,
                        tint = connectorTint,
                        center = Offset(size.width / 2f, step * dotIndex),
                        diameter = dotSize,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TelemetryCardsRow(
    bitrateTitle: UiText,
    bitrateValue: String,
    bitrateCaption: UiText,
    deliveryValue: UiText,
    deliveryCaption: UiText,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(TelemetryCardSpacing),
    ) {
        TelemetryMetricCard(
            title = bitrateTitle.asString(),
            value = bitrateValue,
            caption = bitrateCaption.asString(),
            modifier = Modifier.weight(1f),
        )
        TelemetryMetricCard(
            title = stringResource(I18nRes.string.player_audio_details_delivery),
            value = deliveryValue.asString(),
            caption = deliveryCaption.asString(),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TelemetryMetricCard(
    title: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TelemetryCardPadding),
            verticalArrangement = Arrangement.spacedBy(TelemetryInnerSpacing),
        ) {
            AudioSectionCaption(text = title)
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun OutputLevelMeterCard(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            delay(METER_TICK_MS)
            tick++
        }
    }

    val leftCount = computeMeterDots(tick = tick, isPlaying = isPlaying, phaseOffset = 0.0)
    val rightCount =
        computeMeterDots(tick = tick, isPlaying = isPlaying, phaseOffset = METER_RIGHT_PHASE_OFFSET)
    val peakFraction = maxOf(leftCount, rightCount).toDouble() / METER_DOT_COUNT.toDouble()
    val peakReadout =
        if (!isPlaying) {
            stringResource(I18nRes.string.player_audio_details_meter_idle)
        } else {
            val dbTenths =
                ((METER_DB_BASE + peakFraction * METER_DB_RANGE) * TENTHS_FACTOR).roundToInt()
            val whole = dbTenths / TENTHS_FACTOR
            val frac = abs(dbTenths % TENTHS_FACTOR)
            stringResource(I18nRes.string.player_audio_details_meter_peak, "$whole.$frac")
        }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(MeterCardPadding),
            verticalArrangement = Arrangement.spacedBy(MeterRowSpacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AudioSectionCaption(
                    text = stringResource(I18nRes.string.player_audio_details_output_level),
                )
                Text(
                    text = peakReadout,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            ChannelDotMeterRow(label = "L", litCount = leftCount)
            ChannelDotMeterRow(label = "R", litCount = rightCount)
        }
    }
}

@Composable
private fun ChannelDotMeterRow(
    label: String,
    litCount: Int,
    modifier: Modifier = Modifier,
) {
    val meterColor = MaterialTheme.colorScheme.onSurfaceVariant
    val litTint = remember(meterColor) { ColorFilter.tint(meterColor) }
    val unlitTint =
        remember(meterColor) { ColorFilter.tint(meterColor.copy(alpha = METER_UNLIT_ALPHA)) }
    val dotPainter = rememberVectorPainter(TimbreIcons.CircleFilled)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MeterRowSpacing),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(MeterChannelLabelWidth),
        )
        Canvas(modifier = Modifier.weight(1f).height(MeterDotHeight)) {
            val dotSize = MeterDotSize.toPx()
            val usableWidth = (size.width - dotSize).coerceAtLeast(1f)
            val centerY = size.height / 2f
            for (index in 0 until METER_DOT_COUNT) {
                val x =
                    dotSize / 2f + usableWidth * index.toFloat() / (METER_DOT_COUNT - 1).toFloat()
                drawPixelDot(
                    painter = dotPainter,
                    tint = if (index < litCount) litTint else unlitTint,
                    center = Offset(x, centerY),
                    diameter = dotSize,
                )
            }
        }
    }
}

private fun DrawScope.drawPixelDot(
    painter: Painter,
    tint: ColorFilter,
    center: Offset,
    diameter: Float,
) {
    translate(left = center.x - diameter / 2f, top = center.y - diameter / 2f) {
        with(painter) { draw(size = Size(diameter, diameter), colorFilter = tint) }
    }
}

@Composable
internal fun FileSpecSection(
    specs: ImmutableList<AudioSpecRowUi>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        AudioSectionCaption(
            text = stringResource(I18nRes.string.player_audio_details_file),
            modifier = Modifier.padding(bottom = SignalRowBottomPadding),
        )
        specs.forEachIndexed { index, spec ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = SpecRowVerticalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = spec.label.asString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = spec.value.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = SpecValueStartPadding),
                    textAlign = TextAlign.End,
                )
            }
            if (index < specs.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
internal fun AudioSectionCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style =
            MaterialTheme.typography.labelSmall.copy(
                letterSpacing = SectionHeaderLetterSpacing,
                fontWeight = FontWeight.Bold,
            ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = modifier,
    )
}

private fun computeMeterDots(
    tick: Int,
    isPlaying: Boolean,
    phaseOffset: Double,
): Int {
    if (!isPlaying) return 0
    val primaryWave = (sin(tick * METER_PHASE_STEP + phaseOffset) + 1.0) / 2.0
    val harmonicWave = (sin(tick * PI * 0.43 + phaseOffset * 2.0) + 1.0) / 2.0
    val normalized = (primaryWave * 0.65 + harmonicWave * 0.35).coerceIn(0.0, 1.0)
    return (METER_MIN_ACTIVE_DOTS + (normalized * METER_SWING_DOTS).roundToInt()).coerceIn(
        1,
        METER_DOT_COUNT,
    )
}
