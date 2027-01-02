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

package dev.lscythe.app.timbre.feature.player.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.motion.timbrePressScale
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_cd_disable_shuffle
import dev.lscythe.app.timbre.core.i18n.player_cd_enable_shuffle
import dev.lscythe.app.timbre.core.i18n.player_cd_next_track
import dev.lscythe.app.timbre.core.i18n.player_cd_pause
import dev.lscythe.app.timbre.core.i18n.player_cd_play
import dev.lscythe.app.timbre.core.i18n.player_cd_previous_track
import dev.lscythe.app.timbre.core.i18n.player_cd_repeat_disable
import dev.lscythe.app.timbre.core.i18n.player_cd_repeat_enable_all
import dev.lscythe.app.timbre.core.i18n.player_cd_repeat_enable_one
import dev.lscythe.app.timbre.core.i18n.player_dock_end_of_queue
import dev.lscythe.app.timbre.core.i18n.player_dock_lyrics
import dev.lscythe.app.timbre.core.i18n.player_dock_up_next
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.resources.icons.Next
import dev.lscythe.app.timbre.core.resources.icons.Pause
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.Previous
import dev.lscythe.app.timbre.core.resources.icons.Repeat
import dev.lscythe.app.timbre.core.resources.icons.RepeatOne
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.player.PlayerUiState
import dev.lscythe.app.timbre.feature.player.components.DotMatrixSeekBarSection
import dev.lscythe.app.timbre.feature.player.miniplayer.PlayerSheetMorphBridge
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val TRANSPORT_MODE_COLOR_MS = 180
private const val TRANSPORT_MODE_ICON_ENTER_MS = 140
private const val TRANSPORT_MODE_ICON_EXIT_MS = 110
private const val TRANSPORT_MODE_ICON_SCALE = 0.82f

private val TransportClusterSpacing = 8.dp
private val TransportSkipWidth = 64.dp
private val TransportButtonHeight = 66.dp
private val TransportPlayWidth = 96.dp
private val TransportSkipOuterRadius = 33.dp
private val TransportSkipInnerRadius = 16.dp
private val TransportPlayPlayingRadius = 20.dp
private val TransportPlayPausedRadius = 33.dp
private val TransportSkipIconSize = 22.dp
private val TransportPlayIconSize = 26.dp
private val TransportOuterActionSize = 44.dp
private val TransportOuterIconSize = 20.dp
private val TransportActiveDotSize = 4.dp
private val TransportActiveDotSpacing = 3.dp
private val BottomDockSpacing = 10.dp
private val BottomDockHeight = 52.dp
private val BottomDockLyricsHorizontalPadding = 20.dp
private val OpenLyricsPillShape = RoundedCornerShape(16.dp)
private val BottomDockUpNextStartPadding = 16.dp
private val BottomDockUpNextEndPadding = 10.dp
private val BottomDockUpNextSpacing = 10.dp
private val BottomDockCountBadgeSize = 32.dp

private val PrevButtonShape =
    RoundedCornerShape(
        topStart = TransportSkipOuterRadius,
        bottomStart = TransportSkipOuterRadius,
        topEnd = TransportSkipInnerRadius,
        bottomEnd = TransportSkipInnerRadius,
    )

private val NextButtonShape =
    RoundedCornerShape(
        topStart = TransportSkipInnerRadius,
        bottomStart = TransportSkipInnerRadius,
        topEnd = TransportSkipOuterRadius,
        bottomEnd = TransportSkipOuterRadius,
    )

@Composable
internal fun NowPlayingControls(
    uiState: PlayerUiState,
    sectionSpacing: Dp,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    isLyricsOpen: Boolean = false,
    morphBridge: PlayerSheetMorphBridge? = null,
    badge: @Composable () -> Unit,
) {
    val track = uiState.currentTrack ?: return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(sectionSpacing)) {
        DotMatrixSeekBarSection(
            trackId = track.id,
            positionMs = uiState.positionMs,
            durationMs = uiState.durationMs,
            onSeek = onSeek,
            modifier = Modifier.fillMaxWidth(),
            badge = badge,
        )

        NowPlayingTransportRow(
            isPlaying = uiState.isPlaybackActive,
            isShuffled = uiState.isShuffled,
            repeatMode = uiState.repeatMode,
            onToggleShuffle = onToggleShuffle,
            onSkipPrevious = onSkipPrevious,
            onTogglePlayPause = onTogglePlayPause,
            onSkipNext = onSkipNext,
            onCycleRepeatMode = onCycleRepeatMode,
            morphBridge = morphBridge,
            modifier = Modifier.fillMaxWidth(),
        )

        NowPlayingBottomDock(
            nextTrackTitle = uiState.nextUpTrack?.title,
            queueBadgeCount =
                if (uiState.repeatMode == RepeatMode.ALL) {
                    uiState.queueItems.size
                } else {
                    uiState.remainingQueueCount
                },
            isLyricsOpen = isLyricsOpen,
            onToggleLyrics = onToggleLyrics,
            onOpenQueue = onOpenQueue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NowPlayingTransportRow(
    isPlaying: Boolean,
    isShuffled: Boolean,
    repeatMode: RepeatMode,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    modifier: Modifier = Modifier,
    morphBridge: PlayerSheetMorphBridge? = null,
) {
    val repeatIcon = if (repeatMode == RepeatMode.ONE) TimbreIcons.RepeatOne else TimbreIcons.Repeat

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TransportModeIconButton(
            icon = TimbreIcons.Shuffle,
            contentDescription =
                stringResource(
                    if (isShuffled) {
                        I18nRes.string.player_cd_disable_shuffle
                    } else {
                        I18nRes.string.player_cd_enable_shuffle
                    },
                ),
            isActive = isShuffled,
            onClick = onToggleShuffle,
        )

        ExpressiveTransportCluster(
            isPlaying = isPlaying,
            onSkipPrevious = onSkipPrevious,
            onTogglePlayPause = onTogglePlayPause,
            onSkipNext = onSkipNext,
            morphBridge = morphBridge,
        )

        TransportModeIconButton(
            icon = repeatIcon,
            contentDescription = stringResource(repeatModeContentDescriptionRes(repeatMode)),
            isActive = repeatMode != RepeatMode.OFF,
            onClick = onCycleRepeatMode,
        )
    }
}

@Composable
private fun ExpressiveTransportCluster(
    isPlaying: Boolean,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(TransportClusterSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveSkipButton(
            icon = TimbreIcons.Previous,
            contentDescription = stringResource(I18nRes.string.player_cd_previous_track),
            shape = PrevButtonShape,
            onClick = onSkipPrevious,
        )

        ExpressivePlayPauseButton(
            isPlaying = isPlaying,
            onClick = onTogglePlayPause,
            morphBridge = morphBridge,
        )

        ExpressiveSkipButton(
            icon = TimbreIcons.Next,
            contentDescription = stringResource(I18nRes.string.player_cd_next_track),
            shape = NextButtonShape,
            onClick = onSkipNext,
        )
    }
}

@Composable
private fun ExpressivePlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
) {
    val playCornerRadius by
        animateDpAsState(
            targetValue = if (isPlaying) TransportPlayPlayingRadius else TransportPlayPausedRadius,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            label = "now_playing_play_radius",
        )

    val density = LocalDensity.current
    val isHidingSharedPlay = morphBridge?.isHidingSharedElements == true
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(playCornerRadius),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier =
            modifier
                .timbrePressScale(interactionSource)
                .size(width = TransportPlayWidth, height = TransportButtonHeight)
                .onGloballyPositioned { coords -> morphBridge?.updateExpandedPlay(coords, density) }
                .graphicsLayer { alpha = if (isHidingSharedPlay) 0f else 1f },
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = if (isPlaying) TimbreIcons.Pause else TimbreIcons.PlayFilled,
                contentDescription =
                    stringResource(
                        if (isPlaying) {
                            I18nRes.string.player_cd_pause
                        } else {
                            I18nRes.string.player_cd_play
                        },
                    ),
                modifier = Modifier.size(TransportPlayIconSize),
            )
        }
    }
}

@Composable
private fun NowPlayingBottomDock(
    nextTrackTitle: String?,
    queueBadgeCount: Int,
    isLyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(BottomDockSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LyricsDockPill(isOpen = isLyricsOpen, onToggle = onToggleLyrics)
        UpNextQueuePill(
            nextTrackTitle = nextTrackTitle,
            queueBadgeCount = queueBadgeCount,
            onClick = onOpenQueue,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LyricsDockPill(
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        checked = isOpen,
        onCheckedChange = { onToggle() },
        shape = if (isOpen) OpenLyricsPillShape else CircleShape,
        color = if (isOpen) colors.onSurface else colors.surfaceContainerHigh,
        contentColor = if (isOpen) colors.surface else colors.onSurface,
        modifier = modifier.height(BottomDockHeight),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = BottomDockLyricsHorizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(I18nRes.string.player_dock_lyrics),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UpNextQueuePill(
    nextTrackTitle: String?,
    queueBadgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.height(BottomDockHeight),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        start = BottomDockUpNextStartPadding,
                        end = BottomDockUpNextEndPadding,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BottomDockUpNextSpacing),
        ) {
            Text(
                text = stringResource(I18nRes.string.player_dock_up_next),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = nextTrackTitle ?: stringResource(I18nRes.string.player_dock_end_of_queue),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color =
                    if (nextTrackTitle != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 1,
                softWrap = false,
                modifier =
                    Modifier.weight(1f)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = MARQUEE_INITIAL_DELAY_MS,
                            repeatDelayMillis = MARQUEE_REPEAT_DELAY_MS,
                        ),
            )
            QueueCountBadge(count = queueBadgeCount)
        }
    }
}

@Composable
private fun QueueCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(BottomDockCountBadgeSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ExpressiveSkipButton(
    icon: ImageVector,
    contentDescription: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier =
            modifier
                .timbrePressScale(interactionSource)
                .size(width = TransportSkipWidth, height = TransportButtonHeight),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(TransportSkipIconSize),
            )
        }
    }
}

@Composable
private fun TransportModeIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tint by
        animateColorAsState(
            targetValue = if (isActive) activeColor else inactiveColor,
            animationSpec = tween(TRANSPORT_MODE_COLOR_MS),
            label = "transport_mode_tint",
        )
    val dotScale by
        animateFloatAsState(
            targetValue = if (isActive) 1f else 0f,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            label = "transport_mode_dot",
        )
    Box(
        modifier =
            modifier
                .size(TransportOuterActionSize)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TransportActiveDotSpacing),
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    val enter =
                        fadeIn(tween(TRANSPORT_MODE_ICON_ENTER_MS)) +
                            scaleIn(
                                initialScale = TRANSPORT_MODE_ICON_SCALE,
                                animationSpec = tween(TRANSPORT_MODE_ICON_ENTER_MS),
                            )
                    val exit =
                        fadeOut(tween(TRANSPORT_MODE_ICON_EXIT_MS)) +
                            scaleOut(
                                targetScale = TRANSPORT_MODE_ICON_SCALE,
                                animationSpec = tween(TRANSPORT_MODE_ICON_EXIT_MS),
                            )
                    enter togetherWith exit
                },
                label = "transport_mode_icon",
            ) { targetIcon ->
                PixelIcon(
                    imageVector = targetIcon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(TransportOuterIconSize),
                )
            }
            Canvas(
                modifier =
                    Modifier.size(TransportActiveDotSize).graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                        alpha = dotScale
                    },
            ) {
                drawCircle(color = activeColor)
            }
        }
    }
}

private fun repeatModeContentDescriptionRes(repeatMode: RepeatMode): StringResource =
    when (repeatMode) {
        RepeatMode.OFF -> I18nRes.string.player_cd_repeat_enable_all
        RepeatMode.ALL -> I18nRes.string.player_cd_repeat_enable_one
        RepeatMode.ONE -> I18nRes.string.player_cd_repeat_disable
    }
