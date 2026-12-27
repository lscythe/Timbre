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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_queue_title
import dev.lscythe.app.timbre.core.i18n.radio_player_dock_also_in
import dev.lscythe.app.timbre.feature.player.RadioPlayerUiState
import dev.lscythe.app.timbre.feature.player.miniplayer.RadioLiveAccentRed
import org.jetbrains.compose.resources.stringResource

private val RadioChromeSurfaceDark = Color(0xFF171717)
private val RadioChromeBorderColor = Color(0xFF282828)
private val RadioChromeSubtleText = Color(0xFFA0A0A0)
private val RadioDockHeight = 52.dp
private val RadioDockCorner = 26.dp
private const val SECONDS_PER_MINUTE = 60L

@Composable
internal fun RadioBottomDock(
    radio: RadioPlayerUiState,
    actions: RadioNowPlayingActions,
) {
    RadioCityDockButton(
        cityName = radio.queueCityName,
        nextStationName = radio.nextStationName ?: radio.stationName,
        stationCount = radio.cityStations.size.coerceAtLeast(1),
        onClick = actions.onOpenCityStations,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RadioCityDockButton(
    cityName: String?,
    nextStationName: String,
    stationCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(RadioDockCorner),
        color = RadioChromeSurfaceDark,
        contentColor = Color.White,
        modifier = modifier.height(RadioDockHeight),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text =
                    cityName?.let { city ->
                        stringResource(I18nRes.string.radio_player_dock_also_in, city.uppercase())
                    } ?: stringResource(I18nRes.string.player_queue_title),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                color = RadioLiveAccentRed,
                maxLines = 1,
            )
            Text(
                text = nextStationName,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier =
                    Modifier.size(28.dp).clip(CircleShape).background(RadioChromeBorderColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stationCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = RadioChromeSubtleText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun RadioCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    containerColor: Color,
    border: BorderStroke?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = Color.White,
        border = border,
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

internal fun formatElapsed(totalSeconds: Long): String {
    val minutes = (totalSeconds / SECONDS_PER_MINUTE).toString().padStart(2, '0')
    val seconds = (totalSeconds % SECONDS_PER_MINUTE).toString().padStart(2, '0')
    return "$minutes:$seconds"
}
