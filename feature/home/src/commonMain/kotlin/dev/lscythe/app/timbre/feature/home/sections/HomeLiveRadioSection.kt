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

package dev.lscythe.app.timbre.feature.home.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.home_live_radio_live_badge
import dev.lscythe.app.timbre.core.i18n.home_live_radio_open_map
import dev.lscythe.app.timbre.core.i18n.home_live_radio_preview_badge_sf
import dev.lscythe.app.timbre.core.i18n.home_live_radio_preview_eyebrow
import dev.lscythe.app.timbre.core.i18n.home_live_radio_preview_show
import dev.lscythe.app.timbre.core.i18n.home_live_radio_preview_station
import dev.lscythe.app.timbre.core.i18n.home_live_radio_preview_world_city
import dev.lscythe.app.timbre.core.i18n.home_live_radio_preview_world_station
import dev.lscythe.app.timbre.core.i18n.home_live_radio_preview_world_time
import dev.lscythe.app.timbre.core.i18n.home_live_radio_title
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import org.jetbrains.compose.resources.stringResource

private val RadioCardShape = RoundedCornerShape(28.dp)
private val RadioCardHeight = 188.dp
private val FeaturedRadioCardWidth = 244.dp
private val WorldRadioCardWidth = 176.dp
private val RadioBadgeSize = 52.dp
private val LiveDotSize = 6.dp
private val RadioCardGap = 12.dp

/** Horizontal preview shelf for the upcoming Live radio & world map experience. */
@Composable
internal fun HomeLiveRadioSection(
    onLiveRadioClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "home:live_radio")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeSectionHeader(
            title = stringResource(I18nRes.string.home_live_radio_title),
            modifier = Modifier.padding(horizontal = HomeHorizontalPadding),
            trailingContent = {
                HomeUnderlinedAction(
                    text = stringResource(I18nRes.string.home_live_radio_open_map),
                    onClick = onLiveRadioClick,
                )
            },
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = HomeHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(RadioCardGap),
            modifier = Modifier.fillMaxWidth(),
        ) {
            item(key = "live_radio_featured", contentType = "live_radio_featured") {
                FeaturedLiveRadioCard(onClick = onLiveRadioClick)
            }
            item(key = "live_radio_world", contentType = "live_radio_world") {
                WorldLiveRadioCard(onClick = onLiveRadioClick)
            }
        }
    }
}

@Composable
private fun FeaturedLiveRadioCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RadioCardShape,
        color = homeHeroDarkSurfaceColor(),
        contentColor = Color.White,
        modifier = Modifier.width(FeaturedRadioCardWidth).heightIn(min = RadioCardHeight),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = RadioCardHeight).padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            FeaturedRadioTopRow()
            FeaturedRadioCopyColumn()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeaturedRadioTopRow() {
    val sunnyShape = MaterialShapes.Sunny.toShape()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier.size(RadioBadgeSize).clip(sunnyShape).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(I18nRes.string.home_live_radio_preview_badge_sf),
                style =
                    MaterialTheme.typography.titleSmall.copy(
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                    ),
                color = HomeDarkCardSurface,
                maxLines = 1,
            )
        }
        LiveRadioPillBadge()
    }
}

@Composable
private fun FeaturedRadioCopyColumn() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(I18nRes.string.home_live_radio_preview_eyebrow),
            style =
                MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.sp),
            color = HomeDarkSubtleText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(I18nRes.string.home_live_radio_preview_station),
            style =
                MaterialTheme.typography.displaySmall.copy(
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    letterSpacing = 1.sp,
                ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(I18nRes.string.home_live_radio_preview_show),
            style = MaterialTheme.typography.bodySmall,
            color = HomeDarkSubtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LiveRadioPillBadge() {
    Surface(
        shape = CircleShape,
        color = timbreAccentFill(),
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(LiveDotSize).clip(CircleShape).background(Color.White))
            Text(
                text = stringResource(I18nRes.string.home_live_radio_live_badge),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WorldLiveRadioCard(onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        shape = RadioCardShape,
        color = homeCardSurfaceColor(),
        contentColor = colorScheme.onSurface,
        modifier = Modifier.width(WorldRadioCardWidth).heightIn(min = RadioCardHeight),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = RadioCardHeight).padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(I18nRes.string.home_live_radio_preview_world_time),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    ),
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(I18nRes.string.home_live_radio_preview_world_city),
                    style =
                        MaterialTheme.typography.displaySmall.copy(
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            letterSpacing = 1.sp,
                        ),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(I18nRes.string.home_live_radio_preview_world_station),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
