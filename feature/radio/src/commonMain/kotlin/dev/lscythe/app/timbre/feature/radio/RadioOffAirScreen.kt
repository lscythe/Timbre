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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.rememberDotoFontFamily
import dev.lscythe.app.timbre.core.designsystem.theme.rememberSpaceMonoFontFamily
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.radio_cd_back
import dev.lscythe.app.timbre.core.i18n.radio_nearby_header
import dev.lscythe.app.timbre.core.i18n.radio_off_air_action_random
import dev.lscythe.app.timbre.core.i18n.radio_off_air_action_try_again
import dev.lscythe.app.timbre.core.i18n.radio_off_air_action_tuning
import dev.lscythe.app.timbre.core.i18n.radio_off_air_body
import dev.lscythe.app.timbre.core.i18n.radio_off_air_eyebrow
import dev.lscythe.app.timbre.core.i18n.radio_off_air_stopped
import dev.lscythe.app.timbre.core.i18n.radio_off_air_stopped_single
import dev.lscythe.app.timbre.core.i18n.radio_off_air_title
import dev.lscythe.app.timbre.core.i18n.radio_on_air_action_listen_now
import dev.lscythe.app.timbre.core.i18n.radio_on_air_again_body
import dev.lscythe.app.timbre.core.i18n.radio_on_air_again_label
import dev.lscythe.app.timbre.core.i18n.radio_on_air_again_title
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val ANTENNA_PATTERN =
    listOf(
        "....#....",
        ".#..#..#.",
        "#...#...#",
        "#.#.#.#.#",
        "#...#...#",
        ".#.#.#.#.",
        "...#.#...",
        "..#...#..",
        "..#...#..",
    )

@Composable
internal fun RadioOffAirScreen(
    offAirState: RadioOffAirUiState,
    onBack: () -> Unit,
    onTryAgain: () -> Unit,
    onListenNow: () -> Unit,
    onRandomStation: () -> Unit,
    onSelectNearby: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = rememberSpaceMonoFontFamily()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(RadioColors.DarkCanvas)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OffAirHeader(
            offAirState = offAirState,
            onBack = onBack,
            modifier = Modifier.padding(top = 12.dp),
        )
        Spacer(modifier = Modifier.height(32.dp))
        AntennaBadge(isBackOnAir = offAirState.isBackOnAir)
        Spacer(modifier = Modifier.height(28.dp))
        OffAirStatusCopy(offAirState = offAirState)
        Spacer(modifier = Modifier.height(24.dp))
        OffAirButtons(
            offAirState = offAirState,
            onTryAgain = onTryAgain,
            onListenNow = onListenNow,
            onRandomStation = onRandomStation,
        )
        if (offAirState.nearbyStations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text =
                    stringResource(
                        I18nRes.string.radio_nearby_header,
                        offAirState.cityName.uppercase(),
                    ),
                fontFamily = mono,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = RadioColors.OnDarkSecondary,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            )
            NearbyStationsList(
                stations = offAirState.nearbyStations,
                onSelectNearby = onSelectNearby,
            )
        }
    }
}

@Composable
private fun OffAirHeader(
    offAirState: RadioOffAirUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier.size(44.dp)
                    .clip(CircleShape)
                    .border(1.dp, RadioColors.MinorTick, CircleShape)
                    .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = TimbreIcons.ChevronLeft,
                contentDescription = stringResource(I18nRes.string.radio_cd_back),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Column {
            Text(
                text =
                    stringResource(
                            I18nRes.string.radio_off_air_eyebrow,
                            offAirState.cityName.uppercase(),
                            offAirState.localTimeLabel,
                        )
                        .trimEnd(),
                fontFamily = rememberSpaceMonoFontFamily(),
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = RadioColors.OnDarkSecondary,
            )
            Text(
                text = offAirState.stationName.uppercase(),
                fontFamily = rememberDotoFontFamily(),
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun AntennaBadge(isBackOnAir: Boolean) {
    Box(
        modifier =
            Modifier.size(164.dp).clip(ScallopedCircleShape()).background(RadioColors.DarkSurface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(100.dp)) {
            val rows = ANTENNA_PATTERN.size
            val cols = ANTENNA_PATTERN[0].length
            val cell = minOf(size.width / cols, size.height / rows)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val isLit = ANTENNA_PATTERN[r][c] == '#'
                    val color =
                        when {
                            !isLit -> RadioColors.MinorTick.copy(alpha = 0.25f)
                            isBackOnAir && (r + c) % 3 == 0 -> RadioColors.RadioRed
                            else -> Color.White
                        }
                    drawCircle(
                        color = color,
                        radius = cell * 0.34f,
                        center = Offset((c + 0.5f) * cell, (r + 0.5f) * cell),
                    )
                }
            }
        }
    }
}

@Composable
private fun OffAirStatusCopy(offAirState: RadioOffAirUiState) {
    val isBack = offAirState.isBackOnAir
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text =
                if (isBack) {
                    stringResource(I18nRes.string.radio_on_air_again_label)
                } else if (offAirState.retryCount == 1) {
                    stringResource(I18nRes.string.radio_off_air_stopped_single)
                } else {
                    stringResource(I18nRes.string.radio_off_air_stopped, offAirState.retryCount)
                },
            fontFamily = rememberSpaceMonoFontFamily(),
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = if (isBack) RadioColors.OnDarkSecondary else RadioColors.RadioRed,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text =
                if (isBack) {
                    stringResource(
                        I18nRes.string.radio_on_air_again_title,
                        offAirState.stationName,
                    )
                } else {
                    stringResource(I18nRes.string.radio_off_air_title)
                },
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text =
                stringResource(
                    if (isBack) {
                        I18nRes.string.radio_on_air_again_body
                    } else {
                        I18nRes.string.radio_off_air_body
                    },
                ),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = RadioColors.OnDarkSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OffAirButtons(
    offAirState: RadioOffAirUiState,
    onTryAgain: () -> Unit,
    onListenNow: () -> Unit,
    onRandomStation: () -> Unit,
) {
    val mono = rememberSpaceMonoFontFamily()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier.weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(RadioColors.RadioRed)
                    .clickable(
                        enabled = !offAirState.isRetrying,
                        onClick = if (offAirState.isBackOnAir) onListenNow else onTryAgain,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text =
                    stringResource(
                        when {
                            offAirState.isBackOnAir -> I18nRes.string.radio_on_air_action_listen_now
                            offAirState.isRetrying -> I18nRes.string.radio_off_air_action_tuning
                            else -> I18nRes.string.radio_off_air_action_try_again
                        },
                    ),
                fontFamily = mono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp,
                color = Color.White,
            )
        }
        Box(
            modifier =
                Modifier.weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(RadioColors.DarkControl)
                    .clickable(onClick = onRandomStation),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(I18nRes.string.radio_off_air_action_random),
                fontFamily = mono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun NearbyStationsList(
    stations: ImmutableList<RadioStationUi>,
    onSelectNearby: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(RadioColors.DarkCard)
                .padding(vertical = 4.dp),
    ) {
        stations.forEach { station ->
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .clickable { onSelectNearby(station.id) }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier =
                        Modifier.size(7.dp).clip(CircleShape).background(RadioColors.RadioGreen),
                )
                Text(
                    text = station.name,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = station.genre,
                    fontFamily = rememberSpaceMonoFontFamily(),
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = RadioColors.OnDarkSecondary,
                )
            }
        }
    }
}
