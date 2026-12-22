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

package dev.lscythe.app.timbre.feature.detail.album.component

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
import androidx.compose.ui.graphics.vector.ImageVector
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
import dev.lscythe.app.timbre.core.i18n.detail_cd_album_options
import dev.lscythe.app.timbre.core.i18n.detail_cd_download_album
import dev.lscythe.app.timbre.core.i18n.detail_cd_play_item
import dev.lscythe.app.timbre.core.i18n.detail_cd_remove_saved_album
import dev.lscythe.app.timbre.core.i18n.detail_cd_save_album
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.navigation.sharedArtistArtwork
import dev.lscythe.app.timbre.core.resources.icons.Bookmark
import dev.lscythe.app.timbre.core.resources.icons.BookmarkFilled
import dev.lscythe.app.timbre.core.resources.icons.Download
import dev.lscythe.app.timbre.core.resources.icons.MoreHorizontal
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailAction
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailScreenActions
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailUiState
import dev.lscythe.app.timbre.feature.detail.common.DetailCollapsingToolbarState
import dev.lscythe.app.timbre.feature.detail.common.component.HeroBackButton
import dev.lscythe.app.timbre.feature.detail.common.rememberDetailCollapsingToolbarState
import org.jetbrains.compose.resources.stringResource

private const val ALBUM_HERO_DECODE_PX = 512
private const val ALBUM_COLLAPSED_DECODE_PX = 128
private const val ALBUM_ARTIST_CHIP_DECODE_PX = 96
private const val ALBUM_EXPANDED_FADE_RATE = 1.9f
private const val ALBUM_COLLAPSED_FADE_START = 0.56f
private const val ALBUM_COLLAPSED_FADE_SPAN = 0.44f
private const val ALBUM_EXPANDED_MIN_SCALE = 0.90f
private const val ALBUM_VISIBILITY_EPSILON = 0.01f

private val AlbumHeroObsidianLight = Color(0xFF0A0A0C)
private val AlbumHeroObsidianDark = Color(0xFF141418)
private val AlbumHeroPillSurface = Color(0xFF1C1C1F)
private val AlbumHeroMutedText = Color(0x99FFFFFF)
private val AlbumExpandedHeight = 468.dp
private val AlbumCollapsedHeight = 68.dp
private val AlbumExpandedCorner = 32.dp
private val AlbumCollapsedCorner = 26.dp
private val AlbumHeroCoverSize = 172.dp
private val AlbumCollapsedCoverSize = 40.dp
private val AlbumArtistPillAvatarSize = 24.dp
private val AlbumActionHeight = 52.dp
private val AlbumToolbarCircleSize = 42.dp
private val AlbumPlayOpticalOffsetX = 1.5.dp

@Composable
internal fun rememberAlbumCollapsingToolbarState(): DetailCollapsingToolbarState =
    rememberDetailCollapsingToolbarState(
        expandedHeight = AlbumExpandedHeight,
        collapsedHeight = AlbumCollapsedHeight,
    )

@Composable
internal fun AlbumCollapsingToolbar(
    uiState: AlbumDetailUiState,
    toolbarState: DetailCollapsingToolbarState,
    sharedTransitionHost: SharedTransitionHost?,
    actions: AlbumDetailScreenActions,
    modifier: Modifier = Modifier,
) {
    val fraction = toolbarState.collapseFraction
    val isDark = LocalTimbreDarkTheme.current
    val heroBackground = if (isDark) AlbumHeroObsidianDark else AlbumHeroObsidianLight
    val cornerRadius = lerp(AlbumExpandedCorner, AlbumCollapsedCorner, fraction)
    val contentHeight = lerp(AlbumExpandedHeight, AlbumCollapsedHeight, fraction)
    val coverShape = rememberExpressiveShape(seed = uiState.title, role = ExpressiveShapeRole.ALBUM)
    val coverColors =
        remember(uiState.title, isDark) {
            expressiveGlyphTileColorsFor(seed = uiState.title, isDarkTheme = isDark)
        }
    val expandedAlpha = (1f - fraction * ALBUM_EXPANDED_FADE_RATE).coerceIn(0f, 1f)
    val collapsedAlpha =
        ((fraction - ALBUM_COLLAPSED_FADE_START) / ALBUM_COLLAPSED_FADE_SPAN).coerceIn(0f, 1f)
    val isUsingCollapsedCover = fraction >= ALBUM_COLLAPSED_FADE_START
    val expandedSharedHost = sharedTransitionHost.takeUnless { isUsingCollapsedCover }
    val collapsedSharedHost = sharedTransitionHost.takeIf { isUsingCollapsedCover }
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
            if (expandedAlpha > ALBUM_VISIBILITY_EPSILON) {
                AlbumExpandedToolbarContent(
                    uiState = uiState,
                    coverShape = coverShape,
                    coverColors = coverColors,
                    fraction = fraction,
                    alpha = expandedAlpha,
                    sharedTransitionHost = expandedSharedHost,
                    actions = actions,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            if (collapsedAlpha > ALBUM_VISIBILITY_EPSILON) {
                AlbumCollapsedToolbarContent(
                    uiState = uiState,
                    coverShape = coverShape,
                    coverColors = coverColors,
                    alpha = collapsedAlpha,
                    sharedTransitionHost = collapsedSharedHost,
                    onPlayAll = { actions.onAction(AlbumDetailAction.PlayAll) },
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }

            HeroBackButton(
                size = AlbumToolbarCircleSize,
                onClick = actions.onNavigateBack,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 13.dp),
            )
        }
    }
}

@Composable
private fun AlbumExpandedToolbarContent(
    uiState: AlbumDetailUiState,
    coverShape: Shape,
    coverColors: ExpressiveGlyphTileColors,
    fraction: Float,
    alpha: Float,
    sharedTransitionHost: SharedTransitionHost?,
    actions: AlbumDetailScreenActions,
    modifier: Modifier = Modifier,
) {
    val scale = 1f - (1f - ALBUM_EXPANDED_MIN_SCALE) * fraction
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .height(AlbumExpandedHeight)
                .padding(horizontal = 20.dp)
                .padding(top = 42.dp, bottom = 22.dp)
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
            contentDescription = uiState.title,
            decodeSizePx = ALBUM_HERO_DECODE_PX,
            glyphSeed = uiState.title,
            shapeOverride = coverShape,
            containerColorOverride = coverColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(
                    dotColor = coverColors.dotColor,
                    accentColor = coverColors.accentColor,
                ),
            modifier =
                Modifier.size(AlbumHeroCoverSize)
                    .sharedAlbumArtwork(
                        albumId = uiState.albumId.value,
                        host = sharedTransitionHost,
                    ),
        )
        Spacer(modifier = Modifier.height(16.dp))
        AlbumHeroIdentity(
            uiState = uiState,
            sharedTransitionHost = sharedTransitionHost,
            onOpenArtist = actions.onOpenArtist,
        )
        Spacer(modifier = Modifier.height(18.dp))
        AlbumHeroActionRow(
            isBookmarked = uiState.isBookmarked,
            isDownloadVisible = !uiState.isLocalAlbum,
            onPlayAll = { actions.onAction(AlbumDetailAction.PlayAll) },
            onToggleBookmark = { actions.onAction(AlbumDetailAction.ToggleBookmark) },
            onDownload = { actions.onAction(AlbumDetailAction.DownloadAlbum) },
            onOpenOptions = actions.onOpenOptions,
        )
    }
}

@Composable
private fun AlbumHeroIdentity(
    uiState: AlbumDetailUiState,
    sharedTransitionHost: SharedTransitionHost?,
    onOpenArtist: (() -> Unit)?,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                text = uiState.releaseEyebrow.asString(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = AlbumHeroMutedText,
            )
        }
        Text(
            text = uiState.title.uppercase(),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (uiState.artistName.isNotBlank()) {
            AlbumArtistChip(
                artistId = uiState.artistId?.value,
                artistName = uiState.artistName,
                artistArtworkUri = uiState.artistArtworkUri,
                sharedTransitionHost = sharedTransitionHost,
                onClick = onOpenArtist,
            )
        }
        val heroMetaLine = uiState.heroMetaLine.asString()
        if (heroMetaLine.isNotEmpty()) {
            Text(
                text = heroMetaLine,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                color = AlbumHeroMutedText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AlbumArtistChip(
    artistId: String?,
    artistName: String,
    artistArtworkUri: String?,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: (() -> Unit)?,
) {
    val isDark = LocalTimbreDarkTheme.current
    val shape = rememberExpressiveShape(seed = artistName, role = ExpressiveShapeRole.ARTIST)
    val colors =
        remember(artistName, isDark) {
            expressiveGlyphTileColorsFor(seed = artistName, isDarkTheme = isDark)
        }

    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = CircleShape,
        color = AlbumHeroPillSurface,
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val avatarModifier =
                if (artistId != null) {
                    Modifier.size(AlbumArtistPillAvatarSize)
                        .sharedArtistArtwork(artistId = artistId, host = sharedTransitionHost)
                } else {
                    Modifier.size(AlbumArtistPillAvatarSize)
                }
            TimbreArtwork(
                artworkUri = artistArtworkUri,
                contentDescription = artistName,
                decodeSizePx = ALBUM_ARTIST_CHIP_DECODE_PX,
                glyphSeed = artistName,
                shapeOverride = shape,
                containerColorOverride = colors.containerColor,
                glyphPaletteOverride =
                    GlyphPalette(dotColor = colors.dotColor, accentColor = colors.accentColor),
                modifier = avatarModifier,
            )
            Text(
                text = artistName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AlbumHeroActionRow(
    isBookmarked: Boolean,
    isDownloadVisible: Boolean,
    onPlayAll: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDownload: () -> Unit,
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
            modifier = Modifier.weight(1f).height(AlbumActionHeight),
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

        AlbumHeroCircleButton(
            icon = if (isBookmarked) TimbreIcons.BookmarkFilled else TimbreIcons.Bookmark,
            contentDescription =
                stringResource(
                    if (isBookmarked) {
                        I18nRes.string.detail_cd_remove_saved_album
                    } else {
                        I18nRes.string.detail_cd_save_album
                    },
                ),
            iconTint = if (isBookmarked) MaterialTheme.colorScheme.primary else Color.White,
            onClick = onToggleBookmark,
        )

        if (isDownloadVisible) {
            AlbumHeroCircleButton(
                icon = TimbreIcons.Download,
                contentDescription = stringResource(I18nRes.string.detail_cd_download_album),
                iconTint = Color.White,
                onClick = onDownload,
            )
        }

        AlbumHeroCircleButton(
            icon = TimbreIcons.MoreHorizontal,
            contentDescription = stringResource(I18nRes.string.detail_cd_album_options),
            iconTint = Color.White,
            onClick = onOpenOptions,
        )
    }
}

@Composable
private fun AlbumHeroCircleButton(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = AlbumHeroPillSurface,
        contentColor = iconTint,
        modifier = Modifier.size(AlbumActionHeight),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AlbumCollapsedToolbarContent(
    uiState: AlbumDetailUiState,
    coverShape: Shape,
    coverColors: ExpressiveGlyphTileColors,
    alpha: Float,
    sharedTransitionHost: SharedTransitionHost?,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(AlbumCollapsedHeight)
                .padding(start = 70.dp, end = 16.dp)
                .graphicsLayer { this.alpha = alpha },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TimbreArtwork(
            artworkUri = uiState.artworkUri,
            contentDescription = uiState.title,
            decodeSizePx = ALBUM_COLLAPSED_DECODE_PX,
            glyphSeed = uiState.title,
            shapeOverride = coverShape,
            containerColorOverride = coverColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(
                    dotColor = coverColors.dotColor,
                    accentColor = coverColors.accentColor,
                ),
            modifier =
                Modifier.size(AlbumCollapsedCoverSize)
                    .sharedAlbumArtwork(
                        albumId = uiState.albumId.value,
                        host = sharedTransitionHost,
                    ),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = uiState.title.uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = uiState.collapsedSubtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = AlbumHeroMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AlbumCollapsedPlayButton(albumTitle = uiState.title, onClick = onPlayAll)
    }
}

@Composable
private fun AlbumCollapsedPlayButton(
    albumTitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = Color.White,
        modifier = Modifier.size(AlbumToolbarCircleSize),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = TimbreIcons.PlayFilled,
                contentDescription = stringResource(I18nRes.string.detail_cd_play_item, albumTitle),
                modifier = Modifier.size(20.dp).offset(x = AlbumPlayOpticalOffsetX),
            )
        }
    }
}
