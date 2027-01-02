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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_break
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_follow
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_seek_line
import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.model.LyricsSync
import dev.lscythe.app.timbre.core.resources.icons.Scan
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal const val LINE_FADE_MS = 450
private const val NANOS_PER_MILLI = 1_000_000L
private const val MILLIS_PER_SECOND = 1_000L
private const val ACTIVE_LINE_POSITION = 0.24f
private const val TAIL_POSITION = 0.66f
private const val SMALLER_TEXT = 0.76f
private const val LINE_HEIGHT = 1.2f
private const val PLAIN_LINE_HEIGHT = 1.45f
private const val LINE_PADDING = 0.25f
private const val FADE_FRACTION = 0.08f
private const val BREAK_DOTS = 5
private const val BREAK_DOT_SIZE = 0.3f
private val LineMinHeight = 48.dp
private val LineShape = RoundedCornerShape(16.dp)
private val LongestFade = 36.dp
private val ShortScreen = 260.dp
private val WideScreen = 600.dp
private val FollowButtonSize = 48.dp
private val FollowIconSize = 22.dp
private val FollowRing = 6.dp
private val FollowRingShape = RoundedCornerShape(22.dp)

@Composable
internal fun LyricsLines(
    content: LyricsContent.Found,
    offsetMs: Long,
    playback: () -> LyricsPlaybackUi,
    onSeekToLine: (LyricsLine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTimed = content.sync != LyricsSync.NONE
    val clock = rememberLyricsClock(playback, isTimed)
    val latestOffset by rememberUpdatedState(offsetMs)
    val time = remember(clock) { { lyricsTimeMs(clock.longValue, latestOffset) } }

    key(content.lines) {
        val lines = content.lines
        val follower = rememberLyricsFollower(lines, isTimed, time)
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val style = lyricsTextStyle(maxWidth, maxHeight, isTimed)
            LazyColumn(
                state = follower.listState,
                modifier = Modifier.fillMaxSize().fadingEdges(),
                contentPadding =
                    PaddingValues(
                        start = LyricsHorizontalPadding,
                        end = LyricsHorizontalPadding,
                        top = if (isTimed) maxHeight * ACTIVE_LINE_POSITION else LongestFade,
                        bottom = if (isTimed) maxHeight * TAIL_POSITION else LongestFade,
                    ),
            ) {
                itemsIndexed(
                    items = lines,
                    key = { index, _ -> index },
                    contentType = { _, _ -> "line" },
                ) { index, line ->
                    val seek = {
                        follower.isFollowing = true
                        onSeekToLine(line)
                    }
                    LyricsLineItem(
                        line = line,
                        index = index,
                        follower = follower,
                        time = time,
                        style = style,
                        onClick = seek.takeIf { isTimed && line.startMs != null },
                    )
                }
                item(key = "credit", contentType = "credit") {
                    LyricsCreditFooter(source = content.source, credit = content.credit)
                }
            }
            AnimatedVisibility(
                visible = isTimed && !follower.isFollowing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = TimbreSpacing.Medium),
            ) {
                FollowButton(onClick = { follower.isFollowing = true })
            }
        }
    }
}

@Composable
private fun FollowButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier =
            Modifier.background(MaterialTheme.colorScheme.background, FollowRingShape)
                .padding(FollowRing)
                .size(FollowButtonSize),
        shape = LineShape,
        color = lyricsInk().current,
        contentColor = MaterialTheme.colorScheme.background,
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = TimbreIcons.Scan,
                contentDescription = stringResource(I18nRes.string.lyrics_cd_follow),
                modifier = Modifier.size(FollowIconSize),
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun lyricsTextStyle(width: Dp, height: Dp, isTimed: Boolean): TextStyle {
    val timedSize =
        when {
            height < ShortScreen -> 20.sp
            width >= WideScreen -> 34.sp
            else -> 28.sp
        }
    val size = if (isTimed) timedSize else timedSize * SMALLER_TEXT
    return MaterialTheme.typography.headlineMedium.copy(
        fontSize = size,
        lineHeight = size * if (isTimed) LINE_HEIGHT else PLAIN_LINE_HEIGHT,
        fontWeight = if (isTimed) FontWeight.Bold else FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
        lineBreak = LineBreak.Heading,
        textDirection = TextDirection.Content,
    )
}

private fun Modifier.fadingEdges(): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        val fade = minOf(LongestFade.toPx() / size.height, FADE_FRACTION)
        drawRect(
            brush =
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    fade to Color.Black,
                    1f - fade to Color.Black,
                    1f to Color.Transparent,
                ),
            blendMode = BlendMode.DstIn,
        )
    }

@Composable
private fun rememberLyricsClock(
    playback: () -> LyricsPlaybackUi,
    isTimed: Boolean,
): LongState {
    val clock = remember { mutableLongStateOf(playback().positionMs) }
    val latestPlayback by rememberUpdatedState(playback)
    LaunchedEffect(isTimed) {
        snapshotFlow { latestPlayback() }
            .collectLatest { update ->
                clock.longValue = update.positionMs
                if (isTimed && update.isPlaying) {
                    val startNanos = withFrameNanos { it }
                    while (true) {
                        withFrameNanos { now ->
                            clock.longValue =
                                update.positionMs + (now - startNanos) / NANOS_PER_MILLI
                        }
                    }
                }
            }
    }
    return clock
}

@Composable
private fun LyricsLineItem(
    line: LyricsLine,
    index: Int,
    follower: LyricsFollower,
    time: () -> Long,
    style: TextStyle,
    onClick: (() -> Unit)?,
) {
    val ink = lyricsInk()
    val isLit by remember { derivedStateOf { onClick != null && follower.isLit(index, time) } }
    val color by
        animateColorAsState(
            targetValue =
                when {
                    onClick == null -> ink.plain
                    isLit -> line.litColor(ink)
                    else -> follower.unlitColor(index, ink)
                },
            animationSpec = tween(LINE_FADE_MS),
            label = "lyrics_line_color",
        )
    val linePadding =
        if (onClick == null) {
            0.dp
        } else {
            with(LocalDensity.current) { (style.fontSize * LINE_PADDING).toDp() }
        }
    val modifier =
        Modifier.fillMaxWidth()
            .clip(LineShape)
            .seekable(onClick)
            .padding(horizontal = TimbreSpacing.Compact, vertical = linePadding)
    val lineStyle = line.styleFrom(style)
    when {
        onClick != null && line.isBreak ->
            LyricsBreak(line, isLit, time, color, style.lineHeight, modifier)
        line.words.isEmpty() || onClick == null ->
            Text(
                text = line.displayText(),
                style = lineStyle,
                color = color,
                modifier = modifier,
            )
        else -> KaraokeText(line, isLit, time, color, ink, lineStyle, modifier)
    }
}

private fun LyricsLine.styleFrom(style: TextStyle): TextStyle {
    if (!isBackground) return style
    return style.copy(
        fontSize = style.fontSize * SMALLER_TEXT,
        lineHeight = style.lineHeight * SMALLER_TEXT,
    )
}

private fun LyricsLine.litColor(ink: LyricsInk): Color =
    when {
        isBreak -> ink.restDot
        words.isEmpty() -> ink.current
        else -> ink.next
    }

private fun LyricsFollower.unlitColor(index: Int, ink: LyricsInk): Color =
    when {
        !isFollowing -> ink.browsing
        index < activeIndex -> ink.past
        else -> ink.next
    }

@Composable
private fun Modifier.seekable(onClick: (() -> Unit)?): Modifier {
    if (onClick == null) return this
    return clickable(
            onClickLabel = stringResource(I18nRes.string.lyrics_cd_seek_line),
            role = Role.Button,
            onClick = onClick,
        )
        .heightIn(min = LineMinHeight)
}

@Composable
private fun LyricsBreak(
    line: LyricsLine,
    isLit: Boolean,
    time: () -> Long,
    color: Color,
    height: TextUnit,
    modifier: Modifier = Modifier,
) {
    val startMs = line.startMs ?: 0L
    val durationMs = ((line.endMs ?: startMs) - startMs).coerceAtLeast(1L)
    val seconds = (durationMs / MILLIS_PER_SECOND).toInt()
    val description = pluralStringResource(I18nRes.plurals.lyrics_cd_break, seconds, seconds)
    val headColor = MaterialTheme.colorScheme.primary
    val sungColor = lyricsInk().current
    Canvas(
        modifier =
            modifier.height(with(LocalDensity.current) { height.toDp() }).semantics {
                contentDescription = description
            },
    ) {
        val dot = size.height * BREAK_DOT_SIZE
        val head =
            if (isLit) {
                ((time() - startMs) * BREAK_DOTS / durationMs).toInt().coerceIn(0, BREAK_DOTS - 1)
            } else {
                -1
            }
        repeat(BREAK_DOTS) { index ->
            drawCircle(
                color =
                    when {
                        index == head -> headColor
                        index < head -> sungColor
                        else -> color
                    },
                radius = dot / 2,
                center = Offset(dot / 2 + index * dot * 2, size.height / 2),
            )
        }
    }
}
