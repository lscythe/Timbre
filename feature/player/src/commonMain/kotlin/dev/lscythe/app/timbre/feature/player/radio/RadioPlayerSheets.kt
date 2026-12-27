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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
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
import dev.lscythe.app.timbre.core.designsystem.component.sheet.SheetCloseButton
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreBottomSheet
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreDarkColorScheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_queue_title
import dev.lscythe.app.timbre.core.i18n.radio_player_city_stations_title
import dev.lscythe.app.timbre.core.i18n.radio_player_on_air
import dev.lscythe.app.timbre.core.i18n.radio_player_open_world_map
import dev.lscythe.app.timbre.core.i18n.radio_player_option_share
import dev.lscythe.app.timbre.core.i18n.radio_player_option_show_on_map
import dev.lscythe.app.timbre.core.i18n.radio_player_option_sleep_minutes
import dev.lscythe.app.timbre.core.i18n.radio_player_option_sleep_off
import dev.lscythe.app.timbre.core.i18n.radio_player_option_sleep_timer
import dev.lscythe.app.timbre.core.i18n.radio_player_option_website
import dev.lscythe.app.timbre.core.i18n.radio_player_option_website_meta
import dev.lscythe.app.timbre.core.resources.icons.ExternalLink
import dev.lscythe.app.timbre.core.resources.icons.Map
import dev.lscythe.app.timbre.core.resources.icons.Moon
import dev.lscythe.app.timbre.core.resources.icons.MoonFilled
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.player.RadioPlayerUiState
import dev.lscythe.app.timbre.feature.player.RadioQueueStationUi
import dev.lscythe.app.timbre.feature.player.miniplayer.RadioLiveAccentRed
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val RadioSheetBg = Color(0xFF141414)
private val RadioSheetTile = Color(0xFF232323)
private val RadioSheetSubtle = Color(0xFF9E9E9E)
private val RadioSheetMaxHeight = 560.dp
private val RadioSheetHorizontalPadding = 20.dp
private val RadioOptionIconSize = 40.dp
private val RadioOptionCorner = 12.dp
private val RadioActionHeight = 52.dp

private val RadioDarkSheetColors =
    TimbreDarkColorScheme.copy(
        background = RadioSheetBg,
        surface = RadioSheetBg,
        surfaceContainerLowest = RadioSheetTile,
        surfaceContainerHigh = RadioSheetTile,
    )

@Immutable
internal data class RadioStationOptionsActions(
    val onShare: () -> Unit,
    val onOpenWebsite: () -> Unit,
    val onCycleSleepTimer: () -> Unit,
    val onShowOnMap: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DarkRadioBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = RadioDarkSheetColors) {
        CompositionLocalProvider(LocalTimbreDarkTheme provides true) {
            TimbreBottomSheet(
                onDismissRequest = onDismiss,
                containerColor = RadioSheetBg,
                contentColor = Color.White,
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun RadioCityStationsSheet(
    cityName: String?,
    stations: ImmutableList<RadioQueueStationUi>,
    onSelectStation: (Int) -> Unit,
    onOpenWorldMap: () -> Unit,
    onDismiss: () -> Unit,
) {
    DarkRadioBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier =
                Modifier.fillMaxWidth().heightIn(max = RadioSheetMaxHeight).navigationBarsPadding(),
        ) {
            RadioSheetHeader(
                title =
                    cityName?.let { city ->
                        stringResource(
                            I18nRes.string.radio_player_city_stations_title,
                            city.uppercase(),
                        )
                    } ?: stringResource(I18nRes.string.player_queue_title),
                onDismiss = onDismiss,
            )
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                contentPadding =
                    PaddingValues(
                        horizontal = RadioSheetHorizontalPadding,
                        vertical = 10.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = stations,
                    key = { station -> "${station.stationId}_${station.index}" },
                    contentType = { "radio_city_station" },
                ) { station ->
                    RadioCityStationRow(
                        station = station,
                        onClick = { onSelectStation(station.index) },
                    )
                }
            }
            Surface(
                onClick = onOpenWorldMap,
                shape = CircleShape,
                color = RadioSheetTile,
                contentColor = Color.White,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = RadioSheetHorizontalPadding, vertical = 14.dp)
                        .height(RadioActionHeight),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(I18nRes.string.radio_player_open_world_map),
                        style =
                            MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioCityStationRow(
    station: RadioQueueStationUi,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        contentColor = Color.White,
        shape = RoundedCornerShape(RadioOptionCorner),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RadioScallopedBadge(
                monogram = station.monogram,
                sizeDp = 50,
                isActive = station.isCurrent,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (station.isCurrent) RadioLiveAccentRed else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        listOfNotNull(station.frequencyLabel, station.genre.uppercase())
                            .joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = RadioSheetSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (station.isCurrent) {
                Text(
                    text = stringResource(I18nRes.string.radio_player_on_air),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    color = RadioLiveAccentRed,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RadioStationOptionsSheet(
    radio: RadioPlayerUiState,
    sleepTimerMinutes: Int?,
    actions: RadioStationOptionsActions,
    onDismiss: () -> Unit,
) {
    val sleepMeta =
        if (sleepTimerMinutes != null) {
            stringResource(I18nRes.string.radio_player_option_sleep_minutes, sleepTimerMinutes)
        } else {
            stringResource(I18nRes.string.radio_player_option_sleep_off)
        }
    DarkRadioBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 14.dp),
        ) {
            RadioSheetHeader(
                title = radio.stationName.uppercase(),
                onDismiss = onDismiss,
            )
            RadioOptionRow(
                icon = TimbreIcons.Share,
                label = stringResource(I18nRes.string.radio_player_option_share),
                meta = null,
                onClick = actions.onShare,
            )
            if (radio.homepageUrl != null) {
                RadioOptionRow(
                    icon = TimbreIcons.ExternalLink,
                    label = stringResource(I18nRes.string.radio_player_option_website),
                    meta = stringResource(I18nRes.string.radio_player_option_website_meta),
                    onClick = actions.onOpenWebsite,
                )
            }
            RadioOptionRow(
                icon = if (sleepTimerMinutes != null) TimbreIcons.MoonFilled else TimbreIcons.Moon,
                label = stringResource(I18nRes.string.radio_player_option_sleep_timer),
                meta = sleepMeta,
                onClick = actions.onCycleSleepTimer,
            )
            RadioOptionRow(
                icon = TimbreIcons.Map,
                label = stringResource(I18nRes.string.radio_player_option_show_on_map),
                meta = radio.cityName.uppercase(),
                onClick = actions.onShowOnMap,
            )
        }
    }
}

@Composable
private fun RadioOptionRow(
    icon: ImageVector,
    label: String,
    meta: String?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = RadioSheetHorizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(RadioOptionIconSize)
                        .clip(RoundedCornerShape(RadioOptionCorner))
                        .background(RadioSheetTile),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = RadioSheetSubtle,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RadioSheetHeader(
    title: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = RadioSheetHorizontalPadding)
                .padding(top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        SheetCloseButton(onClick = onDismiss)
    }
}
