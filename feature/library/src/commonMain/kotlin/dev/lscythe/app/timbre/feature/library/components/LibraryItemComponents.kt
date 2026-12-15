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

package dev.lscythe.app.timbre.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_song_count
import dev.lscythe.app.timbre.core.i18n.library_badge_local
import dev.lscythe.app.timbre.core.i18n.library_cd_more_options_for_track
import dev.lscythe.app.timbre.core.i18n.library_cd_play_album
import dev.lscythe.app.timbre.core.i18n.library_liked_songs_subtitle
import dev.lscythe.app.timbre.core.i18n.library_liked_songs_title
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.navigation.sharedArtistArtwork
import dev.lscythe.app.timbre.core.resources.icons.ChevronRight
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.AlbumQuickPlayButton
import dev.lscythe.app.timbre.core.ui.GlyphPalette
import dev.lscythe.app.timbre.core.ui.PlayingArtworkOverlay
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.TrackMoreVertButton
import dev.lscythe.app.timbre.core.ui.TrackPlaybackState
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val ALBUM_DECODE_SIZE_PX = 384
private const val ARTIST_DECODE_SIZE_PX = 256
private val ItemHorizontalPadding = 16.dp
private val SongArtworkSize = 48.dp
private val SongArtworkCorner = 12.dp
private val SavedBadgeBg = Color(0xCC1C1B1F)

@Composable
internal fun ExpressiveArtistTile(
    artist: ArtistUi,
    artworkSize: Dp,
    showSongCount: Boolean,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val shape = rememberExpressiveShape(seed = artist.name, role = ExpressiveShapeRole.ARTIST)
    val tileColors =
        remember(artist.name, isDarkTheme) {
            expressiveGlyphTileColorsFor(seed = artist.name, isDarkTheme = isDarkTheme)
        }

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TimbreArtwork(
            artworkUri = artist.artworkUri,
            contentDescription = artist.name,
            decodeSizePx = ARTIST_DECODE_SIZE_PX,
            glyphSeed = artist.name,
            shapeOverride = shape,
            containerColorOverride = tileColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(
                    dotColor = tileColors.dotColor,
                    accentColor = tileColors.accentColor,
                ),
            defaults = artworkDefaults,
            modifier =
                Modifier.size(artworkSize)
                    .sharedArtistArtwork(artistId = artist.id.value, host = sharedTransitionHost)
                    .clip(shape)
                    .indication(interactionSource = interactionSource, indication = ripple()),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (showSongCount) {
            Text(
                text =
                    pluralStringResource(
                            I18nRes.plurals.common_song_count,
                            artist.trackCount,
                            artist.trackCount,
                        )
                        .uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun ExpressiveAlbumCard(
    album: AlbumUi,
    showSavedBadge: Boolean,
    showReleaseYear: Boolean,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val shape = rememberExpressiveShape(seed = album.title, role = ExpressiveShapeRole.ALBUM)
    val tileColors =
        remember(album.title, isDarkTheme) {
            expressiveGlyphTileColorsFor(seed = album.title, isDarkTheme = isDarkTheme)
        }
    val releaseYear = album.releaseYear
    val subtitle =
        if (showReleaseYear && releaseYear != null) {
            "${album.artistName} · $releaseYear"
        } else {
            album.artistName
        }

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            TimbreArtwork(
                artworkUri = album.artworkUri,
                contentDescription = album.title,
                decodeSizePx = ALBUM_DECODE_SIZE_PX,
                glyphSeed = album.title,
                shapeOverride = shape,
                containerColorOverride = tileColors.containerColor,
                glyphPaletteOverride =
                    GlyphPalette(
                        dotColor = tileColors.dotColor,
                        accentColor = tileColors.accentColor,
                    ),
                defaults = artworkDefaults,
                modifier =
                    Modifier.matchParentSize()
                        .sharedAlbumArtwork(albumId = album.id.value, host = sharedTransitionHost)
                        .clip(shape)
                        .indication(interactionSource = interactionSource, indication = ripple()),
            )
            if (showSavedBadge) {
                LocalAlbumBadgePill(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp))
            }
            AlbumQuickPlayButton(
                contentDescription =
                    stringResource(I18nRes.string.library_cd_play_album, album.title),
                onClick = onQuickPlay,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LocalAlbumBadgePill(modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = SavedBadgeBg,
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = stringResource(I18nRes.string.library_badge_local),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PinnedLikedSongsRow(
    likedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = ItemHorizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(SongArtworkCorner),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(SongArtworkSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PixelIcon(
                    imageVector = TimbreIcons.HeartFilled,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.library_liked_songs_title),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            val countText =
                pluralStringResource(I18nRes.plurals.common_song_count, likedCount, likedCount)
            Text(
                text = stringResource(I18nRes.string.library_liked_songs_subtitle, countText),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        PixelIcon(
            imageVector = TimbreIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun LibrarySongRow(
    track: TrackUi,
    playbackState: TrackPlaybackState,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null,
) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val tileColors =
        remember(track.glyphSeed, isDarkTheme) {
            expressiveGlyphTileColorsFor(seed = track.glyphSeed, isDarkTheme = isDarkTheme)
        }
    val shape = RoundedCornerShape(SongArtworkCorner)
    val titleColor =
        if (playbackState == TrackPlaybackState.INACTIVE) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.primary
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = ItemHorizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.size(SongArtworkSize), contentAlignment = Alignment.Center) {
            TimbreArtwork(
                artworkUri = track.artworkUri,
                contentDescription = null,
                glyphSeed = track.glyphSeed,
                shapeOverride = shape,
                containerColorOverride = tileColors.containerColor,
                glyphPaletteOverride =
                    GlyphPalette(
                        dotColor = tileColors.dotColor,
                        accentColor = tileColors.accentColor,
                    ),
                defaults = artworkDefaults,
                modifier = Modifier.matchParentSize(),
            )
            if (playbackState != TrackPlaybackState.INACTIVE) {
                PlayingArtworkOverlay(
                    isPlaying = playbackState == TrackPlaybackState.PLAYING,
                    shape = shape,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = track.title,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = track.artistDisplayName,
                style =
                    MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicText(
            text = track.formattedDuration,
            style =
                MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            maxLines = 1,
        )
        if (onMoreClick != null) {
            TrackMoreVertButton(
                contentDescription =
                    stringResource(I18nRes.string.library_cd_more_options_for_track, track.title),
                onClick = onMoreClick,
            )
        }
    }
}

@Composable
internal fun LibraryRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = ItemHorizontalPadding),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}

internal fun resolveTrackPlaybackState(
    trackId: TrackId,
    playingTrackId: TrackId?,
    isPlaying: Boolean,
): TrackPlaybackState =
    when {
        trackId != playingTrackId -> TrackPlaybackState.INACTIVE
        isPlaying -> TrackPlaybackState.PLAYING
        else -> TrackPlaybackState.PAUSED
    }
