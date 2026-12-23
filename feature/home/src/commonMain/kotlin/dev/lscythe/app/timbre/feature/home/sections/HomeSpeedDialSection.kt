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

package dev.lscythe.app.timbre.feature.home.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphFamily
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_song_count
import dev.lscythe.app.timbre.core.i18n.home_speed_dial_liked_songs
import dev.lscythe.app.timbre.core.i18n.home_speed_dial_songs_count
import dev.lscythe.app.timbre.core.i18n.home_speed_dial_type_album
import dev.lscythe.app.timbre.core.i18n.home_speed_dial_type_album_only
import dev.lscythe.app.timbre.core.i18n.home_speed_dial_type_artist
import dev.lscythe.app.timbre.core.i18n.home_speed_dial_type_playlist
import dev.lscythe.app.timbre.core.i18n.home_speed_dial_type_playlist_count
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.navigation.sharedArtistArtwork
import dev.lscythe.app.timbre.core.navigation.sharedPlaylistArtwork
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.PlaylistCoverArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.feature.home.HomeScreenActions
import dev.lscythe.app.timbre.feature.home.SpeedDialTileUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SPEED_DIAL_COLUMNS = 2
private const val SPEED_DIAL_ARTWORK_DECODE_PX = 160
private const val LIKED_SONGS_GLYPH_SEED = "timbre_liked_songs_rings"
private val SpeedDialTileHeight = 64.dp
private val SpeedDialTileCorner = 18.dp
private val SpeedDialTileShape = RoundedCornerShape(SpeedDialTileCorner)
private val SpeedDialGridGap = 10.dp
private val SpeedDialFallbackInkSurface = Color(0xFF1C1B1F)
private val LikedSongsArtworkShade = Color.Black.copy(alpha = 0.12f)

/** 2-column grid of compact 64dp Speed Dial quick-access tiles. */
@Composable
internal fun HomeSpeedDialSection(
    items: ImmutableList<SpeedDialTileUi>,
    sharedTransitionHost: SharedTransitionHost?,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val albumDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM)
    val artistDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ARTIST)
    val rows = remember(items) { items.chunked(SPEED_DIAL_COLUMNS) }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(SpeedDialGridGap),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpeedDialGridGap),
            ) {
                rowItems.forEach { tile ->
                    key(tile.stableKey) {
                        SpeedDialTile(
                            tile = tile,
                            sharedTransitionHost = sharedTransitionHost,
                            albumDefaults = albumDefaults,
                            artistDefaults = artistDefaults,
                            actions = actions,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (rowItems.size < SPEED_DIAL_COLUMNS) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SpeedDialTile(
    tile: SpeedDialTileUi,
    sharedTransitionHost: SharedTransitionHost?,
    albumDefaults: TimbreArtworkDefaults,
    artistDefaults: TimbreArtworkDefaults,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier,
) {
    when (tile) {
        is SpeedDialTileUi.LikedSongs -> {
            LikedSongsSpeedDialTile(
                trackCount = tile.trackCount,
                onClick = actions.onLikedSongsClick,
                modifier = modifier,
            )
        }

        is SpeedDialTileUi.PlaylistTile -> {
            val playlist = tile.playlist
            val subtitle =
                if (playlist.songCount > 0) {
                    val countText =
                        pluralStringResource(
                                I18nRes.plurals.common_song_count,
                                playlist.songCount,
                                playlist.songCount,
                            )
                            .uppercase()
                    stringResource(I18nRes.string.home_speed_dial_type_playlist_count, countText)
                } else {
                    stringResource(I18nRes.string.home_speed_dial_type_playlist)
                }
            StandardSpeedDialTile(
                title = playlist.name,
                subtitle = subtitle,
                onClick = { actions.onPlaylistClick(playlist) },
                modifier = modifier,
                leadingArtwork = {
                    Box(
                        modifier =
                            Modifier.size(SpeedDialTileHeight)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        PlaylistCoverArtwork(
                            playlistName = playlist.name,
                            artworkUri = playlist.artworkUri,
                            decodeSizePx = SPEED_DIAL_ARTWORK_DECODE_PX,
                            modifier =
                                Modifier.fillMaxSize()
                                    .padding(4.dp)
                                    .sharedPlaylistArtwork(
                                        playlistId = playlist.id.value,
                                        host = sharedTransitionHost,
                                    ),
                        )
                    }
                },
            )
        }

        is SpeedDialTileUi.AlbumTile -> {
            val album = tile.album
            val subtitle =
                if (album.artistName.isNotBlank()) {
                    stringResource(
                        I18nRes.string.home_speed_dial_type_album,
                        album.artistName.uppercase(),
                    )
                } else {
                    stringResource(I18nRes.string.home_speed_dial_type_album_only)
                }
            StandardSpeedDialTile(
                title = album.title,
                subtitle = subtitle,
                onClick = { actions.onAlbumClick(album) },
                modifier = modifier,
                leadingArtwork = {
                    SpeedDialArtworkBox(
                        artworkUri = album.artworkUri,
                        glyphSeed = album.title,
                        defaults = albumDefaults,
                        modifier =
                            Modifier.size(SpeedDialTileHeight)
                                .sharedAlbumArtwork(
                                    albumId = album.id.value,
                                    host = sharedTransitionHost,
                                ),
                    )
                },
            )
        }

        is SpeedDialTileUi.ArtistTile -> {
            val artist = tile.artist
            StandardSpeedDialTile(
                title = artist.name,
                subtitle = stringResource(I18nRes.string.home_speed_dial_type_artist),
                onClick = { actions.onArtistClick(artist) },
                modifier = modifier,
                leadingArtwork = {
                    SpeedDialArtworkBox(
                        artworkUri = artist.artworkUri,
                        glyphSeed = artist.name,
                        defaults = artistDefaults,
                        modifier =
                            Modifier.size(SpeedDialTileHeight)
                                .sharedArtistArtwork(
                                    artistId = artist.id.value,
                                    host = sharedTransitionHost,
                                ),
                    )
                },
            )
        }
    }
}

@Composable
private fun LikedSongsSpeedDialTile(
    trackCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glyph = remember {
        NameGlyphGenerator.generate(
            seed = LIKED_SONGS_GLYPH_SEED,
            family = GlyphFamily.CONCENTRIC_RINGS,
        )
    }
    val accentColor = timbreAccentFill()
    Surface(
        onClick = onClick,
        shape = SpeedDialTileShape,
        color = accentColor,
        contentColor = Color.White,
        modifier = modifier.heightIn(min = SpeedDialTileHeight),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlyphCanvas(
                pattern = glyph,
                dotColor = Color.White,
                accentColor = Color.White,
                containerColor = LikedSongsArtworkShade.compositeOver(accentColor),
                modifier = Modifier.size(SpeedDialTileHeight),
            )
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(I18nRes.string.home_speed_dial_liked_songs),
                    style =
                        MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        pluralStringResource(
                            I18nRes.plurals.home_speed_dial_songs_count,
                            trackCount,
                            trackCount,
                        ),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StandardSpeedDialTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingArtwork: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = SpeedDialTileShape,
        color = homeCardSurfaceColor(),
        contentColor = colorScheme.onSurface,
        modifier = modifier.heightIn(min = SpeedDialTileHeight),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            leadingArtwork()
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        ),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SpeedDialArtworkBox(
    artworkUri: String?,
    glyphSeed: String,
    defaults: TimbreArtworkDefaults,
    modifier: Modifier = Modifier,
) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val tileColors =
        remember(glyphSeed, isDarkTheme) {
            expressiveGlyphTileColorsFor(seed = glyphSeed, isDarkTheme = isDarkTheme)
        }
    val isContrastSwapNeeded = !isDarkTheme && tileColors.containerColor == Color.White
    val containerColor =
        if (isContrastSwapNeeded) SpeedDialFallbackInkSurface else tileColors.containerColor
    val dotColor = if (isContrastSwapNeeded) Color.White else tileColors.dotColor
    TimbreArtwork(
        artworkUri = artworkUri,
        contentDescription = null,
        decodeSizePx = SPEED_DIAL_ARTWORK_DECODE_PX,
        glyphSeed = glyphSeed,
        shapeOverride = RectangleShape,
        containerColorOverride = containerColor,
        glyphPaletteOverride =
            GlyphPalette(dotColor = dotColor, accentColor = tileColors.accentColor),
        defaults = defaults,
        modifier = modifier,
    )
}
