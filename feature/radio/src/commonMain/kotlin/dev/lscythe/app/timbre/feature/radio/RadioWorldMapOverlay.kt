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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.rememberDotoFontFamily
import dev.lscythe.app.timbre.core.designsystem.theme.rememberSpaceMonoFontFamily
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.radio_cd_clear_home
import dev.lscythe.app.timbre.core.i18n.radio_cd_collapse_map
import dev.lscythe.app.timbre.core.i18n.radio_cd_expand_map
import dev.lscythe.app.timbre.core.i18n.radio_cd_fly_home
import dev.lscythe.app.timbre.core.i18n.radio_cd_random_station
import dev.lscythe.app.timbre.core.i18n.radio_cd_set_home
import dev.lscythe.app.timbre.core.i18n.radio_drag_hint
import dev.lscythe.app.timbre.core.i18n.radio_fly_home_hint
import dev.lscythe.app.timbre.core.i18n.radio_home_city_badge
import dev.lscythe.app.timbre.core.i18n.radio_local_time_suffix
import dev.lscythe.app.timbre.core.i18n.radio_station_count_single
import dev.lscythe.app.timbre.core.i18n.radio_stations_count
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Expand
import dev.lscythe.app.timbre.core.resources.icons.Home
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import org.jetbrains.compose.resources.stringResource

private val ToolSize = 48.dp
private val ToolOnRadius = 18.dp

@Composable
internal fun RadioWorldMapOverlay(
    uiState: RadioUiState,
    actions: RadioScreenActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        WorldMapHeader(
            uiState = uiState,
            modifier =
                Modifier.align(Alignment.TopCenter).padding(horizontal = 18.dp, vertical = 16.dp),
        )
        WorldMapTools(
            uiState = uiState,
            actions = actions,
            modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp),
        )
    }
}

@Composable
private fun WorldMapHeader(uiState: RadioUiState, modifier: Modifier = Modifier) {
    val city = uiState.selectedCity
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = city?.name?.uppercase().orEmpty(),
                fontFamily = rememberDotoFontFamily(),
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 26.sp,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    city
                        ?.let { shownCity ->
                            stringResource(
                                I18nRes.string.radio_local_time_suffix,
                                shownCity.country.uppercase(),
                                uiState.localTimeLabel,
                            )
                        }
                        .orEmpty(),
                fontFamily = rememberSpaceMonoFontFamily(),
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = RadioColors.OnDarkSecondary,
            )
        }
        StationCountPill(uiState.stations.size)
    }
}

@Composable
private fun StationCountPill(count: Int) {
    Row(
        modifier =
            Modifier.height(28.dp)
                .clip(CircleShape)
                .background(RadioColors.DarkControl)
                .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.size(6.dp).background(RadioColors.RadioRed, CircleShape))
        Text(
            text =
                if (count == 1) {
                    stringResource(I18nRes.string.radio_station_count_single)
                } else {
                    stringResource(I18nRes.string.radio_stations_count, count)
                },
            fontFamily = rememberSpaceMonoFontFamily(),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = Color.White,
        )
    }
}

@Composable
private fun WorldMapTools(
    uiState: RadioUiState,
    actions: RadioScreenActions,
    modifier: Modifier = Modifier,
) {
    val group = rememberRadioPressGroup()
    val isHome = uiState.isCurrentCityHome
    val homeToFlyTo = uiState.homeCityId?.takeUnless { isHome }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MapTool(
            group = group,
            index = 0,
            icon = TimbreIcons.Home,
            contentDescription =
                stringResource(
                    when {
                        isHome -> I18nRes.string.radio_cd_clear_home
                        homeToFlyTo != null -> I18nRes.string.radio_cd_fly_home
                        else -> I18nRes.string.radio_cd_set_home
                    },
                ),
            isOn = isHome,
            onClick = {
                if (homeToFlyTo != null) {
                    actions.onSelectCity(homeToFlyTo)
                } else {
                    actions.onToggleHomeCity()
                }
            },
        )
        MapTool(
            group = group,
            index = 1,
            icon = TimbreIcons.Shuffle,
            contentDescription = stringResource(I18nRes.string.radio_cd_random_station),
            isOn = false,
            onClick = actions.onRandomStation,
        )
        Text(
            text =
                when {
                    isHome ->
                        stringResource(
                            I18nRes.string.radio_home_city_badge,
                            uiState.selectedCity?.name?.uppercase().orEmpty(),
                        )
                    homeToFlyTo != null -> stringResource(I18nRes.string.radio_fly_home_hint)
                    else -> stringResource(I18nRes.string.radio_drag_hint)
                },
            fontFamily = rememberSpaceMonoFontFamily(),
            fontSize = 10.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.sp,
            color = RadioColors.OnDarkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 6.dp),
        )
        MapTool(
            group = group,
            index = 2,
            icon = if (uiState.isFullscreenMap) TimbreIcons.Close else TimbreIcons.Expand,
            contentDescription =
                stringResource(
                    if (uiState.isFullscreenMap) {
                        I18nRes.string.radio_cd_collapse_map
                    } else {
                        I18nRes.string.radio_cd_expand_map
                    },
                ),
            isOn = uiState.isFullscreenMap,
            onClick = actions.onToggleFullscreenMap,
        )
    }
}

@Composable
private fun MapTool(
    group: RadioPressGroup,
    index: Int,
    icon: ImageVector,
    contentDescription: String,
    isOn: Boolean,
    onClick: () -> Unit,
) {
    RadioPressButton(
        group = group,
        index = index,
        color = if (isOn) Color.White else RadioColors.DarkControl,
        height = ToolSize,
        width = ToolSize,
        restingRadius = if (isOn) ToolOnRadius else ToolSize / 2,
        onClick = onClick,
    ) {
        PixelIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isOn) RadioColors.OnLightPrimary else Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}
