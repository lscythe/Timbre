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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_album_count
import dev.lscythe.app.timbre.core.i18n.common_origin_album
import dev.lscythe.app.timbre.core.i18n.common_origin_artist
import dev.lscythe.app.timbre.core.i18n.common_origin_playlist
import dev.lscythe.app.timbre.core.i18n.common_song_count
import dev.lscythe.app.timbre.core.i18n.library_action_filter
import dev.lscythe.app.timbre.core.i18n.library_artist_count
import dev.lscythe.app.timbre.core.i18n.library_cd_clear_filter
import dev.lscythe.app.timbre.core.i18n.library_filter_liked_songs
import dev.lscythe.app.timbre.core.i18n.library_songs_empty_search
import dev.lscythe.app.timbre.core.i18n.library_songs_empty_view
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Filter
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.ArtworkKind
import dev.lscythe.app.timbre.core.ui.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.feature.library.AlbumSortOrder
import dev.lscythe.app.timbre.feature.library.ArtistSortOrder
import dev.lscythe.app.timbre.feature.library.LibraryFilter
import dev.lscythe.app.timbre.feature.library.LibraryUiState
import dev.lscythe.app.timbre.feature.library.components.ExpressiveAlbumCard
import dev.lscythe.app.timbre.feature.library.components.ExpressiveArtistTile
import dev.lscythe.app.timbre.feature.library.components.LibraryRowDivider
import dev.lscythe.app.timbre.feature.library.components.LibrarySongRow
import dev.lscythe.app.timbre.feature.library.components.PinnedLikedSongsRow
import dev.lscythe.app.timbre.feature.library.components.resolveTrackPlaybackState
import dev.lscythe.app.timbre.feature.library.labelRes
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SONG_CONTENT_TYPE = "song"
private const val ARTIST_GRID_CONTENT_TYPE = "artist_card"
private const val ALBUM_GRID_CONTENT_TYPE = "album_card"
private val ScreenPadding = 16.dp
private val ArtistGridMinCell = 104.dp
private val AlbumGridMinCell = 156.dp

@Composable
internal fun LibrarySubHeaderRow(
    primaryLabel: String,
    secondaryLabel: String,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = secondaryLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Surface(
            onClick = onOpenFilter,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Filter,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(I18nRes.string.library_action_filter),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
internal fun LibrarySongsSection(
    uiState: LibraryUiState,
    onTrackClick: (TrackId) -> Unit,
    onTrackMoreClick: (TrackUi) -> Unit,
    onLikedSongsClick: () -> Unit,
    onClearFilter: () -> Unit,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK)
    TrackScrollJank(scrollableState = listState, stateName = "library:songs")

    val isUnfiltered = uiState.activeFilter is LibraryFilter.None && uiState.searchQuery.isBlank()

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
    ) {
        item(key = "songs_sub_header", contentType = "sub_header") {
            LibrarySubHeaderRow(
                primaryLabel =
                    pluralStringResource(
                            I18nRes.plurals.common_song_count,
                            uiState.tracks.size,
                            uiState.tracks.size,
                        )
                        .uppercase(),
                secondaryLabel = stringResource(uiState.songSortOrder.labelRes()),
                onOpenFilter = onOpenFilter,
                modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp),
            )
        }

        if (uiState.activeFilter !is LibraryFilter.None) {
            item(key = "active_filter_banner", contentType = "filter_banner") {
                ActiveLibraryFilterPill(
                    filter = uiState.activeFilter,
                    onClear = onClearFilter,
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp),
                )
            }
        }

        if (isUnfiltered) {
            item(key = "liked_songs_pinned", contentType = "liked_songs") {
                PinnedLikedSongsRow(
                    likedCount = uiState.likedTrackCount,
                    onClick = onLikedSongsClick,
                )
                LibraryRowDivider()
            }
        }

        if (uiState.tracks.isEmpty()) {
            item(key = "songs_empty", contentType = "empty") {
                LibrarySongsEmptyMessage(hasSearchQuery = uiState.searchQuery.isNotBlank())
            }
        } else {
            itemsIndexed(
                items = uiState.tracks,
                key = { _, track -> track.id.value },
                contentType = { _, _ -> SONG_CONTENT_TYPE },
            ) { index, track ->
                LibrarySongListEntry(
                    track = track,
                    uiState = uiState,
                    artworkDefaults = artworkDefaults,
                    showDivider = index < uiState.tracks.lastIndex,
                    onClick = { onTrackClick(track.id) },
                    onMoreClick = { onTrackMoreClick(track) },
                )
            }
        }
    }
}

@Composable
private fun LibrarySongsEmptyMessage(hasSearchQuery: Boolean) {
    Text(
        text =
            stringResource(
                if (hasSearchQuery) {
                    I18nRes.string.library_songs_empty_search
                } else {
                    I18nRes.string.library_songs_empty_view
                },
            ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 24.dp),
    )
}

@Composable
private fun LibrarySongListEntry(
    track: TrackUi,
    uiState: LibraryUiState,
    artworkDefaults: TimbreArtworkDefaults,
    showDivider: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    Column {
        LibrarySongRow(
            track = track,
            playbackState =
                resolveTrackPlaybackState(
                    trackId = track.id,
                    playingTrackId = uiState.currentlyPlayingTrackId,
                    isPlaying = uiState.isPlaybackActive,
                ),
            artworkDefaults = artworkDefaults,
            onClick = onClick,
            onMoreClick = onMoreClick,
        )
        if (showDivider) {
            LibraryRowDivider()
        }
    }
}

@Composable
internal fun LibraryArtistsSection(
    artists: ImmutableList<ArtistUi>,
    sortOrder: ArtistSortOrder,
    onArtistClick: (ArtistUi) -> Unit,
    onOpenFilter: () -> Unit,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ARTIST)
    TrackScrollJank(scrollableState = gridState, stateName = "library:artists")

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = ArtistGridMinCell),
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = ScreenPadding,
                end = ScreenPadding,
                top = 8.dp,
                bottom = 96.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(
            key = "artists_sub_header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "sub_header",
        ) {
            LibrarySubHeaderRow(
                primaryLabel =
                    pluralStringResource(
                            I18nRes.plurals.library_artist_count,
                            artists.size,
                            artists.size,
                        )
                        .uppercase(),
                secondaryLabel = stringResource(sortOrder.labelRes()),
                onOpenFilter = onOpenFilter,
            )
        }

        items(
            items = artists,
            key = { artist -> artist.id.value },
            contentType = { ARTIST_GRID_CONTENT_TYPE },
        ) { artist ->
            ExpressiveArtistTile(
                artist = artist,
                artworkSize = 96.dp,
                showSongCount = true,
                artworkDefaults = artworkDefaults,
                onClick = { onArtistClick(artist) },
                sharedTransitionHost = sharedTransitionHost,
            )
        }
    }
}

@Composable
internal fun LibraryAlbumsSection(
    albums: ImmutableList<AlbumUi>,
    sortOrder: AlbumSortOrder,
    onAlbumClick: (AlbumUi) -> Unit,
    onPlayAlbum: (AlbumUi) -> Unit,
    onOpenFilter: () -> Unit,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM)
    TrackScrollJank(scrollableState = gridState, stateName = "library:albums")

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = AlbumGridMinCell),
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = ScreenPadding,
                end = ScreenPadding,
                top = 8.dp,
                bottom = 96.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(
            key = "albums_sub_header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "sub_header",
        ) {
            LibrarySubHeaderRow(
                primaryLabel =
                    pluralStringResource(
                            I18nRes.plurals.common_album_count,
                            albums.size,
                            albums.size,
                        )
                        .uppercase(),
                secondaryLabel = stringResource(sortOrder.labelRes()),
                onOpenFilter = onOpenFilter,
            )
        }

        items(
            items = albums,
            key = { album -> album.id.value },
            contentType = { ALBUM_GRID_CONTENT_TYPE },
        ) { album ->
            ExpressiveAlbumCard(
                album = album,
                showSavedBadge = album.isSavedLocally,
                showReleaseYear = true,
                artworkDefaults = artworkDefaults,
                onClick = { onAlbumClick(album) },
                onQuickPlay = { onPlayAlbum(album) },
                sharedTransitionHost = sharedTransitionHost,
            )
        }
    }
}

@Composable
private fun ActiveLibraryFilterPill(
    filter: LibraryFilter,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label =
        when (filter) {
            LibraryFilter.None -> ""
            LibraryFilter.LikedSongs -> stringResource(I18nRes.string.library_filter_liked_songs)
            is LibraryFilter.ByAlbum ->
                stringResource(I18nRes.string.common_origin_album, filter.title.uppercase())
            is LibraryFilter.ByArtist ->
                stringResource(I18nRes.string.common_origin_artist, filter.name.uppercase())
            is LibraryFilter.ByPlaylist ->
                stringResource(I18nRes.string.common_origin_playlist, filter.name.uppercase())
        }
    Surface(
        onClick = onClear,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription = stringResource(I18nRes.string.library_cd_clear_filter),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}
