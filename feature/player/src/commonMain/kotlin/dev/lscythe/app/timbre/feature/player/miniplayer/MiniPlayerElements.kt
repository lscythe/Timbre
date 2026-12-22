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

package dev.lscythe.app.timbre.feature.player.miniplayer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.motion.timbrePressScale
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_cd_buffering
import dev.lscythe.app.timbre.core.i18n.player_cd_pause
import dev.lscythe.app.timbre.core.i18n.player_cd_play
import dev.lscythe.app.timbre.core.i18n.player_mini_live
import dev.lscythe.app.timbre.core.resources.icons.Pause
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import org.jetbrains.compose.resources.stringResource

private const val MAX_STATION_INITIALS = 2
private const val SCALLOP_LOBES = 12
private const val SCALLOP_SAMPLES = 96
private const val SCALLOP_AMPLITUDE = 0.075f
private const val SCALLOP_BASE_RADIUS = 0.90f
private const val VINYL_CENTER_DOT_RATIO = 0.34f
private const val MIN_PROGRESS_DOTS = 2
private const val FULL_ROTATION_DEGREES = 360f
private const val DISC_ROTATION_DURATION_MS = 18_000
private const val MINI_ICON_ENTER_MS = 140
private const val MINI_ICON_EXIT_MS = 110
private const val MINI_ICON_SCALE = 0.8f
private const val BUFFERING_DOT_COUNT = 3
private const val BUFFERING_CYCLE_MS = 900
private const val BUFFERING_MIN_ALPHA = 0.45f
private const val BUFFERING_ALPHA_SPAN = 0.55f
private const val BUFFERING_MIN_SCALE = 0.85f
private const val BUFFERING_SCALE_SPAN = 0.2f
private const val SUBTITLE_FADE_MS = 180
private const val FULL_TURN_RADIANS = 2.0 * PI

private val LightCapsuleBg = Color(0xFF1C1B1F)
private val CapsuleSubtitleColor = Color(0xFFA3A3A3)
private val DarkUnplayedDotColor = Color(0xFF4F4F4F)
private val LiveBadgeInk = Color(0xFF1C1B1F)

private val MiniDiscSize = 48.dp
private val MiniPlayButtonSize = 48.dp
private val MiniPlayButtonCorner = 12.dp
private val MiniPlayButtonPausedCorner = 20.dp
private val MiniPlayIconSize = 20.dp
private val MiniTitleArtistSpacing = 10.dp
private val MiniDotSize = 4.dp
private val MiniDotGap = 4.dp
private val MiniDotBarHeight = 8.dp
private val MiniLivePillHorizontalPadding = 8.dp
private val MiniLivePillVerticalPadding = 2.dp
private val MiniLiveDotSize = 5.dp
private val BufferingDotsWidth = 24.dp
private val BufferingDotsHeight = 14.dp
private val BufferingDotRadius = 2.5.dp
private val BufferingDotSpacing = 7.dp
private val BufferingBounceAmplitude = 2.5.dp

private enum class MiniTransportIconState {
    PLAY,
    PAUSE,
    BUFFERING,
}

private val MiniLiveInnerSpacing = 5.dp
private val MiniLiveRowSpacing = 8.dp
private val MiniTitleLetterSpacing = 0.6.sp
private val MiniLiveLetterSpacing = 0.8.sp

@Immutable
internal data class MiniPlayerPalette(
    val container: Color,
    val border: Color?,
    val title: Color,
    val subtitle: Color,
    val playedDot: Color,
    val unplayedDot: Color,
    val accent: Color,
    val onAccent: Color,
)

@Composable
internal fun rememberMiniPlayerPalette(isDarkTheme: Boolean): MiniPlayerPalette {
    val scheme = MaterialTheme.colorScheme
    return if (isDarkTheme) {
        MiniPlayerPalette(
            container = scheme.surfaceContainerHigh,
            border = scheme.outlineVariant,
            title = scheme.onSurface,
            subtitle = scheme.onSurfaceVariant,
            playedDot = scheme.onSurface,
            unplayedDot = DarkUnplayedDotColor,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
        )
    } else {
        MiniPlayerPalette(
            container = LightCapsuleBg,
            border = null,
            title = Color.White,
            subtitle = CapsuleSubtitleColor,
            playedDot = Color.White,
            unplayedDot = DarkUnplayedDotColor,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
        )
    }
}

/**
 * Extracts up to 2 uppercase initials from a live radio station title (e.g., "Rádio Maré" -> "RM").
 */
internal fun extractStationInitials(title: String): String {
    val words =
        title
            .trim()
            .split(' ', '-', '/', '·')
            .asSequence()
            .map { word -> word.filter(Char::isLetterOrDigit) }
            .filter(String::isNotEmpty)
            .toList()
    return when {
        words.isEmpty() -> "FM"
        words.size == 1 -> words.first().take(MAX_STATION_INITIALS).uppercase()
        else ->
            buildString(MAX_STATION_INITIALS) {
                append(words[0].first().uppercaseChar())
                append(words[1].first().uppercaseChar())
            }
    }
}

/** Computes the active dot index (`0 until dotCount`) for a progress fraction (`0f..1f`). */
internal fun computeMiniProgressActiveIndex(progressFraction: Float, dotCount: Int): Int {
    if (dotCount <= 1) return 0
    return ((dotCount - 1) * progressFraction.coerceIn(0f, 1f))
        .roundToInt()
        .coerceIn(0, dotCount - 1)
}

@Composable
internal fun MiniPlayerLeadingBadge(
    isLiveStream: Boolean,
    title: String,
    artworkUri: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
) {
    if (isLiveStream) {
        LiveStationSeal(
            initials = extractStationInitials(title),
            modifier = modifier.size(MiniDiscSize),
        )
        return
    }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            val start = rotation.value % FULL_ROTATION_DEGREES
            rotation.snapTo(start)
            rotation.animateTo(
                targetValue = start + FULL_ROTATION_DEGREES,
                animationSpec =
                    infiniteRepeatable(
                        animation =
                            tween(
                                durationMillis = DISC_ROTATION_DURATION_MS,
                                easing = LinearEasing,
                            ),
                        repeatMode = RepeatMode.Restart,
                    ),
            )
        }
    }
    val rotatingModifier = modifier.size(MiniDiscSize).graphicsLayer { rotationZ = rotation.value }
    if (!artworkUri.isNullOrBlank()) {
        TimbreArtwork(
            artworkUri = artworkUri,
            contentDescription = title,
            glyphSeed = title,
            modifier = rotatingModifier.clip(CircleShape),
        )
    } else {
        VinylSpindleDisc(
            accentColor = accentColor,
            modifier = rotatingModifier,
        )
    }
}

@Composable
private fun VinylSpindleDisc(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val radius = minOf(size.width, size.height) / 2f
        drawCircle(color = Color.White, radius = radius, center = center)
        drawCircle(
            color = accentColor,
            radius = radius * VINYL_CENTER_DOT_RATIO,
            center = center,
        )
    }
}

@Composable
private fun LiveStationSeal(
    initials: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = minOf(size.width, size.height) / 2f
            val path = Path()
            for (step in 0..SCALLOP_SAMPLES) {
                val angle = 2.0 * PI * step / SCALLOP_SAMPLES
                val wave = cos(angle * SCALLOP_LOBES).toFloat()
                val r = maxRadius * (SCALLOP_BASE_RADIUS + SCALLOP_AMPLITUDE * wave)
                val x = center.x + r * cos(angle).toFloat()
                val y = center.y + r * sin(angle).toFloat()
                if (step == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }
            path.close()
            drawPath(path = path, color = Color.White)
        }
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = LiveBadgeInk,
            maxLines = 1,
        )
    }
}

@Composable
internal fun MiniPlayerHeaderLine(
    trackKey: String,
    title: String,
    subtitle: String,
    titleColor: Color,
    subtitleColor: Color,
    modifier: Modifier = Modifier,
) {
    key(trackKey) {
        Row(
            modifier = modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MiniTitleArtistSpacing),
        ) {
            Text(
                text = title.uppercase(),
                style =
                    MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = MiniTitleLetterSpacing,
                    ),
                color = titleColor,
                maxLines = 1,
            )
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = {
                    fadeIn(tween(SUBTITLE_FADE_MS)) togetherWith fadeOut(tween(SUBTITLE_FADE_MS))
                },
                label = "mini_header_subtitle",
            ) { displayedSubtitle ->
                if (displayedSubtitle.isNotBlank()) {
                    Text(
                        text = displayedSubtitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiniDotProgressBar(
    progressFraction: Float,
    palette: MiniPlayerPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxWidth().height(MiniDotBarHeight)) {
        val dotDiameter = MiniDotSize.toPx()
        val gap = MiniDotGap.toPx()
        val stride = dotDiameter + gap
        if (stride <= 0f || size.width < dotDiameter) return@Canvas
        val count =
            (floor((size.width - dotDiameter) / stride).toInt() + 1).coerceAtLeast(
                MIN_PROGRESS_DOTS,
            )
        val activeIndex = computeMiniProgressActiveIndex(progressFraction, count)
        val radius = dotDiameter / 2f
        val cy = size.height / 2f
        for (index in 0 until count) {
            val dotColor =
                when {
                    index < activeIndex -> palette.playedDot
                    index == activeIndex -> palette.accent
                    else -> palette.unplayedDot
                }
            drawCircle(
                color = dotColor,
                radius = radius,
                center = Offset(x = radius + index * stride, y = cy),
            )
        }
    }
}

@Composable
internal fun MiniLiveSignalRow(
    liveNowPlayingLabel: String?,
    palette: MiniPlayerPalette,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MiniLiveRowSpacing),
    ) {
        Surface(
            shape = CircleShape,
            color = palette.accent,
        ) {
            Row(
                modifier =
                    Modifier.padding(
                        horizontal = MiniLivePillHorizontalPadding,
                        vertical = MiniLivePillVerticalPadding,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MiniLiveInnerSpacing),
            ) {
                Canvas(modifier = Modifier.size(MiniLiveDotSize)) {
                    drawCircle(color = palette.onAccent)
                }
                Text(
                    text = stringResource(I18nRes.string.player_mini_live),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = MiniLiveLetterSpacing,
                        ),
                    color = palette.onAccent,
                    maxLines = 1,
                )
            }
        }
        if (!liveNowPlayingLabel.isNullOrBlank()) {
            Text(
                text = liveNowPlayingLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun MiniPlayPauseSquircle(
    isPlaying: Boolean,
    palette: MiniPlayerPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBuffering: Boolean = false,
) {
    val iconState =
        when {
            isBuffering -> MiniTransportIconState.BUFFERING
            isPlaying -> MiniTransportIconState.PAUSE
            else -> MiniTransportIconState.PLAY
        }
    val label =
        stringResource(
            when (iconState) {
                MiniTransportIconState.BUFFERING -> I18nRes.string.player_cd_buffering
                MiniTransportIconState.PAUSE -> I18nRes.string.player_cd_pause
                MiniTransportIconState.PLAY -> I18nRes.string.player_cd_play
            },
        )
    val cornerRadius by
        animateDpAsState(
            targetValue =
                if (isPlaying || isBuffering) MiniPlayButtonCorner else MiniPlayButtonPausedCorner,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            label = "mini_play_corner",
        )
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = palette.accent,
        contentColor = palette.onAccent,
        modifier =
            modifier.timbrePressScale(interactionSource).size(MiniPlayButtonSize).semantics {
                contentDescription = label
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = iconState,
                transitionSpec = {
                    val enter =
                        fadeIn(tween(MINI_ICON_ENTER_MS)) +
                            scaleIn(
                                initialScale = MINI_ICON_SCALE,
                                animationSpec = tween(MINI_ICON_ENTER_MS),
                            )
                    val exit =
                        fadeOut(tween(MINI_ICON_EXIT_MS)) +
                            scaleOut(
                                targetScale = MINI_ICON_SCALE,
                                animationSpec = tween(MINI_ICON_EXIT_MS),
                            )
                    enter togetherWith exit
                },
                label = "mini_play_icon",
            ) { state ->
                when (state) {
                    MiniTransportIconState.BUFFERING -> {
                        MiniBufferingDots(color = palette.onAccent)
                    }
                    MiniTransportIconState.PAUSE -> {
                        PixelIcon(
                            imageVector = TimbreIcons.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(MiniPlayIconSize),
                        )
                    }
                    MiniTransportIconState.PLAY -> {
                        PixelIcon(
                            imageVector = TimbreIcons.PlayFilled,
                            contentDescription = null,
                            modifier = Modifier.size(MiniPlayIconSize),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBufferingDots(color: Color, modifier: Modifier = Modifier) {
    val phase by
        rememberInfiniteTransition(label = "mini_buffering_dots")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(BUFFERING_CYCLE_MS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "mini_buffering_phase",
            )
    Canvas(modifier = modifier.size(width = BufferingDotsWidth, height = BufferingDotsHeight)) {
        val baseRadius = BufferingDotRadius.toPx()
        val spacing = BufferingDotSpacing.toPx()
        val amplitude = BufferingBounceAmplitude.toPx()
        val startX = (size.width - spacing * (BUFFERING_DOT_COUNT - 1)) / 2f
        val baseY = size.height / 2f
        for (index in 0 until BUFFERING_DOT_COUNT) {
            val offsetPhase = (phase - index.toFloat() / BUFFERING_DOT_COUNT) * FULL_TURN_RADIANS
            val wave = ((sin(offsetPhase) + 1.0) / 2.0).toFloat()
            val dotAlpha = BUFFERING_MIN_ALPHA + BUFFERING_ALPHA_SPAN * wave
            val dotRadius = baseRadius * (BUFFERING_MIN_SCALE + BUFFERING_SCALE_SPAN * wave)
            drawCircle(
                color = color.copy(alpha = dotAlpha),
                radius = dotRadius,
                center = Offset(x = startX + index * spacing, y = baseY - amplitude * wave),
            )
        }
    }
}
