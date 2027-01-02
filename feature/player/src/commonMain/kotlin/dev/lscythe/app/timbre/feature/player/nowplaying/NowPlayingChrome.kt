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
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_back
import dev.lscythe.app.timbre.core.i18n.player_cd_add_to_favorites
import dev.lscythe.app.timbre.core.i18n.player_cd_more_options
import dev.lscythe.app.timbre.core.i18n.player_cd_remove_from_favorites
import dev.lscythe.app.timbre.core.resources.icons.ChevronDown
import dev.lscythe.app.timbre.core.resources.icons.Heart
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.MoreHorizontal
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.player.NowPlayingArtworkMode
import dev.lscythe.app.timbre.feature.player.labelRes
import org.jetbrains.compose.resources.stringResource

private const val DISABLED_MODE_ALPHA = 0.42f
private const val FAVORITE_ACTIVE_CONTAINER_ALPHA = 0.14f
private const val FAVORITE_COLOR_MS = 180
private const val FAVORITE_ICON_ENTER_MS = 140
private const val FAVORITE_ICON_EXIT_MS = 110
private const val FAVORITE_ICON_INITIAL_SCALE = 0.8f
private const val FAVORITE_POP_SCALE = 1.22f
private const val FAVORITE_POP_UP_DAMPING = 0.55f
private const val FAVORITE_POP_UP_STIFFNESS = 800f
private const val FAVORITE_POP_DOWN_DAMPING = 0.5f
private const val FAVORITE_POP_DOWN_STIFFNESS = 450f
internal const val MARQUEE_INITIAL_DELAY_MS = 1_500
internal const val MARQUEE_REPEAT_DELAY_MS = 2_000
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
            contentDescription = stringResource(I18nRes.string.common_action_back),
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
            contentDescription = stringResource(I18nRes.string.player_cd_more_options),
            onClick = onOpenOptions,
        )
    }
}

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
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    val modeLabel = stringResource(mode.labelRes())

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
                    contentDescription = modeLabel
                }
                .clickable(
                    enabled = isEnabled,
                    role = Role.Tab,
                    onClick = onClick,
                ),
    ) {
        Text(
            text = modeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier =
                Modifier.padding(
                    horizontal = ModeSwitcherItemHorizontalPadding,
                    vertical = ModeSwitcherItemVerticalPadding,
                ),
        )
    }
}

@Composable
internal fun NowPlayingMetadataRow(
    title: String,
    artistDisplayName: String,
    albumTitle: String?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onArtistClick: (() -> Unit)? = null,
    onAlbumClick: (() -> Unit)? = null,
) {
    val cleanArtist = artistDisplayName.trim().uppercase()
    val cleanAlbum = albumTitle?.trim().orEmpty()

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
            if (cleanArtist.isNotEmpty() || cleanAlbum.isNotEmpty()) {
                MetadataSubtitleLine(
                    artist = cleanArtist,
                    album = cleanAlbum,
                    onArtistClick = onArtistClick,
                    onAlbumClick = onAlbumClick,
                )
            }
        }

        FavoriteCircleButton(isFavorite = isFavorite, onToggleFavorite = onToggleFavorite)
    }
}

@Composable
private fun MetadataSubtitleLine(
    artist: String,
    album: String,
    onArtistClick: (() -> Unit)?,
    onAlbumClick: (() -> Unit)?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (artist.isNotEmpty()) {
            MetadataSubtitleLink(label = artist, onClick = onArtistClick)
        }
        if (artist.isNotEmpty() && album.isNotEmpty()) {
            Text(
                text = " · ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (album.isNotEmpty()) {
            MetadataSubtitleLink(
                label = album,
                onClick = onAlbumClick,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun MetadataSubtitleLink(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val clickModifier =
        if (onClick != null) {
            modifier.clip(RoundedCornerShape(4.dp)).clickable(role = Role.Button, onClick = onClick)
        } else {
            modifier
        }
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = clickModifier,
    )
}

@Composable
private fun FavoriteCircleButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val iconTint by
        animateColorAsState(
            targetValue = if (isFavorite) colors.primary else colors.onSurface,
            animationSpec = tween(FAVORITE_COLOR_MS),
            label = "favorite_icon_tint",
        )
    val containerColor by
        animateColorAsState(
            targetValue =
                if (isFavorite) {
                    colors.primary.copy(alpha = FAVORITE_ACTIVE_CONTAINER_ALPHA)
                } else {
                    colors.surfaceContainerLow
                },
            animationSpec = tween(FAVORITE_COLOR_MS),
            label = "favorite_container_color",
        )
    val borderColor by
        animateColorAsState(
            targetValue = if (isFavorite) colors.primary else colors.outlineVariant,
            animationSpec = tween(FAVORITE_COLOR_MS),
            label = "favorite_border_color",
        )
    val popScale by rememberFavoritePopScale(isFavorite = isFavorite)
    val contentDescription =
        stringResource(
            if (isFavorite) {
                I18nRes.string.player_cd_remove_from_favorites
            } else {
                I18nRes.string.player_cd_add_to_favorites
            },
        )
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggleFavorite()
        },
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(CircleActionBorderWidth, borderColor),
        modifier = modifier.size(CircleActionButtonSize),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                },
        ) {
            AnimatedContent(
                targetState = isFavorite,
                transitionSpec = { favoriteIconTransitionSpec() },
                label = "favorite_icon",
            ) { filled ->
                PixelIcon(
                    imageVector = if (filled) TimbreIcons.HeartFilled else TimbreIcons.Heart,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(CircleActionIconSize),
                )
            }
        }
    }
}

@Composable
private fun rememberFavoritePopScale(isFavorite: Boolean): State<Float> {
    val scale = remember { Animatable(1f) }
    var isPreviouslyFavorite by remember { mutableStateOf(isFavorite) }
    LaunchedEffect(isFavorite) {
        if (isFavorite && !isPreviouslyFavorite) {
            scale.animateTo(
                targetValue = FAVORITE_POP_SCALE,
                animationSpec = spring(FAVORITE_POP_UP_DAMPING, FAVORITE_POP_UP_STIFFNESS),
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(FAVORITE_POP_DOWN_DAMPING, FAVORITE_POP_DOWN_STIFFNESS),
            )
        }
        isPreviouslyFavorite = isFavorite
    }
    return scale.asState()
}

private fun favoriteIconTransitionSpec(): ContentTransform {
    val enter =
        fadeIn(tween(FAVORITE_ICON_ENTER_MS)) +
            scaleIn(
                initialScale = FAVORITE_ICON_INITIAL_SCALE,
                animationSpec = tween(FAVORITE_ICON_ENTER_MS),
            )
    val exit =
        fadeOut(tween(FAVORITE_ICON_EXIT_MS)) +
            scaleOut(
                targetScale = FAVORITE_ICON_INITIAL_SCALE,
                animationSpec = tween(FAVORITE_ICON_EXIT_MS),
            )
    return enter togetherWith exit
}

@Composable
internal fun OutlinedCircleIconButton(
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
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(CircleActionIconSize),
            )
        }
    }
}
