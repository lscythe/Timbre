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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotMatrixSkeleton
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_retry
import dev.lscythe.app.timbre.core.i18n.home_live_radio_for_you
import dev.lscythe.app.timbre.core.i18n.home_live_radio_home_city
import dev.lscythe.app.timbre.core.i18n.home_live_radio_live_badge
import dev.lscythe.app.timbre.core.i18n.home_live_radio_open_map
import dev.lscythe.app.timbre.core.i18n.home_live_radio_play_station
import dev.lscythe.app.timbre.core.i18n.home_live_radio_time_there
import dev.lscythe.app.timbre.core.i18n.home_live_radio_title
import dev.lscythe.app.timbre.core.i18n.home_live_radio_unavailable
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.home.HomeLiveRadioUiState
import dev.lscythe.app.timbre.feature.home.HomeRadioCardUi
import dev.lscythe.app.timbre.feature.home.HomeScreenActions
import org.jetbrains.compose.resources.stringResource

private val FeaturedCardShape = RoundedCornerShape(28.dp)
private val WorldCardShape = RoundedCornerShape(24.dp)
private val RadioCardHeight = 168.dp
private val FeaturedCardWidth = 232.dp
private val WorldCardWidth = 132.dp
private val RadioCardPadding = 14.dp
private val RadioCardGap = 10.dp
private val LivePillHeight = 26.dp
private val LiveDotSize = 6.dp
private const val LOADING_WORLD_CARDS = 2
private const val ON_ACCENT_SECONDARY_ALPHA = 0.85f

@Composable
internal fun HomeLiveRadioSection(
    state: HomeLiveRadioUiState,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier,
) {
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
                    onClick = actions.onOpenRadioMap,
                )
            },
        )
        if (!state.isLoading && state.featured == null && state.world.isEmpty()) {
            LiveRadioUnavailable(onRetry = actions.onRetryLiveRadio)
        } else {
            LiveRadioShelf(state = state, onPlayStation = actions.onPlayRadioStation)
        }
    }
}

@Composable
private fun LiveRadioShelf(state: HomeLiveRadioUiState, onPlayStation: (String) -> Unit) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "home:live_radio")

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = HomeHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(RadioCardGap),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (state.isLoading) {
            loadingCards()
        } else {
            state.featured?.let { card ->
                item(key = "featured:${card.stationId}", contentType = "live_radio_featured") {
                    FeaturedLiveRadioCard(
                        card = card,
                        isFromHomeCity = state.isFeaturedFromHomeCity,
                        onPlay = { onPlayStation(card.stationId) },
                    )
                }
            }
            itemsIndexed(
                items = state.world,
                key = { _, card -> "world:${card.stationId}" },
                contentType = { _, _ -> "live_radio_world" },
            ) { index, card ->
                WorldLiveRadioCard(
                    card = card,
                    colors = worldCardColors(index),
                    onPlay = { onPlayStation(card.stationId) },
                )
            }
        }
    }
}

private fun LazyListScope.loadingCards() {
    item(key = "loading_featured", contentType = "live_radio_loading") {
        DotMatrixSkeleton(
            modifier = Modifier.width(FeaturedCardWidth).height(RadioCardHeight),
            shape = FeaturedCardShape,
        )
    }
    items(
        count = LOADING_WORLD_CARDS,
        key = { index -> "loading_world_$index" },
        contentType = { "live_radio_loading" },
    ) { index ->
        DotMatrixSkeleton(
            modifier = Modifier.width(WorldCardWidth).height(RadioCardHeight),
            shape = WorldCardShape,
            staggerIndex = index + 1,
        )
    }
}

@Composable
private fun LiveRadioUnavailable(onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(RadioCardGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(I18nRes.string.home_live_radio_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        HomeUnderlinedAction(
            text = stringResource(I18nRes.string.common_action_retry),
            onClick = onRetry,
        )
    }
}

@Composable
private fun FeaturedLiveRadioCard(
    card: HomeRadioCardUi,
    isFromHomeCity: Boolean,
    onPlay: () -> Unit,
) {
    Surface(
        onClick = onPlay,
        shape = FeaturedCardShape,
        color = homeHeroDarkSurfaceColor(),
        contentColor = Color.White,
        modifier =
            Modifier.width(FeaturedCardWidth)
                .heightIn(min = RadioCardHeight)
                .playStationLabel(card.stationName),
    ) {
        Column(
            modifier = Modifier.heightIn(min = RadioCardHeight).padding(RadioCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HomeStationBadge(monogram = card.monogram)
                LiveRadioPillBadge()
            }
            FeaturedRadioCopy(card = card, isFromHomeCity = isFromHomeCity)
        }
    }
}

@Composable
private fun FeaturedRadioCopy(card: HomeRadioCardUi, isFromHomeCity: Boolean) {
    val eyebrow =
        if (isFromHomeCity) {
            I18nRes.string.home_live_radio_home_city
        } else {
            I18nRes.string.home_live_radio_for_you
        }

    Column(
        modifier = Modifier.padding(top = RadioCardGap),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RadioCardLine(
            text = stringResource(eyebrow, card.cityName.uppercase()),
            style = radioEyebrowStyle(),
            color = HomeDarkSubtleText,
        )
        RadioCardLine(
            text = card.stationName,
            style =
                MaterialTheme.typography.displaySmall.copy(fontSize = 22.sp, lineHeight = 24.sp),
            color = Color.White,
        )
        if (card.genre.isNotBlank()) {
            RadioCardLine(
                text = card.genre,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = HomeDarkSubtleText,
            )
        }
    }
}

@Composable
private fun LiveRadioPillBadge() {
    Surface(shape = CircleShape, color = timbreAccentFill(), contentColor = Color.White) {
        Row(
            modifier = Modifier.heightIn(min = LivePillHeight).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(LiveDotSize).clip(CircleShape).background(Color.White))
            Text(
                text = stringResource(I18nRes.string.home_live_radio_live_badge),
                style = radioEyebrowStyle().copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WorldLiveRadioCard(
    card: HomeRadioCardUi,
    colors: WorldCardColors,
    onPlay: () -> Unit,
) {
    Surface(
        onClick = onPlay,
        shape = WorldCardShape,
        color = colors.container,
        contentColor = colors.primaryText,
        modifier =
            Modifier.width(WorldCardWidth)
                .heightIn(min = RadioCardHeight)
                .playStationLabel(card.stationName),
    ) {
        Column(
            modifier = Modifier.heightIn(min = RadioCardHeight).padding(RadioCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            RadioCardLine(
                text =
                    if (card.localTimeLabel.isEmpty()) {
                        ""
                    } else {
                        stringResource(
                            I18nRes.string.home_live_radio_time_there,
                            card.localTimeLabel,
                        )
                    },
                style = radioEyebrowStyle(),
                color = colors.secondaryText,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = card.cityName.uppercase(),
                    style =
                        MaterialTheme.typography.displaySmall.copy(
                            fontSize = 18.sp,
                            lineHeight = 20.sp,
                        ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                RadioCardLine(
                    text = card.stationName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
        }
    }
}

private data class WorldCardColors(
    val container: Color,
    val primaryText: Color,
    val secondaryText: Color,
)

@Composable
private fun worldCardColors(index: Int): WorldCardColors {
    val colorScheme = MaterialTheme.colorScheme
    val containers =
        listOf(homeCardSurfaceColor(), colorScheme.surfaceContainerHighest, timbreAccentFill())
    val container = containers[index % containers.size]
    return if (container == containers.last()) {
        WorldCardColors(
            container = container,
            primaryText = Color.White,
            secondaryText = Color.White.copy(alpha = ON_ACCENT_SECONDARY_ALPHA),
        )
    } else {
        WorldCardColors(
            container = container,
            primaryText = colorScheme.onSurface,
            secondaryText = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RadioCardLine(text: String, style: TextStyle, color: Color) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
@ReadOnlyComposable
private fun radioEyebrowStyle(): TextStyle =
    MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.sp)

@Composable
private fun Modifier.playStationLabel(stationName: String): Modifier {
    val label = stringResource(I18nRes.string.home_live_radio_play_station, stationName)
    return semantics { onClick(label = label, action = null) }
}
