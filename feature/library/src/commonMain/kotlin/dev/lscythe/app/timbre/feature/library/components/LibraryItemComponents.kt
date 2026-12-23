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

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveGlyphTileColors
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_song_count
import dev.lscythe.app.timbre.core.i18n.library_cd_more_options_for_track
import dev.lscythe.app.timbre.core.i18n.library_liked_songs_title
import dev.lscythe.app.timbre.core.i18n.library_subtitle_album
import dev.lscythe.app.timbre.core.i18n.library_subtitle_artist
import dev.lscythe.app.timbre.core.i18n.library_subtitle_playlist
import dev.lscythe.app.timbre.core.i18n.library_subtitle_song
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.PlaylistCoverArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.track.PlayingArtworkOverlay
import dev.lscythe.app.timbre.core.ui.track.TrackPlaybackState
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMoreVertButton
import dev.lscythe.app.timbre.feature.library.LibraryItemUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val ARTWORK_DECODE_SIZE_PX = 384
private val ItemHorizontalPadding = 16.dp
private val RowArtworkSize = 48.dp
private val RowArtworkCorner = 12.dp
private val CardArtworkCorner = 16.dp

@Composable
internal fun LibraryEntryRow(
    item: LibraryItemUi,
    playbackState: TrackPlaybackState,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTrackMoreClick: (TrackUi) -> Unit = {},
) {
    if (item is LibraryItemUi.Track) {
        LibrarySongRow(
            track = item.track,
            playbackState = playbackState,
            artworkDefaults = artworkDefaults,
            onClick = onClick,
            modifier = modifier,
            onMoreClick = { onTrackMoreClick(item.track) },
            sourceBadges = item.sourceBadges,
        )
        return
    }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = ItemHorizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LibraryItemArtwork(
            item = item,
            artworkDefaults = artworkDefaults,
            shape = item.artworkShape(RowArtworkCorner),
            modifier = Modifier.size(RowArtworkSize),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                text = libraryItemTitle(item),
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = libraryItemSubtitle(item),
                style =
                    MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            LibrarySourceBadges(badges = item.sourceBadges)
        }
    }
}

@Composable
internal fun LibraryEntryCard(
    item: LibraryItemUi,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.clickable(role = Role.Button, onClick = onClick)) {
        LibraryItemArtwork(
            item = item,
            artworkDefaults = artworkDefaults,
            shape = item.artworkShape(CardArtworkCorner),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = libraryItemTitle(item),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = libraryItemSubtitle(item),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LibrarySourceBadges(badges = item.sourceBadges)
    }
}

@Composable
private fun LibraryItemArtwork(
    item: LibraryItemUi,
    artworkDefaults: TimbreArtworkDefaults,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    when (item) {
        is LibraryItemUi.LikedSongs ->
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = modifier,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PixelIcon(
                        imageVector = TimbreIcons.HeartFilled,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        is LibraryItemUi.Playlist ->
            PlaylistCoverArtwork(
                playlistName = item.playlist.name,
                artworkUri = item.playlist.artworkUri,
                modifier = modifier,
            )
        is LibraryItemUi.Album ->
            SeededArtwork(
                artworkUri = item.album.artworkUri,
                seed = item.album.title,
                shape = shape,
                artworkDefaults = artworkDefaults,
                modifier = modifier,
            )
        is LibraryItemUi.Artist ->
            SeededArtwork(
                artworkUri = item.artist.artworkUri,
                seed = item.artist.name,
                shape = shape,
                artworkDefaults = artworkDefaults,
                modifier = modifier,
            )
        is LibraryItemUi.Track ->
            SeededArtwork(
                artworkUri = item.track.artworkUri,
                seed = item.track.glyphSeed,
                shape = shape,
                artworkDefaults = artworkDefaults,
                modifier = modifier,
            )
    }
}

@Composable
private fun SeededArtwork(
    artworkUri: String?,
    seed: String,
    shape: Shape,
    artworkDefaults: TimbreArtworkDefaults,
    modifier: Modifier = Modifier,
) {
    val tileColors = rememberExpressiveGlyphTileColors(seed)
    TimbreArtwork(
        artworkUri = artworkUri,
        contentDescription = null,
        decodeSizePx = ARTWORK_DECODE_SIZE_PX,
        glyphSeed = seed,
        shapeOverride = shape,
        containerColorOverride = tileColors.containerColor,
        glyphPaletteOverride =
            GlyphPalette(dotColor = tileColors.dotColor, accentColor = tileColors.accentColor),
        defaults = artworkDefaults,
        modifier = modifier,
    )
}

private fun LibraryItemUi.artworkShape(corner: Dp): Shape =
    if (this is LibraryItemUi.Artist) CircleShape else RoundedCornerShape(corner)

@Composable
private fun libraryItemTitle(item: LibraryItemUi): String =
    when (item) {
        is LibraryItemUi.LikedSongs -> stringResource(I18nRes.string.library_liked_songs_title)
        is LibraryItemUi.Playlist -> item.playlist.name
        is LibraryItemUi.Album -> item.album.title
        is LibraryItemUi.Artist -> item.artist.name
        is LibraryItemUi.Track -> item.track.title
    }

@Composable
private fun libraryItemSubtitle(item: LibraryItemUi): String =
    when (item) {
        is LibraryItemUi.LikedSongs ->
            stringResource(I18nRes.string.library_subtitle_playlist, songCountText(item.trackCount))
        is LibraryItemUi.Playlist ->
            stringResource(
                I18nRes.string.library_subtitle_playlist,
                songCountText(item.playlist.songCount),
            )
        is LibraryItemUi.Album ->
            stringResource(I18nRes.string.library_subtitle_album, item.album.artistName)
        is LibraryItemUi.Artist -> stringResource(I18nRes.string.library_subtitle_artist)
        is LibraryItemUi.Track ->
            stringResource(I18nRes.string.library_subtitle_song, item.track.artistDisplayName)
    }

@Composable
private fun songCountText(count: Int): String =
    pluralStringResource(I18nRes.plurals.common_song_count, count, count)

@Composable
internal fun LibrarySongRow(
    track: TrackUi,
    playbackState: TrackPlaybackState,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null,
    sourceBadges: ImmutableList<UiText> = persistentListOf(),
) {
    val tileColors = rememberExpressiveGlyphTileColors(track.glyphSeed)
    val shape = RoundedCornerShape(RowArtworkCorner)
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
        Box(modifier = Modifier.size(RowArtworkSize), contentAlignment = Alignment.Center) {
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                text =
                    stringResource(I18nRes.string.library_subtitle_song, track.artistDisplayName),
                style =
                    MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            LibrarySourceBadges(badges = sourceBadges)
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
