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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import dev.lscythe.app.timbre.feature.search.SearchUiState
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val ARTIST_ARTWORK_DECODE_PX = 256
private const val ALBUM_ARTWORK_DECODE_PX = 320
private val ArtistItemWidth = 96.dp
private val ArtistAvatarSize = 88.dp
private val AlbumCardSize = 128.dp

@Composable
internal fun ArtistsResultSection(
    artists: ImmutableList<ArtistUi>,
    highlightTerms: ImmutableList<String>,
    onArtistClick: (ArtistUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaults = rememberTimbreArtworkDefaults(ArtworkKind.ARTIST)
    Column(modifier = modifier) {
        SearchSectionHeader(
            title = stringResource(I18nRes.string.search_section_artists),
            count = artists.size,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = SearchHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(items = artists, key = { _, artist -> artist.id.value }) { _, artist ->
                Column(
                    modifier =
                        Modifier.width(ArtistItemWidth).clickable(role = Role.Button) {
                            onArtistClick(artist)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TimbreArtwork(
                        artworkUri = artist.artworkUri,
                        contentDescription = null,
                        decodeSizePx = ARTIST_ARTWORK_DECODE_PX,
                        glyphSeed = artist.name,
                        shapeOverride =
                            rememberExpressiveShape(
                                seed = artist.name,
                                role = ExpressiveShapeRole.ARTIST,
                            ),
                        defaults = defaults,
                        modifier = Modifier.size(ArtistAvatarSize),
                    )
                    CardTitle(artist.name, highlightTerms, TextAlign.Center)
                    CardCaption(
                        pluralStringResource(
                            I18nRes.plurals.search_song_count,
                            artist.trackCount,
                            artist.trackCount,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AlbumsAndPlaylistsResultSection(
    uiState: SearchUiState,
    onAlbumClick: (AlbumUi) -> Unit,
    onPlaylistClick: (PlaylistUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    val albums = uiState.albums
    val playlists = uiState.playlists
    val terms = uiState.highlightTerms
    Column(modifier = modifier) {
        SearchSectionHeader(
            title = stringResource(I18nRes.string.search_section_albums_playlists),
            count = albums.size + playlists.size,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = SearchHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(items = albums, key = { _, album -> "album:${album.id.value}" }) {
                index,
                album ->
                AlbumCard(album, index, terms) { onAlbumClick(album) }
            }
            itemsIndexed(
                items = playlists,
                key = { _, playlist -> "playlist:${playlist.id.value}" },
            ) { index, playlist ->
                PlaylistCard(playlist, albums.size + index, terms) { onPlaylistClick(playlist) }
            }
        }
    }
}

@Composable
private fun AlbumCard(
    album: AlbumUi,
    index: Int,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(AlbumCardSize).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TimbreArtwork(
            artworkUri = album.artworkUri,
            contentDescription = null,
            decodeSizePx = ALBUM_ARTWORK_DECODE_PX,
            glyphSeed = album.title,
            shapeOverride = albumCoverShape(index),
            defaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM),
            modifier = Modifier.size(AlbumCardSize),
        )
        CardTitle(album.title, highlightTerms)
        CardCaption(
            listOfNotNull(
                    album.artistName.takeIf(String::isNotBlank)?.uppercase(),
                    album.releaseYear?.toString(),
                )
                .joinToString(" · "),
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: PlaylistUi,
    index: Int,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(AlbumCardSize).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlaylistCoverArtwork(
            playlistName = playlist.name,
            artworkUri = playlist.artworkUri,
            modifier = Modifier.size(AlbumCardSize).clip(albumCoverShape(index)),
        )
        CardTitle(playlist.name, highlightTerms)
        CardCaption(stringResource(I18nRes.string.search_playlist_by_you, playlist.songCount))
    }
}

@Composable
private fun CardTitle(
    title: String,
    highlightTerms: ImmutableList<String>,
    textAlign: TextAlign = TextAlign.Start,
) {
    Text(
        text =
            buildHighlightedText(
                text = title,
                terms = highlightTerms,
                highlightBackground = timbreAccentFill(),
                highlightForeground = Color.White,
            ),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CardCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
