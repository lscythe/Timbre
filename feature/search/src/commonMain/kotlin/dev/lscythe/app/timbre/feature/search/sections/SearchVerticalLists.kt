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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_playlist_by_you
import dev.lscythe.app.timbre.core.i18n.search_section_albums_playlists
import dev.lscythe.app.timbre.core.i18n.search_section_artists
import dev.lscythe.app.timbre.core.i18n.search_song_count
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.PlaylistCoverArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val VERTICAL_ARTWORK_DECODE_PX = 160
private val VerticalArtworkSize = 48.dp
private val VerticalAlbumShape = RoundedCornerShape(12.dp)

internal fun LazyListScope.artistsVerticalListItems(
    artists: ImmutableList<ArtistUi>,
    highlightTerms: ImmutableList<String>,
    onArtistClick: (ArtistUi) -> Unit,
) {
    item(key = "artists_vertical_header", contentType = "search_section_header") {
        SearchSectionHeader(
            title = stringResource(I18nRes.string.search_section_artists),
            count = artists.size,
            modifier = Modifier.padding(top = SearchSectionSpacing),
        )
    }
    itemsIndexed(
        items = artists,
        key = { _, artist -> "artist_v:${artist.id.value}" },
        contentType = { _, _ -> "search_artist_row" },
    ) { index, artist ->
        SearchGroupedCard(index = index, total = artists.size) {
            ArtistVerticalRow(artist, highlightTerms) { onArtistClick(artist) }
        }
    }
}

internal fun LazyListScope.albumsAndPlaylistsVerticalListItems(
    albums: ImmutableList<AlbumUi>,
    playlists: ImmutableList<PlaylistUi>,
    highlightTerms: ImmutableList<String>,
    onAlbumClick: (AlbumUi) -> Unit,
    onPlaylistClick: (PlaylistUi) -> Unit,
) {
    val total = albums.size + playlists.size
    item(key = "albums_vertical_header", contentType = "search_section_header") {
        SearchSectionHeader(
            title = stringResource(I18nRes.string.search_section_albums_playlists),
            count = total,
            modifier = Modifier.padding(top = SearchSectionSpacing),
        )
    }
    itemsIndexed(
        items = albums,
        key = { _, album -> "album_v:${album.id.value}" },
        contentType = { _, _ -> "search_album_row" },
    ) { index, album ->
        SearchGroupedCard(index = index, total = total) {
            AlbumVerticalRow(album, highlightTerms) { onAlbumClick(album) }
        }
    }
    itemsIndexed(
        items = playlists,
        key = { _, playlist -> "playlist_v:${playlist.id.value}" },
        contentType = { _, _ -> "search_playlist_row" },
    ) { index, playlist ->
        SearchGroupedCard(index = albums.size + index, total = total) {
            PlaylistVerticalRow(playlist, highlightTerms) { onPlaylistClick(playlist) }
        }
    }
}

@Composable
private fun ArtistVerticalRow(
    artist: ArtistUi,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
) {
    VerticalRow(
        title = artist.name,
        caption =
            pluralStringResource(
                I18nRes.plurals.search_song_count,
                artist.trackCount,
                artist.trackCount,
            ),
        highlightTerms = highlightTerms,
        onClick = onClick,
    ) {
        TimbreArtwork(
            artworkUri = artist.artworkUri,
            contentDescription = null,
            decodeSizePx = VERTICAL_ARTWORK_DECODE_PX,
            glyphSeed = artist.name,
            shapeOverride =
                rememberExpressiveShape(seed = artist.name, role = ExpressiveShapeRole.ARTIST),
            defaults = rememberTimbreArtworkDefaults(ArtworkKind.ARTIST),
            modifier = Modifier.size(VerticalArtworkSize),
        )
    }
}

@Composable
private fun AlbumVerticalRow(
    album: AlbumUi,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
) {
    VerticalRow(
        title = album.title,
        caption =
            listOfNotNull(
                    album.artistName.takeIf(String::isNotBlank)?.uppercase(),
                    album.releaseYear?.toString(),
                )
                .joinToString(" · "),
        highlightTerms = highlightTerms,
        onClick = onClick,
    ) {
        TimbreArtwork(
            artworkUri = album.artworkUri,
            contentDescription = null,
            decodeSizePx = VERTICAL_ARTWORK_DECODE_PX,
            glyphSeed = album.title,
            shapeOverride = VerticalAlbumShape,
            defaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM),
            modifier = Modifier.size(VerticalArtworkSize),
        )
    }
}

@Composable
private fun PlaylistVerticalRow(
    playlist: PlaylistUi,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
) {
    VerticalRow(
        title = playlist.name,
        caption = stringResource(I18nRes.string.search_playlist_by_you, playlist.songCount),
        highlightTerms = highlightTerms,
        onClick = onClick,
    ) {
        PlaylistCoverArtwork(
            playlistName = playlist.name,
            artworkUri = playlist.artworkUri,
            modifier = Modifier.size(VerticalArtworkSize),
        )
    }
}

@Composable
private fun VerticalRow(
    title: String,
    caption: String,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
    artwork: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        artwork()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text =
                    buildHighlightedText(
                        text = title,
                        terms = highlightTerms,
                        highlightBackground = timbreAccentFill(),
                        highlightForeground = Color.White,
                    ),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (caption.isNotBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = "→",
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurfaceVariant,
        )
    }
}
