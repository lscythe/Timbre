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

package dev.lscythe.app.timbre.feature.detail.playlist.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_action_play
import dev.lscythe.app.timbre.core.i18n.detail_cd_add_songs
import dev.lscythe.app.timbre.core.i18n.detail_cd_download_playlist
import dev.lscythe.app.timbre.core.i18n.detail_cd_edit_playlist
import dev.lscythe.app.timbre.core.i18n.detail_cd_more_playlist_options
import dev.lscythe.app.timbre.core.i18n.detail_cd_play_item
import dev.lscythe.app.timbre.core.i18n.detail_playlist_search_placeholder
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedPlaylistArtwork
import dev.lscythe.app.timbre.core.resources.icons.Download
import dev.lscythe.app.timbre.core.resources.icons.Edit
import dev.lscythe.app.timbre.core.resources.icons.MoreHorizontal
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.PlaylistCoverArtwork
import dev.lscythe.app.timbre.feature.detail.common.DetailCollapsingToolbarState
import dev.lscythe.app.timbre.feature.detail.common.DetailExpandingSearchTopBarRow
import dev.lscythe.app.timbre.feature.detail.common.rememberDetailCollapsingToolbarState
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailAction
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailScreenActions
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailUiState
import org.jetbrains.compose.resources.stringResource

private const val PLAYLIST_HERO_DECODE_PX = 384
private const val PLAYLIST_COLLAPSED_DECODE_PX = 128
private const val PLAYLIST_EXPANDED_FADE_RATE = 1.9f
private const val PLAYLIST_COLLAPSED_FADE_START = 0.56f
private const val PLAYLIST_COLLAPSED_FADE_SPAN = 0.44f
private const val PLAYLIST_EXPANDED_MIN_SCALE = 0.92f
private const val PLAYLIST_VISIBILITY_EPSILON = 0.01f

private const val PLAYLIST_SEARCH_COLLAPSE_MS = 260
private val PlaylistHeroObsidianLight = Color(0xFF0A0A0C)
private val PlaylistHeroObsidianDark = Color(0xFF141418)
private val PlaylistHeroCircleSurface = Color(0xFF1C1C1F)
private val PlaylistHeroMutedText = Color(0x99FFFFFF)
private val PlaylistExpandedHeight = 304.dp
private val PlaylistCollapsedHeight = 68.dp
private val PlaylistExpandedCorner = 32.dp
private val PlaylistCollapsedCorner = 26.dp
private val PlaylistHeroCoverSize = 112.dp
private val PlaylistCollapsedCoverSize = 40.dp
private val PlaylistActionHeight = 48.dp
private val PlaylistActionCircleSize = 46.dp
private val PlaylistToolbarCircleSize = 42.dp
private val PlaylistPlayOpticalOffsetX = 1.5.dp

@Composable
internal fun rememberPlaylistCollapsingToolbarState(): DetailCollapsingToolbarState =
    rememberDetailCollapsingToolbarState(
        expandedHeight = PlaylistExpandedHeight,
        collapsedHeight = PlaylistCollapsedHeight,
    )

@Composable
internal fun PlaylistCollapsingToolbar(
    uiState: PlaylistDetailUiState,
    toolbarState: DetailCollapsingToolbarState,
    isSearchOpen: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    sharedTransitionHost: SharedTransitionHost?,
    actions: PlaylistDetailScreenActions,
    modifier: Modifier = Modifier,
) {
    val searchProgress by
        animateFloatAsState(
            targetValue = if (isSearchOpen) 1f else 0f,
            animationSpec =
                tween(durationMillis = PLAYLIST_SEARCH_COLLAPSE_MS, easing = FastOutSlowInEasing),
            label = "playlist_search_collapse",
        )
    val fraction = maxOf(toolbarState.collapseFraction, searchProgress)
    val isDark = LocalTimbreDarkTheme.current
    val baseHeroColor = if (isDark) PlaylistHeroObsidianDark else PlaylistHeroObsidianLight
    val heroBackground =
        lerpColor(baseHeroColor, MaterialTheme.colorScheme.background, searchProgress)
    val baseCorner = lerp(PlaylistExpandedCorner, PlaylistCollapsedCorner, fraction)
    val cornerRadius = lerp(baseCorner, 0.dp, searchProgress)
    val contentHeight = lerp(PlaylistExpandedHeight, PlaylistCollapsedHeight, fraction)
    val expandedAlpha = (1f - fraction * PLAYLIST_EXPANDED_FADE_RATE).coerceIn(0f, 1f)
    val collapsedAlpha =
        ((fraction - PLAYLIST_COLLAPSED_FADE_START) / PLAYLIST_COLLAPSED_FADE_SPAN).coerceIn(
            0f,
            1f,
        ) * (1f - searchProgress)
    val isUsingCollapsedCover = fraction >= PLAYLIST_COLLAPSED_FADE_START
    val expandedSharedHost = sharedTransitionHost.takeUnless { isUsingCollapsedCover }
    val collapsedSharedHost = sharedTransitionHost.takeIf { isUsingCollapsedCover }
    val dragState = rememberDraggableState { delta ->
        if (!isSearchOpen) toolbarState.consumeVerticalDelta(delta)
    }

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
            if (expandedAlpha > PLAYLIST_VISIBILITY_EPSILON) {
                PlaylistExpandedToolbarContent(
                    uiState = uiState,
                    fraction = fraction,
                    alpha = expandedAlpha,
                    sharedTransitionHost = expandedSharedHost,
                    actions = actions,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            if (collapsedAlpha > PLAYLIST_VISIBILITY_EPSILON && !isSearchOpen) {
                PlaylistCollapsedToolbarContent(
                    uiState = uiState,
                    alpha = collapsedAlpha,
                    sharedTransitionHost = collapsedSharedHost,
                    onPlayAll = { actions.onAction(PlaylistDetailAction.PlayAll) },
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }

            DetailExpandingSearchTopBarRow(
                isSearchOpen = isSearchOpen,
                query = searchQuery,
                placeholder = stringResource(I18nRes.string.detail_playlist_search_placeholder),
                onQueryChange = onSearchQueryChange,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onNavigateBack = actions.onNavigateBack,
                isOnDarkHero = true,
                showSearchButton = expandedAlpha > PLAYLIST_VISIBILITY_EPSILON,
                searchButtonAlpha = expandedAlpha,
                modifier =
                    Modifier.align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun PlaylistExpandedToolbarContent(
    uiState: PlaylistDetailUiState,
    fraction: Float,
    alpha: Float,
    sharedTransitionHost: SharedTransitionHost?,
    actions: PlaylistDetailScreenActions,
    modifier: Modifier = Modifier,
) {
    val scale = 1f - fraction * (1f - PLAYLIST_EXPANDED_MIN_SCALE)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .height(PlaylistExpandedHeight)
                .padding(horizontal = 20.dp)
                .padding(top = 66.dp, bottom = 22.dp)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                },
        verticalArrangement = Arrangement.Bottom,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            PlaylistCoverArtwork(
                playlistName = uiState.name,
                artworkUri = uiState.artworkUri,
                decodeSizePx = PLAYLIST_HERO_DECODE_PX,
                modifier =
                    Modifier.size(PlaylistHeroCoverSize)
                        .sharedPlaylistArtwork(
                            playlistId = uiState.playlistId.value,
                            host = sharedTransitionHost,
                        ),
            )
            PlaylistHeroMetadataColumn(uiState = uiState, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(20.dp))
        PlaylistHeroActionRow(
            isEditable = uiState.isEditable,
            isDownloadVisible = !uiState.isLocalOnly && uiState.totalTrackCount > 0,
            onPlayAll = { actions.onAction(PlaylistDetailAction.PlayAll) },
            onAddSongs = actions.onOpenAddSongs,
            onEditPlaylist = actions.onOpenEditPlaylist,
            onDownload = { actions.onAction(PlaylistDetailAction.DownloadPlaylist) },
            onOpenOptions = actions.onOpenOptions,
        )
    }
}

@Composable
private fun PlaylistHeroMetadataColumn(
    uiState: PlaylistDetailUiState,
    modifier: Modifier = Modifier,
) {
    val resolvedHeroMetaLine = uiState.heroMetaLine.asString()
    Column(
        modifier = modifier,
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
                text = uiState.eyebrowLabel.asString(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                color = PlaylistHeroMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = uiState.name.uppercase(),
            style =
                MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp, lineHeight = 31.sp),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (resolvedHeroMetaLine.isNotEmpty()) {
            Text(
                text = resolvedHeroMetaLine,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.9.sp,
                        lineHeight = 16.sp,
                    ),
                color = PlaylistHeroMutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlaylistHeroActionRow(
    isEditable: Boolean,
    isDownloadVisible: Boolean,
    onPlayAll: () -> Unit,
    onAddSongs: () -> Unit,
    onEditPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onOpenOptions: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onPlayAll,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier.weight(1f).height(PlaylistActionHeight),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(I18nRes.string.detail_action_play),
                    style =
                        MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                    maxLines = 1,
                )
            }
        }

        if (isEditable) {
            PlaylistActionCircleButton(
                icon = TimbreIcons.Plus,
                contentDescription = stringResource(I18nRes.string.detail_cd_add_songs),
                onClick = onAddSongs,
            )
            PlaylistActionCircleButton(
                icon = TimbreIcons.Edit,
                contentDescription = stringResource(I18nRes.string.detail_cd_edit_playlist),
                onClick = onEditPlaylist,
            )
        }
        if (isDownloadVisible) {
            PlaylistActionCircleButton(
                icon = TimbreIcons.Download,
                contentDescription = stringResource(I18nRes.string.detail_cd_download_playlist),
                onClick = onDownload,
            )
        }
        PlaylistActionCircleButton(
            icon = TimbreIcons.MoreHorizontal,
            contentDescription = stringResource(I18nRes.string.detail_cd_more_playlist_options),
            onClick = onOpenOptions,
        )
    }
}

@Composable
private fun PlaylistActionCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = PlaylistHeroCircleSurface,
        contentColor = Color.White,
        modifier = Modifier.size(PlaylistActionCircleSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun PlaylistCollapsedToolbarContent(
    uiState: PlaylistDetailUiState,
    alpha: Float,
    sharedTransitionHost: SharedTransitionHost?,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(PlaylistCollapsedHeight)
                .padding(start = 70.dp, end = 16.dp)
                .graphicsLayer { this.alpha = alpha },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlaylistCoverArtwork(
            playlistName = uiState.name,
            artworkUri = uiState.artworkUri,
            decodeSizePx = PLAYLIST_COLLAPSED_DECODE_PX,
            modifier =
                Modifier.size(PlaylistCollapsedCoverSize)
                    .sharedPlaylistArtwork(
                        playlistId = uiState.playlistId.value,
                        host = sharedTransitionHost,
                    ),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = uiState.name.uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = uiState.collapsedSubtitle.asString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = PlaylistHeroMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            onClick = onPlayAll,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier.size(PlaylistToolbarCircleSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PixelIcon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription =
                        stringResource(I18nRes.string.detail_cd_play_item, uiState.name),
                    modifier = Modifier.size(20.dp).offset(x = PlaylistPlayOpticalOffsetX),
                )
            }
        }
    }
}
