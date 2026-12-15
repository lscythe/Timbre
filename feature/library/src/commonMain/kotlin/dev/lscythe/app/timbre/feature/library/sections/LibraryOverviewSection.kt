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

package dev.lscythe.app.timbre.feature.library.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_see_all
import dev.lscythe.app.timbre.core.i18n.library_overview_albums_subtitle
import dev.lscythe.app.timbre.core.i18n.library_overview_artists_subtitle
import dev.lscythe.app.timbre.core.i18n.library_overview_playlists_subtitle
import dev.lscythe.app.timbre.core.i18n.library_overview_songs_subtitle
import dev.lscythe.app.timbre.core.i18n.library_section_albums
import dev.lscythe.app.timbre.core.i18n.library_section_artists
import dev.lscythe.app.timbre.core.i18n.library_section_playlists
import dev.lscythe.app.timbre.core.i18n.library_section_songs
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.resources.icons.ChevronRight
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.ArtworkKind
import dev.lscythe.app.timbre.core.ui.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.feature.library.LibraryScreenActions
import dev.lscythe.app.timbre.feature.library.LibraryUiState
import dev.lscythe.app.timbre.feature.library.components.ExpressiveAlbumCard
import dev.lscythe.app.timbre.feature.library.components.ExpressiveArtistTile
import dev.lscythe.app.timbre.feature.library.components.LibraryRowDivider
import dev.lscythe.app.timbre.feature.library.components.LibrarySongRow
import dev.lscythe.app.timbre.feature.library.components.PinnedLikedSongsRow
import dev.lscythe.app.timbre.feature.library.components.resolveTrackPlaybackState
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val OverviewPadding = 16.dp
private val OverviewArtistSize = 86.dp
private val OverviewAlbumCardWidth = 156.dp
private const val OVERVIEW_ARTIST_LIMIT = 8
private const val OVERVIEW_ALBUM_LIMIT = 6

@Composable
internal fun LibraryOverviewSection(
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val artistArtworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ARTIST)
    val albumArtworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM)
    val trackArtworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK)
    TrackScrollJank(scrollableState = listState, stateName = "library:all")

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
    ) {
        if (uiState.artists.isNotEmpty()) {
            item(key = "overview_artists_header", contentType = "section_header") {
                OverviewSectionHeader(
                    title = stringResource(I18nRes.string.library_section_artists),
                    subtitle =
                        stringResource(
                            I18nRes.string.library_overview_artists_subtitle,
                            uiState.artists.size,
                        ),
                    showSeeAll = uiState.artists.size > OVERVIEW_ARTIST_LIMIT,
                    onSeeAll = actions.onOpenAllArtists,
                )
            }
            item(key = "overview_artists_row", contentType = "artists_row") {
                OverviewArtistsRow(
                    artists = uiState.artists,
                    artworkDefaults = artistArtworkDefaults,
                    sharedTransitionHost = sharedTransitionHost,
                    onArtistClick = actions.onArtistClick,
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        if (uiState.albums.isNotEmpty()) {
            item(key = "overview_albums_header", contentType = "section_header") {
                OverviewSectionHeader(
                    title = stringResource(I18nRes.string.library_section_albums),
                    subtitle =
                        stringResource(
                            I18nRes.string.library_overview_albums_subtitle,
                            uiState.albums.size,
                        ),
                    showSeeAll = uiState.albums.size > OVERVIEW_ALBUM_LIMIT,
                    onSeeAll = actions.onOpenAllAlbums,
                )
            }
            item(key = "overview_albums_row", contentType = "albums_row") {
                OverviewAlbumsRow(
                    albums = uiState.albums,
                    artworkDefaults = albumArtworkDefaults,
                    sharedTransitionHost = sharedTransitionHost,
                    onAlbumClick = actions.onAlbumClick,
                    onPlayAlbum = actions.onPlayAlbum,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        if (uiState.recentTracks.isNotEmpty() || uiState.likedTrackCount > 0) {
            item(key = "overview_songs_header", contentType = "section_header") {
                OverviewSectionHeader(
                    title = stringResource(I18nRes.string.library_section_songs),
                    subtitle = stringResource(I18nRes.string.library_overview_songs_subtitle),
                    showSeeAll = uiState.totalTrackCount > uiState.recentTracks.size,
                    onSeeAll = actions.onOpenAllSongs,
                )
            }
            item(key = "overview_liked_songs", contentType = "liked_songs") {
                PinnedLikedSongsRow(
                    likedCount = uiState.likedTrackCount,
                    onClick = actions.onLikedSongsClick,
                )
                LibraryRowDivider()
            }
            itemsIndexed(
                items = uiState.recentTracks,
                key = { _, track -> "recent_${track.id.value}" },
                contentType = { _, _ -> "recent_song" },
            ) { index, track ->
                LibrarySongRow(
                    track = track,
                    playbackState =
                        resolveTrackPlaybackState(
                            trackId = track.id,
                            playingTrackId = uiState.currentlyPlayingTrackId,
                            isPlaying = uiState.isPlaybackActive,
                        ),
                    artworkDefaults = trackArtworkDefaults,
                    onClick = { actions.onRecentTrackClick(track.id) },
                    onMoreClick = { actions.onTrackMoreClick(track) },
                )
                if (index < uiState.recentTracks.lastIndex) {
                    LibraryRowDivider()
                }
            }
            item(key = "overview_songs_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        item(key = "overview_playlists_header", contentType = "playlists_header") {
            OverviewPlaylistsHeader(
                playlistCount = uiState.totalPlaylistCount,
                modifier = Modifier.padding(horizontal = OverviewPadding, vertical = 8.dp),
            )
        }

        if (uiState.playlistGroups.isEmpty()) {
            item(key = "overview_playlists_empty", contentType = "playlists_empty") {
                EmptyPlaylistsCard(
                    onCreatePlaylist = actions.onOpenCreatePlaylist,
                    modifier = Modifier.padding(horizontal = OverviewPadding, vertical = 6.dp),
                )
            }
        } else {
            items(
                items = uiState.playlistGroups,
                key = { group -> "overview_genre_${group.key}" },
                contentType = { "playlist_genre" },
            ) { group ->
                PlaylistGenreAccordionCard(
                    group = group,
                    isExpanded = group.key in uiState.expandedGenreKeys,
                    onToggleExpand = { actions.onToggleGenreExpanded(group.key) },
                    onPlaylistClick = actions.onPlaylistClick,
                    sharedTransitionHost = sharedTransitionHost,
                    modifier = Modifier.padding(horizontal = OverviewPadding, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun OverviewSectionHeader(
    title: String,
    subtitle: String,
    showSeeAll: Boolean,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = OverviewPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (showSeeAll) {
            Surface(
                onClick = onSeeAll,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(I18nRes.string.common_action_see_all).uppercase(),
                        style =
                            MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    PixelIcon(
                        imageVector = TimbreIcons.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewPlaylistsHeader(
    playlistCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(I18nRes.string.library_section_playlists),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text =
                stringResource(I18nRes.string.library_overview_playlists_subtitle, playlistCount),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OverviewArtistsRow(
    artists: ImmutableList<ArtistUi>,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
    onArtistClick: (ArtistUi) -> Unit,
) {
    val previewArtists = remember(artists) { artists.take(OVERVIEW_ARTIST_LIMIT) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = OverviewPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(
            items = previewArtists,
            key = { artist -> "row_artist_${artist.id.value}" },
            contentType = { "overview_artist" },
        ) { artist ->
            ExpressiveArtistTile(
                artist = artist,
                artworkSize = OverviewArtistSize,
                showSongCount = false,
                artworkDefaults = artworkDefaults,
                onClick = { onArtistClick(artist) },
                sharedTransitionHost = sharedTransitionHost,
                modifier = Modifier.width(OverviewArtistSize + 8.dp),
            )
        }
    }
}

@Composable
private fun OverviewAlbumsRow(
    albums: ImmutableList<AlbumUi>,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
    onAlbumClick: (AlbumUi) -> Unit,
    onPlayAlbum: (AlbumUi) -> Unit,
) {
    val previewAlbums = remember(albums) { albums.take(OVERVIEW_ALBUM_LIMIT) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = OverviewPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(
            items = previewAlbums,
            key = { album -> "row_album_${album.id.value}" },
            contentType = { "overview_album" },
        ) { album ->
            ExpressiveAlbumCard(
                album = album,
                showSavedBadge = false,
                showReleaseYear = false,
                artworkDefaults = artworkDefaults,
                onClick = { onAlbumClick(album) },
                onQuickPlay = { onPlayAlbum(album) },
                sharedTransitionHost = sharedTransitionHost,
                modifier = Modifier.width(OverviewAlbumCardWidth),
            )
        }
    }
}
