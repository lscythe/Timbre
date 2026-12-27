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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.common.localTimeLabel
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_back
import dev.lscythe.app.timbre.core.i18n.player_cd_add_to_favorites
import dev.lscythe.app.timbre.core.i18n.player_cd_more_options
import dev.lscythe.app.timbre.core.i18n.player_cd_pause
import dev.lscythe.app.timbre.core.i18n.player_cd_play
import dev.lscythe.app.timbre.core.i18n.player_cd_remove_from_favorites
import dev.lscythe.app.timbre.core.i18n.radio_player_cd_next_station
import dev.lscythe.app.timbre.core.i18n.radio_player_cd_share
import dev.lscythe.app.timbre.core.i18n.radio_player_cd_sleep_timer
import dev.lscythe.app.timbre.core.i18n.radio_player_listening
import dev.lscythe.app.timbre.core.i18n.radio_player_live_from
import dev.lscythe.app.timbre.core.i18n.radio_player_option_sleep_minutes
import dev.lscythe.app.timbre.core.i18n.radio_player_tab_station
import dev.lscythe.app.timbre.core.i18n.radio_player_tab_visualizer
import dev.lscythe.app.timbre.core.resources.icons.ChevronDown
import dev.lscythe.app.timbre.core.resources.icons.Heart
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.Moon
import dev.lscythe.app.timbre.core.resources.icons.MoonFilled
import dev.lscythe.app.timbre.core.resources.icons.MoreHorizontal
import dev.lscythe.app.timbre.core.resources.icons.Next
import dev.lscythe.app.timbre.core.resources.icons.Pause
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Upload
import dev.lscythe.app.timbre.feature.player.PlayerUiState
import dev.lscythe.app.timbre.feature.player.RadioPlayerUiState
import dev.lscythe.app.timbre.feature.player.miniplayer.PlayerSheetMorphBridge
import dev.lscythe.app.timbre.feature.player.miniplayer.RadioLiveAccentRed
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private val RadioBgBlack = Color(0xFF000000)
private val RadioSurfaceDark = Color(0xFF171717)
private val RadioBorderColor = Color(0xFF282828)
private val RadioSubtleText = Color(0xFFA0A0A0)
private val RadioDimDot = Color(0xFF3A3A3A)

private val RadioMaxWidth = 480.dp
private val RadioHorizontalPadding = 20.dp
private val RadioHeaderButtonSize = 48.dp
private val RadioTabHeight = 40.dp
private val RadioFavButtonSize = 52.dp
private val RadioFavActiveCorner = 16.dp
private val RadioSideButtonSize = 56.dp
private val RadioNextButtonSize = 84.dp
private val RadioPlayButtonWidth = 128.dp
private val RadioPlayButtonHeight = 76.dp
private val RadioPlayPlayingCorner = 22.dp
private val RadioPlayPausedCorner = 38.dp

private const val TICK_INTERVAL_MS = 1_000L
private const val SIGNAL_DOT_COUNT = 33
private const val PULSE_CYCLE_MS = 2_400
private const val CORNER_ANIM_MS = 220

internal enum class RadioStageTab {
    STATION,
    VISUALIZER,
}

@Immutable
internal data class RadioNowPlayingActions(
    val onNavigateBack: () -> Unit,
    val onOpenOptions: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onCycleSleepTimer: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNextStation: () -> Unit,
    val onShareStation: () -> Unit,
    val onOpenCityStations: () -> Unit,
)

@Composable
internal fun RadioNowPlayingScreen(
    uiState: PlayerUiState,
    radio: RadioPlayerUiState,
    actions: RadioNowPlayingActions,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var selectedTab by rememberSaveable { mutableStateOf(RadioStageTab.STATION) }
    var elapsedSeconds by remember(radio.stationId) { mutableLongStateOf(0L) }

    LaunchedEffect(radio.stationId, uiState.isPlaybackActive) {
        while (uiState.isPlaybackActive) {
            delay(TICK_INTERVAL_MS)
            elapsedSeconds += 1L
        }
    }

    Surface(
        color = RadioBgBlack,
        contentColor = Color.White,
        modifier =
            modifier.fillMaxSize().onGloballyPositioned { coords ->
                morphBridge?.updateExpandedRoot(coords, density)
            },
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier =
                    Modifier.fillMaxHeight()
                        .fillMaxWidth()
                        .widthIn(max = RadioMaxWidth)
                        .padding(horizontal = RadioHorizontalPadding, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioPlayerHeader(radio = radio, actions = actions)
                RadioStageTabSwitcher(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                )
                Spacer(modifier = Modifier.weight(0.5f).heightIn(min = 2.dp))
                RadioStageCard(
                    monogram = radio.monogram,
                    selectedTab = selectedTab,
                    isPlaying = uiState.isPlaybackActive,
                    morphBridge = morphBridge,
                    modifier =
                        Modifier.fillMaxWidth()
                            .weight(3.8f, fill = false)
                            .aspectRatio(1f, matchHeightConstraintsFirst = false),
                )
                Spacer(modifier = Modifier.weight(0.5f).heightIn(min = 2.dp))
                RadioMetadataRow(
                    radio = radio,
                    isFavorite = uiState.isCurrentTrackFavorite,
                    onToggleFavorite = actions.onToggleFavorite,
                )
                RadioSignalSection(
                    isPlaying = uiState.isPlaybackActive,
                    elapsedSeconds = elapsedSeconds,
                    cityName = radio.cityName,
                    timeZoneId = radio.cityTimeZoneId,
                )
                RadioTransportRow(
                    isPlaying = uiState.isPlaybackActive,
                    sleepTimerMinutes = uiState.sleepTimerMinutes,
                    nextFrequency = radio.nextStationFrequencyLabel,
                    actions = actions,
                    morphBridge = morphBridge,
                )
                RadioBottomDock(radio = radio, actions = actions)
            }
        }
    }
}

@Composable
private fun RadioPlayerHeader(
    radio: RadioPlayerUiState,
    actions: RadioNowPlayingActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioCircleIconButton(
            icon = TimbreIcons.ChevronDown,
            contentDescription = stringResource(I18nRes.string.common_action_back),
            size = RadioHeaderButtonSize,
            containerColor = Color.Transparent,
            border = BorderStroke(1.dp, RadioBorderColor),
            onClick = actions.onNavigateBack,
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text =
                    stringResource(
                        I18nRes.string.radio_player_live_from,
                        radio.cityName.uppercase(),
                    ),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp,
                    ),
                color = RadioSubtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    listOfNotNull(radio.stationName.uppercase(), radio.frequencyLabel)
                        .joinToString(" · "),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RadioCircleIconButton(
            icon = TimbreIcons.MoreHorizontal,
            contentDescription = stringResource(I18nRes.string.player_cd_more_options),
            size = RadioHeaderButtonSize,
            containerColor = Color.Transparent,
            border = BorderStroke(1.dp, RadioBorderColor),
            onClick = actions.onOpenOptions,
        )
    }
}

@Composable
private fun RadioStageTabSwitcher(
    selectedTab: RadioStageTab,
    onSelectTab: (RadioStageTab) -> Unit,
) {
    Row(
        modifier = Modifier.clip(CircleShape).background(RadioSurfaceDark).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RadioTabPill(
            label = stringResource(I18nRes.string.radio_player_tab_station),
            isSelected = selectedTab == RadioStageTab.STATION,
            onClick = { onSelectTab(RadioStageTab.STATION) },
        )
        RadioTabPill(
            label = stringResource(I18nRes.string.radio_player_tab_visualizer),
            isSelected = selectedTab == RadioStageTab.VISUALIZER,
            onClick = { onSelectTab(RadioStageTab.VISUALIZER) },
        )
    }
}

@Composable
private fun RadioTabPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) Color.White else Color.Transparent,
        contentColor = if (isSelected) RadioBgBlack else RadioSubtleText,
        modifier = Modifier.height(RadioTabHeight),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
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

@Composable
private fun RadioMetadataRow(
    radio: RadioPlayerUiState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = radio.showTitle.uppercase(),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = radio.showSubtitle.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                color = RadioSubtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RadioFavoriteButton(isFavorite = isFavorite, onClick = onToggleFavorite)
    }
}

@Composable
private fun RadioFavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    val favCorner by
        animateDpAsState(
            targetValue = if (isFavorite) RadioFavActiveCorner else RadioFavButtonSize / 2,
            animationSpec = tween(durationMillis = CORNER_ANIM_MS),
            label = "radio_fav_corner",
        )
    val favCd =
        stringResource(
            if (isFavorite) {
                I18nRes.string.player_cd_remove_from_favorites
            } else {
                I18nRes.string.player_cd_add_to_favorites
            },
        )
    val container = if (isFavorite) Color.White else Color.Transparent
    val tint = if (isFavorite) RadioLiveAccentRed else Color.White
    val border = if (isFavorite) null else BorderStroke(1.dp, RadioBorderColor)
    val icon = if (isFavorite) TimbreIcons.HeartFilled else TimbreIcons.Heart
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(favCorner),
        color = container,
        contentColor = tint,
        border = border,
        modifier = Modifier.size(RadioFavButtonSize).semantics { contentDescription = favCd },
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RadioSignalSection(
    isPlaying: Boolean,
    elapsedSeconds: Long,
    cityName: String,
    timeZoneId: String?,
) {
    val localTime by
        produceState<String?>(initialValue = null, timeZoneId) {
            while (true) {
                value = timeZoneId?.let { id ->
                    localTimeLabel(id, Clock.System.now().toEpochMilliseconds())
                }
                delay(TICK_INTERVAL_MS)
            }
        }
    val infiniteTransition = rememberInfiniteTransition(label = "radio_signal")
    val drift by
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = PULSE_CYCLE_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "radio_signal_drift",
        )
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val spacing = size.width / (SIGNAL_DOT_COUNT - 1)
            val centerIdx = SIGNAL_DOT_COUNT / 2
            val activePos = centerIdx + if (isPlaying) (drift - 0.5f) * 3f else 0f
            for (index in 0 until SIGNAL_DOT_COUNT) {
                val dist = abs(index - activePos)
                val (color, radius) =
                    when {
                        !isPlaying -> RadioDimDot to 2.5.dp.toPx()
                        dist < 0.6f -> RadioLiveAccentRed to 4.5.dp.toPx()
                        dist < 2.2f -> Color.White to 3.8.dp.toPx()
                        else -> RadioDimDot to 2.5.dp.toPx()
                    }
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(x = index * spacing, y = size.height / 2f),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text =
                    stringResource(
                        I18nRes.string.radio_player_listening,
                        formatElapsed(elapsedSeconds),
                    ),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = RadioSubtleText,
                maxLines = 1,
            )
            Text(
                text = listOfNotNull(cityName.uppercase(), localTime).joinToString(" "),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = RadioSubtleText,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RadioTransportRow(
    isPlaying: Boolean,
    sleepTimerMinutes: Int?,
    nextFrequency: String?,
    actions: RadioNowPlayingActions,
    morphBridge: PlayerSheetMorphBridge?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        RadioSleepTimerButton(
            minutes = sleepTimerMinutes,
            onClick = actions.onCycleSleepTimer,
        )
        RadioPlayPauseButton(
            isPlaying = isPlaying,
            morphBridge = morphBridge,
            onClick = actions.onTogglePlayPause,
        )
        RadioNextStationButton(
            nextFrequency = nextFrequency,
            onClick = actions.onNextStation,
        )
        RadioCircleIconButton(
            icon = TimbreIcons.Upload,
            contentDescription = stringResource(I18nRes.string.radio_player_cd_share),
            size = RadioSideButtonSize,
            containerColor = RadioSurfaceDark,
            border = null,
            onClick = actions.onShareStation,
        )
    }
}

@Composable
private fun RadioPlayPauseButton(
    isPlaying: Boolean,
    morphBridge: PlayerSheetMorphBridge?,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val isHidingShared = morphBridge?.isHidingSharedElements == true
    val playCorner by
        animateDpAsState(
            targetValue = if (isPlaying) RadioPlayPlayingCorner else RadioPlayPausedCorner,
            animationSpec = tween(durationMillis = CORNER_ANIM_MS),
            label = "radio_play_corner",
        )
    val label =
        stringResource(
            if (isPlaying) I18nRes.string.player_cd_pause else I18nRes.string.player_cd_play,
        )
    val icon = if (isPlaying) TimbreIcons.Pause else TimbreIcons.PlayFilled
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(playCorner),
        color = RadioLiveAccentRed,
        contentColor = Color.White,
        modifier =
            Modifier.size(width = RadioPlayButtonWidth, height = RadioPlayButtonHeight)
                .onGloballyPositioned { coords -> morphBridge?.updateExpandedPlay(coords, density) }
                .alpha(if (isHidingShared) 0f else 1f)
                .semantics { contentDescription = label },
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun RadioSleepTimerButton(minutes: Int?, onClick: () -> Unit) {
    val isActive = minutes != null
    val corner by
        animateDpAsState(
            targetValue = if (isActive) RadioFavActiveCorner else RadioSideButtonSize / 2,
            animationSpec = tween(durationMillis = CORNER_ANIM_MS),
            label = "radio_sleep_corner",
        )
    val cd = stringResource(I18nRes.string.radio_player_cd_sleep_timer)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = if (isActive) Color.White else RadioSurfaceDark,
        contentColor = if (isActive) RadioBgBlack else Color.White,
        modifier = Modifier.size(RadioSideButtonSize).semantics { contentDescription = cd },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PixelIcon(
                imageVector = if (isActive) TimbreIcons.MoonFilled else TimbreIcons.Moon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            if (minutes != null) {
                Text(
                    text =
                        stringResource(I18nRes.string.radio_player_option_sleep_minutes, minutes),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RadioNextStationButton(nextFrequency: String?, onClick: () -> Unit) {
    val cd = stringResource(I18nRes.string.radio_player_cd_next_station)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = RadioSurfaceDark,
        contentColor = Color.White,
        modifier = Modifier.size(RadioNextButtonSize).semantics { contentDescription = cd },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Next,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            if (!nextFrequency.isNullOrBlank()) {
                Text(
                    text = nextFrequency,
                    style = MaterialTheme.typography.labelSmall,
                    color = RadioSubtleText,
                    maxLines = 1,
                )
            }
        }
    }
}
