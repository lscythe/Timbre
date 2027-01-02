/*
 * Copyright (C) 2027 Lscythe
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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_back
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_change_source
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_show_cover
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_source_status
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_failed
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_looking
import dev.lscythe.app.timbre.core.i18n.lyrics_instrumental_tag
import dev.lscythe.app.timbre.core.i18n.lyrics_lookup_off_tag
import dev.lscythe.app.timbre.core.i18n.lyrics_not_found_tag
import dev.lscythe.app.timbre.core.i18n.player_cd_more_options
import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.resources.icons.ChevronDown
import dev.lscythe.app.timbre.core.resources.icons.ChevronsUpDown
import dev.lscythe.app.timbre.core.resources.icons.MoreHorizontal
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.feature.player.nowplaying.ARTWORK_DECODE_SIZE_PX
import dev.lscythe.app.timbre.feature.player.nowplaying.OutlinedCircleIconButton
import dev.lscythe.app.timbre.feature.player.nowplaying.PlayerBottomPadding
import dev.lscythe.app.timbre.feature.player.nowplaying.PlayerHorizontalPadding
import dev.lscythe.app.timbre.feature.player.nowplaying.computeNowPlayingLayoutMetrics
import org.jetbrains.compose.resources.stringResource

internal val LyricsHorizontalPadding = PlayerHorizontalPadding
private val HeaderHeight = 60.dp
private val HeaderHorizontalPadding = 20.dp
private val HeaderTopPadding = 8.dp
private val HeaderSpacing = 10.dp
private val HeaderTitleSize = 20.sp
private val HeaderTitleLineHeight = 22.sp
private val ChipBorder = 1.dp
private val ChipVerticalPadding = 5.dp
private val ChipIconSize = 12.dp
private val CoverSize = 48.dp
private val CoverShape = RoundedCornerShape(14.dp)

@Immutable
internal data class LyricsActions(
    val onNavigateBack: () -> Unit,
    val onOpenOptions: () -> Unit,
    val onOpenSources: () -> Unit,
    val onRetry: () -> Unit,
    val onSetOnlineLookup: (Boolean) -> Unit,
    val onSeekToLine: (LyricsLine) -> Unit,
)

@Composable
internal fun LyricsScreen(
    uiState: LyricsUiState,
    playback: () -> LyricsPlaybackUi,
    actions: LyricsActions,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    controls: @Composable (sectionSpacing: Dp, badge: @Composable () -> Unit) -> Unit,
) {
    Surface(
        // Swallows vertical drags so they never collapse the player sheet underneath.
        modifier =
            modifier.fillMaxSize().draggable(rememberDraggableState {}, Orientation.Vertical),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            LyricsHeader(uiState = uiState, actions = actions, coverModifier = coverModifier)
            LyricsStage(
                uiState = uiState,
                playback = playback,
                actions = actions,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                controls = controls,
            )
        }
    }
}

@Composable
private fun LyricsStage(
    uiState: LyricsUiState,
    playback: () -> LyricsPlaybackUi,
    actions: LyricsActions,
    modifier: Modifier = Modifier,
    controls: @Composable (sectionSpacing: Dp, badge: @Composable () -> Unit) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val [_, sectionSpacing] =
            computeNowPlayingLayoutMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        Column(
            modifier = Modifier.fillMaxSize().padding(bottom = PlayerBottomPadding),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
        ) {
            LyricsBody(
                uiState = uiState,
                playback = playback,
                actions = actions,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Box(modifier = Modifier.padding(horizontal = PlayerHorizontalPadding)) {
                controls(sectionSpacing) {
                    LyricsSourceChip(content = uiState.content, onClick = actions.onOpenSources)
                }
            }
        }
    }
}

@Composable
private fun LyricsHeader(
    uiState: LyricsUiState,
    actions: LyricsActions,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
) {
    val coverDescription = stringResource(I18nRes.string.lyrics_cd_show_cover)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(HeaderHeight)
                .padding(horizontal = HeaderHorizontalPadding)
                .padding(top = HeaderTopPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        OutlinedCircleIconButton(
            icon = TimbreIcons.ChevronDown,
            contentDescription = stringResource(I18nRes.string.lyrics_cd_back),
            onClick = actions.onNavigateBack,
        )
        TimbreArtwork(
            artworkUri = uiState.artworkUri,
            contentDescription = null,
            modifier =
                coverModifier
                    .size(CoverSize)
                    .clip(CoverShape)
                    .clickable(role = Role.Button, onClick = actions.onNavigateBack)
                    .semantics { contentDescription = coverDescription },
            glyphSeed = uiState.title,
            shapeOverride = CoverShape,
            decodeSizePx = ARTWORK_DECODE_SIZE_PX,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = uiState.title.uppercase(),
                style =
                    MaterialTheme.typography.displaySmall.copy(
                        fontSize = HeaderTitleSize,
                        lineHeight = HeaderTitleLineHeight,
                        fontWeight = FontWeight.Black,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = uiState.artist.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedCircleIconButton(
            icon = TimbreIcons.MoreHorizontal,
            contentDescription = stringResource(I18nRes.string.player_cd_more_options),
            onClick = actions.onOpenOptions,
        )
    }
}

@Composable
private fun LyricsBody(
    uiState: LyricsUiState,
    playback: () -> LyricsPlaybackUi,
    actions: LyricsActions,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = uiState.content,
        modifier = modifier,
        transitionSpec = {
            fadeIn(tween(LINE_FADE_MS)) togetherWith fadeOut(tween(LINE_FADE_MS))
        },
        contentKey = { content -> (content as? LyricsContent.Found)?.lines ?: content },
        label = "lyrics_content",
    ) { content ->
        if (content is LyricsContent.Found) {
            LyricsLines(
                content = content,
                offsetMs = uiState.offsetMs,
                playback = playback,
                onSeekToLine = actions.onSeekToLine,
            )
        } else {
            LyricsMessage(content, actions)
        }
    }
}

@Composable
private fun LyricsMessage(content: LyricsContent, actions: LyricsActions) {
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = LyricsHorizontalPadding)) {
        when (content) {
            is LyricsContent.Found,
            LyricsContent.Loading -> LyricsLoading()
            LyricsContent.Instrumental -> LyricsInstrumental()
            is LyricsContent.NotFound -> LyricsNotFound(content.isLookupOffered, actions)
            LyricsContent.Failed -> LyricsFailed(actions.onRetry)
            is LyricsContent.Consent -> LyricsConsent(content.services, actions.onSetOnlineLookup)
        }
    }
}

@Composable
private fun LyricsSourceChip(content: LyricsContent, onClick: () -> Unit) {
    val label: String
    val description: String
    if (content is LyricsContent.Found) {
        val name = stringResource(content.source.titleRes)
        val kind = stringResource(content.sync.labelRes)
        label = "$name · $kind"
        description = stringResource(I18nRes.string.lyrics_cd_change_source, name, kind)
    } else {
        label = statusLabel(content)
        description = stringResource(I18nRes.string.lyrics_cd_source_status, label)
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(ChipBorder, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Row(
            modifier =
                Modifier.clearAndSetSemantics {}
                    .padding(horizontal = TimbreSpacing.Compact, vertical = ChipVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            PixelIcon(
                imageVector = TimbreIcons.ChevronsUpDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(ChipIconSize),
            )
        }
    }
}

@Composable
private fun statusLabel(content: LyricsContent): String =
    stringResource(
        when (content) {
            is LyricsContent.Found,
            LyricsContent.Loading -> I18nRes.string.lyrics_detail_looking
            LyricsContent.Instrumental -> I18nRes.string.lyrics_instrumental_tag
            LyricsContent.Failed -> I18nRes.string.lyrics_detail_failed
            is LyricsContent.Consent -> I18nRes.string.lyrics_lookup_off_tag
            is LyricsContent.NotFound ->
                if (content.isLookupOffered) {
                    I18nRes.string.lyrics_lookup_off_tag
                } else {
                    I18nRes.string.lyrics_not_found_tag
                }
        },
    )
