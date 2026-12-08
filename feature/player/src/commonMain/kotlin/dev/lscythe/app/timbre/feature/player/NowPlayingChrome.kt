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

package dev.lscythe.app.timbre.feature.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.resources.icons.ChevronDown
import dev.lscythe.app.timbre.core.resources.icons.Heart
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.MoreHorizontal
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons

private const val DISABLED_MODE_ALPHA = 0.42f
private const val FAVORITE_ACTIVE_CONTAINER_ALPHA = 0.14f
private const val MARQUEE_INITIAL_DELAY_MS = 1_500
private const val MARQUEE_REPEAT_DELAY_MS = 2_000
private val MarqueeVelocity = 36.dp
private val HeaderHorizontalPadding = 20.dp
private val HeaderTopPadding = 12.dp
private val HeaderBottomPadding = 4.dp
private val HeaderCenterHorizontalPadding = 12.dp
private val HeaderOriginMinHeight = 40.dp
private val HeaderOriginInnerPadding = 10.dp
private val CircleActionButtonSize = 44.dp
private val CircleActionBorderWidth = 1.dp
private val CircleActionIconSize = 20.dp
private val ModeSwitcherPadding = 4.dp
private val ModeSwitcherItemHorizontalPadding = 16.dp
private val ModeSwitcherItemVerticalPadding = 8.dp
private val ModeSwitcherItemSpacing = 2.dp
private val MetadataRowSpacing = 12.dp
private val MetadataSubtitleSpacing = 4.dp
private val TrackTitleSize = 26.sp
private val TrackTitleLineHeight = 32.sp

/** Top header bar with dismiss button, clickable playback-origin line, and options button. */
@Composable
internal fun NowPlayingHeaderBar(
    originLabel: String,
    originContentDescription: String,
    onOpenOrigin: () -> Unit,
    onNavigateBack: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier.padding(
                start = HeaderHorizontalPadding,
                end = HeaderHorizontalPadding,
                top = HeaderTopPadding,
                bottom = HeaderBottomPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedCircleIconButton(
            icon = TimbreIcons.ChevronDown,
            contentDescription = "Back",
            onClick = onNavigateBack,
        )

        Box(
            modifier =
                Modifier.weight(1f)
                    .padding(horizontal = HeaderCenterHorizontalPadding)
                    .heightIn(min = HeaderOriginMinHeight)
                    .clip(CircleShape)
                    .semantics { contentDescription = originContentDescription }
                    .clickable(role = Role.Button, onClick = onOpenOrigin)
                    .padding(horizontal = HeaderOriginInnerPadding),
            contentAlignment = Alignment.Center,
        ) {
            key(originLabel) {
                Text(
                    text = originLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = MARQUEE_INITIAL_DELAY_MS,
                            repeatDelayMillis = MARQUEE_REPEAT_DELAY_MS,
                            velocity = MarqueeVelocity,
                        ),
                )
            }
        }

        OutlinedCircleIconButton(
            icon = TimbreIcons.MoreHorizontal,
            contentDescription = "More options",
            onClick = onOpenOptions,
        )
    }
}

/** Segmented `DOTS | COVER | VISUAL` pill switcher matching Timbre's hardware aesthetic. */
@Composable
internal fun NowPlayingArtworkModeSwitcher(
    selectedMode: NowPlayingArtworkMode,
    onSelectMode: (NowPlayingArtworkMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(ModeSwitcherPadding),
            horizontalArrangement = Arrangement.spacedBy(ModeSwitcherItemSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NowPlayingArtworkMode.entries.forEach { mode ->
                val isEnabled = mode != NowPlayingArtworkMode.VISUAL
                ArtworkModePill(
                    mode = mode,
                    isEnabled = isEnabled,
                    isSelected = selectedMode == mode && isEnabled,
                    onClick = { onSelectMode(mode) },
                )
            }
        }
    }
}

@Composable
private fun ArtworkModePill(
    mode: NowPlayingArtworkMode,
    isEnabled: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(
        shape = CircleShape,
        color = backgroundColor,
        contentColor = contentColor,
        modifier =
            modifier
                .clip(CircleShape)
                .alpha(if (isEnabled) 1f else DISABLED_MODE_ALPHA)
                .semantics {
                    selected = isSelected
                    contentDescription = mode.label
                }
                .clickable(
                    enabled = isEnabled,
                    role = Role.Tab,
                    onClick = onClick,
                ),
    ) {
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier =
                Modifier.padding(
                    horizontal = ModeSwitcherItemHorizontalPadding,
                    vertical = ModeSwitcherItemVerticalPadding,
                ),
        )
    }
}

/**
 * Left-aligned Doto track title and Space Mono artist/album subtitle paired with favorite toggle.
 */
@Composable
internal fun NowPlayingMetadataRow(
    title: String,
    artistDisplayName: String,
    albumTitle: String?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle =
        remember(artistDisplayName, albumTitle) {
            formatMetadataSubtitle(artistDisplayName = artistDisplayName, albumTitle = albumTitle)
        }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MetadataRowSpacing),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MetadataSubtitleSpacing),
        ) {
            key(title) {
                Text(
                    text = title.uppercase(),
                    style =
                        MaterialTheme.typography.displaySmall.copy(
                            fontSize = TrackTitleSize,
                            lineHeight = TrackTitleLineHeight,
                            fontWeight = FontWeight.Bold,
                        ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = MARQUEE_INITIAL_DELAY_MS,
                            repeatDelayMillis = MARQUEE_REPEAT_DELAY_MS,
                            velocity = MarqueeVelocity,
                        ),
                )
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        FavoriteCircleButton(isFavorite = isFavorite, onToggleFavorite = onToggleFavorite)
    }
}

@Composable
private fun FavoriteCircleButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedCircleIconButton(
        icon = if (isFavorite) TimbreIcons.HeartFilled else TimbreIcons.Heart,
        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
        iconTint = if (isFavorite) colors.primary else colors.onSurface,
        containerColor =
            if (isFavorite) {
                colors.primary.copy(alpha = FAVORITE_ACTIVE_CONTAINER_ALPHA)
            } else {
                colors.surfaceContainerLow
            },
        borderColor = if (isFavorite) colors.primary else colors.outlineVariant,
        onClick = onToggleFavorite,
        modifier = modifier,
    )
}

@Composable
private fun OutlinedCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(CircleActionBorderWidth, borderColor),
        modifier = modifier.size(CircleActionButtonSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(CircleActionIconSize),
            )
        }
    }
}

private fun formatMetadataSubtitle(
    artistDisplayName: String,
    albumTitle: String?,
): String {
    val artist = artistDisplayName.trim().uppercase()
    val album = albumTitle?.trim().orEmpty()
    return when {
        artist.isNotEmpty() && album.isNotEmpty() -> "$artist · $album"
        artist.isNotEmpty() -> artist
        else -> album
    }
}
