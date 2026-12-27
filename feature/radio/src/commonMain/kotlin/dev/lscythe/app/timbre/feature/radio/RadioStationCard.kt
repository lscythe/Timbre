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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.rememberDotoFontFamily
import dev.lscythe.app.timbre.core.designsystem.theme.rememberSpaceMonoFontFamily
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.radio_action_listen
import dev.lscythe.app.timbre.core.i18n.radio_action_listening
import dev.lscythe.app.timbre.core.i18n.radio_cd_favorite
import dev.lscythe.app.timbre.core.i18n.radio_cd_next_station
import dev.lscythe.app.timbre.core.i18n.radio_cd_open_player
import dev.lscythe.app.timbre.core.i18n.radio_live_badge
import dev.lscythe.app.timbre.core.i18n.radio_load_failed
import dev.lscythe.app.timbre.core.i18n.radio_loading_station
import dev.lscythe.app.timbre.core.i18n.radio_no_stations
import dev.lscythe.app.timbre.core.i18n.radio_off_air_action_try_again
import dev.lscythe.app.timbre.core.resources.icons.Heart
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.Next
import dev.lscythe.app.timbre.core.resources.icons.Pause
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val EQ_COLUMNS = 6
private const val EQ_ROWS = 5
private const val EQ_TICK_MS = 180L
private const val LIVE_BLINK_MS = 540L
private const val FALLBACK_BADGE = "FM"
private const val EQ_BASE_SPEED = 0.7f
private const val EQ_COLUMN_SPEED = 0.31f
private const val EQ_SWING = 4.99f
private val ActionHeight = 56.dp
private val SideActionWidth = 64.dp

@Composable
internal fun RadioStationCard(
    uiState: RadioUiState,
    actions: RadioScreenActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(RadioColors.CardSurface)
                .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StationHeaderRow(uiState = uiState, onOpenPlayer = actions.onOpenPlayer)
        if (uiState.isLoadFailed) {
            PlayButton(
                group = rememberRadioPressGroup(),
                label = stringResource(I18nRes.string.radio_off_air_action_try_again),
                icon = null,
                isEnabled = true,
                onClick = actions.onRetryLoad,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            StationActionRow(uiState = uiState, actions = actions)
        }
    }
}

@Composable
private fun StationHeaderRow(uiState: RadioUiState, onOpenPlayer: () -> Unit) {
    val station = uiState.selectedStation
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    enabled = uiState.isInPlayer,
                    onClickLabel = stringResource(I18nRes.string.radio_cd_open_player),
                    role = Role.Button,
                    onClick = onOpenPlayer,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier.size(56.dp)
                    .clip(ScallopedCircleShape(lobes = 6 + uiState.selectedStationIndex % 4 * 2))
                    .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = station?.monogram ?: FALLBACK_BADGE,
                fontFamily = rememberDotoFontFamily(),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = RadioColors.OnLightPrimary,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (station == null) {
                StationPlaceholder(uiState.isLoading, uiState.isLoadFailed)
            } else {
                StationDetails(station, uiState.isInPlayer, uiState.isListening)
            }
        }
        DotMatrixEqualizer(
            isPlaying = uiState.isListening,
            modifier = Modifier.size(width = 45.dp, height = 33.dp),
        )
    }
}

@Composable
private fun StationPlaceholder(isLoading: Boolean, isLoadFailed: Boolean) {
    Text(
        text =
            stringResource(
                when {
                    isLoading -> I18nRes.string.radio_loading_station
                    isLoadFailed -> I18nRes.string.radio_load_failed
                    else -> I18nRes.string.radio_no_stations
                },
            ),
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        color = Color.White,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun StationDetails(station: RadioStationUi, isInPlayer: Boolean, isListening: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LiveDot(isPlaying = isListening)
            Text(
                text =
                    listOfNotNull(
                            stringResource(I18nRes.string.radio_live_badge),
                            station.frequencyLabel,
                            station.genre,
                        )
                        .joinToString(" · "),
                fontFamily = rememberSpaceMonoFontFamily(),
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = RadioColors.OnDarkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = station.name,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isInPlayer) {
                Text(text = "›", fontSize = 17.sp, color = RadioColors.OnDarkSecondary)
            }
        }
        Text(
            text = station.subtitle,
            fontSize = 12.sp,
            color = RadioColors.OnDarkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StationActionRow(uiState: RadioUiState, actions: RadioScreenActions) {
    val group = rememberRadioPressGroup()
    val isEnabled = uiState.selectedStation != null
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FavoriteButton(
            group = group,
            isFavorite = uiState.selectedStation?.isFavorite == true,
            isEnabled = isEnabled,
            onClick = actions.onToggleFavorite,
        )
        PlayButton(
            group = group,
            label =
                stringResource(
                    if (uiState.isListening) {
                        I18nRes.string.radio_action_listening
                    } else {
                        I18nRes.string.radio_action_listen
                    },
                ),
            icon = if (uiState.isListening) TimbreIcons.Pause else TimbreIcons.PlayFilled,
            isEnabled = isEnabled,
            onClick = actions.onToggleListen,
            modifier = Modifier.weight(1f),
        )
        RadioPressButton(
            group = group,
            index = 2,
            color = RadioColors.CardControl,
            height = ActionHeight,
            width = SideActionWidth,
            isEnabled = isEnabled,
            onClick = actions.onNextStation,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Next,
                contentDescription = stringResource(I18nRes.string.radio_cd_next_station),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun FavoriteButton(
    group: RadioPressGroup,
    isFavorite: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    RadioPressButton(
        group = group,
        index = 0,
        color = if (isFavorite) Color.White else RadioColors.CardControl,
        height = ActionHeight,
        width = SideActionWidth,
        restingRadius = if (isFavorite) 18.dp else ActionHeight / 2,
        isEnabled = isEnabled,
        onClick = onClick,
    ) {
        PixelIcon(
            imageVector = if (isFavorite) TimbreIcons.HeartFilled else TimbreIcons.Heart,
            contentDescription = stringResource(I18nRes.string.radio_cd_favorite),
            tint = if (isFavorite) RadioColors.RadioRed else Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun PlayButton(
    group: RadioPressGroup,
    label: String,
    icon: ImageVector?,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RadioPressButton(
        group = group,
        index = 1,
        color = RadioColors.RadioRed,
        height = ActionHeight,
        restingRadius = 18.dp,
        isEnabled = isEnabled,
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                PixelIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = label,
                fontFamily = rememberSpaceMonoFontFamily(),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun LiveDot(isPlaying: Boolean) {
    val tick = rememberTicker(isRunning = isPlaying, periodMs = LIVE_BLINK_MS)
    Canvas(modifier = Modifier.size(7.dp)) {
        val isLit = isPlaying && tick.intValue % 2 == 0
        drawCircle(if (isLit) RadioColors.RadioRed else RadioColors.RadioRedDim)
    }
}

@Composable
private fun DotMatrixEqualizer(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val tick = rememberTicker(isRunning = isPlaying, periodMs = EQ_TICK_MS)
    Canvas(modifier = modifier) {
        val columnStep = 8.dp.toPx()
        val rowStep = 7.dp.toPx()
        val radius = 2.5.dp.toPx()
        repeat(EQ_COLUMNS) { column ->
            val litRows = if (isPlaying) litRows(tick.intValue, column) else 1
            repeat(EQ_ROWS) { row ->
                drawCircle(
                    color =
                        when {
                            row >= litRows -> RadioColors.EqualizerOff
                            row == EQ_ROWS - 1 -> RadioColors.RadioRed
                            else -> Color.White
                        },
                    radius = radius,
                    center =
                        Offset(radius + column * columnStep, size.height - radius - row * rowStep),
                )
            }
        }
    }
}

private fun litRows(tick: Int, column: Int): Int {
    val speed = EQ_BASE_SPEED + column * EQ_COLUMN_SPEED
    return 1 + (EQ_SWING * abs(sin(tick * speed + column))).toInt()
}

@Composable
private fun rememberTicker(isRunning: Boolean, periodMs: Long): IntState {
    val tick = remember { mutableIntStateOf(0) }
    LaunchedEffect(isRunning, periodMs) {
        while (isRunning) {
            delay(periodMs)
            tick.intValue++
        }
    }
    return tick
}
