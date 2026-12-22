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

package dev.lscythe.app.timbre.feature.detail.artist.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveGlyphTileColors
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_action_play
import dev.lscythe.app.timbre.core.i18n.detail_artist_action_follow
import dev.lscythe.app.timbre.core.i18n.detail_artist_action_following
import dev.lscythe.app.timbre.core.i18n.detail_artist_eyebrow
import dev.lscythe.app.timbre.core.i18n.detail_cd_artist_options
import dev.lscythe.app.timbre.core.i18n.detail_cd_play_item
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedArtistArtwork
import dev.lscythe.app.timbre.core.resources.icons.MoreHorizontal
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.feature.detail.artist.ArtistDetailUiState
import dev.lscythe.app.timbre.feature.detail.common.DetailCollapsingToolbarState
import dev.lscythe.app.timbre.feature.detail.common.component.HeroBackButton
import dev.lscythe.app.timbre.feature.detail.common.rememberDetailCollapsingToolbarState
import org.jetbrains.compose.resources.stringResource

private const val HERO_AVATAR_DECODE_PX = 512
private const val COLLAPSED_AVATAR_DECODE_PX = 128
private const val EXPANDED_FADE_RATE = 1.9f
private const val COLLAPSED_FADE_START = 0.56f
private const val COLLAPSED_FADE_SPAN = 0.44f
private const val EXPANDED_MIN_SCALE = 0.90f
private const val VISIBILITY_EPSILON = 0.01f

private val ArtistHeroObsidianLight = Color(0xFF0A0A0C)
private val ArtistHeroObsidianDark = Color(0xFF141418)
private val ArtistHeroOverflowSurface = Color(0xFF1C1C1F)
private val ArtistHeroBorderColor = Color(0x3DFFFFFF)
private val ArtistHeroMutedText = Color(0x99FFFFFF)
private val ExpandedToolbarHeight = 428.dp
private val CollapsedToolbarHeight = 68.dp
private val ExpandedCornerRadius = 32.dp
private val CollapsedCornerRadius = 26.dp
private val HeroAvatarSize = 172.dp
private val CollapsedAvatarSize = 40.dp
private val ActionButtonHeight = 52.dp
private val ToolbarCircleButtonSize = 42.dp
private val PlayIconOpticalOffsetX = 1.5.dp

@Composable
internal fun rememberArtistCollapsingToolbarState(): DetailCollapsingToolbarState =
    rememberDetailCollapsingToolbarState(
        expandedHeight = ExpandedToolbarHeight,
        collapsedHeight = CollapsedToolbarHeight,
    )

@Composable
internal fun ArtistCollapsingToolbar(
    uiState: ArtistDetailUiState,
    toolbarState: DetailCollapsingToolbarState,
    sharedTransitionHost: SharedTransitionHost?,
    onNavigateBack: () -> Unit,
    onPlayAll: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = toolbarState.collapseFraction
    val isDark = LocalTimbreDarkTheme.current
    val heroBackground = if (isDark) ArtistHeroObsidianDark else ArtistHeroObsidianLight
    val cornerRadius = lerp(ExpandedCornerRadius, CollapsedCornerRadius, fraction)
    val contentHeight = lerp(ExpandedToolbarHeight, CollapsedToolbarHeight, fraction)
    val avatarShape =
        rememberExpressiveShape(seed = uiState.artistName, role = ExpressiveShapeRole.ARTIST)
    val tileColors =
        remember(uiState.artistName, isDark) {
            expressiveGlyphTileColorsFor(seed = uiState.artistName, isDarkTheme = isDark)
        }
    val expandedAlpha = (1f - fraction * EXPANDED_FADE_RATE).coerceIn(0f, 1f)
    val collapsedAlpha = ((fraction - COLLAPSED_FADE_START) / COLLAPSED_FADE_SPAN).coerceIn(0f, 1f)
    val isUsingCollapsedAvatarForShared = fraction >= COLLAPSED_FADE_START
    val expandedSharedHost = sharedTransitionHost.takeUnless { isUsingCollapsedAvatarForShared }
    val collapsedSharedHost = sharedTransitionHost.takeIf { isUsingCollapsedAvatarForShared }

    val dragState = rememberDraggableState { delta -> toolbarState.consumeVerticalDelta(delta) }

    Surface(
        shape = RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius),
        color = heroBackground,
        modifier =
            modifier
                .fillMaxWidth()
                .draggable(state = dragState, orientation = Orientation.Vertical),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth().statusBarsPadding().height(contentHeight).clipToBounds(),
        ) {
            if (expandedAlpha > VISIBILITY_EPSILON) {
                ArtistExpandedToolbarContent(
                    uiState = uiState,
                    avatarShape = avatarShape,
                    tileColors = tileColors,
                    fraction = fraction,
                    alpha = expandedAlpha,
                    sharedTransitionHost = expandedSharedHost,
                    onPlayAll = onPlayAll,
                    onToggleFollow = onToggleFollow,
                    onOpenOptions = onOpenOptions,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            if (collapsedAlpha > VISIBILITY_EPSILON) {
                ArtistCollapsedToolbarContent(
                    uiState = uiState,
                    avatarShape = avatarShape,
                    tileColors = tileColors,
                    alpha = collapsedAlpha,
                    sharedTransitionHost = collapsedSharedHost,
                    onPlayAll = onPlayAll,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }

            HeroBackButton(
                size = ToolbarCircleButtonSize,
                onClick = onNavigateBack,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 13.dp),
            )
        }
    }
}

@Composable
private fun ArtistExpandedToolbarContent(
    uiState: ArtistDetailUiState,
    avatarShape: Shape,
    tileColors: ExpressiveGlyphTileColors,
    fraction: Float,
    alpha: Float,
    sharedTransitionHost: SharedTransitionHost?,
    onPlayAll: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = 1f - (1f - EXPANDED_MIN_SCALE) * fraction
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .height(ExpandedToolbarHeight)
                .padding(horizontal = 20.dp)
                .padding(top = 42.dp, bottom = 24.dp)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        TimbreArtwork(
            artworkUri = uiState.artworkUri,
            contentDescription = uiState.artistName,
            decodeSizePx = HERO_AVATAR_DECODE_PX,
            glyphSeed = uiState.artistName,
            shapeOverride = avatarShape,
            containerColorOverride = tileColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(
                    dotColor = tileColors.dotColor,
                    accentColor = tileColors.accentColor,
                ),
            modifier =
                Modifier.size(HeroAvatarSize)
                    .sharedArtistArtwork(
                        artistId = uiState.artistId.value,
                        host = sharedTransitionHost,
                    ),
        )
        Spacer(modifier = Modifier.height(18.dp))
        ArtistHeroIdentity(
            artistName = uiState.artistName,
            metaLine = uiState.heroMetaLine.asString(),
        )
        Spacer(modifier = Modifier.height(20.dp))
        ArtistHeroActionRow(
            isFollowing = uiState.isFollowing,
            onPlayAll = onPlayAll,
            onToggleFollow = onToggleFollow,
            onOpenOptions = onOpenOptions,
        )
    }
}

@Composable
private fun ArtistHeroIdentity(
    artistName: String,
    metaLine: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = stringResource(I18nRes.string.detail_artist_eyebrow),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                color = ArtistHeroMutedText,
            )
        }
        Text(
            text = artistName.uppercase(),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (metaLine.isNotEmpty()) {
            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                color = ArtistHeroMutedText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtistCollapsedToolbarContent(
    uiState: ArtistDetailUiState,
    avatarShape: Shape,
    tileColors: ExpressiveGlyphTileColors,
    alpha: Float,
    sharedTransitionHost: SharedTransitionHost?,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(CollapsedToolbarHeight)
                .padding(start = 70.dp, end = 16.dp)
                .graphicsLayer { this.alpha = alpha },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TimbreArtwork(
            artworkUri = uiState.artworkUri,
            contentDescription = uiState.artistName,
            decodeSizePx = COLLAPSED_AVATAR_DECODE_PX,
            glyphSeed = uiState.artistName,
            shapeOverride = avatarShape,
            containerColorOverride = tileColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(
                    dotColor = tileColors.dotColor,
                    accentColor = tileColors.accentColor,
                ),
            modifier =
                Modifier.size(CollapsedAvatarSize)
                    .sharedArtistArtwork(
                        artistId = uiState.artistId.value,
                        host = sharedTransitionHost,
                    ),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = uiState.artistName.uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = uiState.collapsedSubtitle.asString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = ArtistHeroMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CollapsedHeroPlayButton(artistName = uiState.artistName, onClick = onPlayAll)
    }
}

@Composable
private fun ArtistHeroActionRow(
    isFollowing: Boolean,
    onPlayAll: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenOptions: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onPlayAll,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier.weight(1f).height(ActionButtonHeight),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(I18nRes.string.detail_action_play),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                )
            }
        }

        Surface(
            onClick = onToggleFollow,
            shape = CircleShape,
            color = if (isFollowing) Color.White else Color.Transparent,
            contentColor = if (isFollowing) Color.Black else Color.White,
            border = if (isFollowing) null else BorderStroke(1.dp, ArtistHeroBorderColor),
            modifier = Modifier.weight(1f).height(ActionButtonHeight),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text =
                        stringResource(
                            if (isFollowing) {
                                I18nRes.string.detail_artist_action_following
                            } else {
                                I18nRes.string.detail_artist_action_follow
                            },
                        ),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                )
            }
        }

        Surface(
            onClick = onOpenOptions,
            shape = CircleShape,
            color = ArtistHeroOverflowSurface,
            contentColor = Color.White,
            modifier = Modifier.size(ActionButtonHeight),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PixelIcon(
                    imageVector = TimbreIcons.MoreHorizontal,
                    contentDescription = stringResource(I18nRes.string.detail_cd_artist_options),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CollapsedHeroPlayButton(
    artistName: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = Color.White,
        modifier = Modifier.size(ToolbarCircleButtonSize),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = TimbreIcons.PlayFilled,
                contentDescription = stringResource(I18nRes.string.detail_cd_play_item, artistName),
                modifier = Modifier.size(20.dp).offset(x = PlayIconOpticalOffsetX),
            )
        }
    }
}
