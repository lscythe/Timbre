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

package dev.lscythe.app.timbre.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.ArtworkKind
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.TrackPlaybackState
import dev.lscythe.app.timbre.core.ui.TrackRow
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.rememberTrackRowStyle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.drop

private const val ADD_FOLDER_LABEL = "Add folder"
private const val SCAN_LIBRARY_LABEL = "Scan library"
private const val FOLDER_CONTENT_TYPE = "folder"
private const val TRACK_CONTENT_TYPE = "track"
private const val ALBUM_CONTENT_TYPE = "album"
private const val ARTIST_CONTENT_TYPE = "artist"
private const val ALBUM_CARD_ARTWORK_DECODE_SIZE_PX = 384
private val AlbumGridMinCellSize = 156.dp
private val ArtistArtworkSize = 44.dp
private val ArtistRowMinHeight = 56.dp
private val ArtistRowVerticalPadding = 8.dp
private val ArtistRowContentSpacing = 16.dp
private val ScreenHorizontalPadding = 16.dp
private val ScreenVerticalSpacing = 8.dp
private val AlbumGridSpacing = 12.dp

/** Stateless Library screen displaying Tracks, Albums, Artists, full-text search, and scan UI. */
@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (LibraryTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRequestScan: () -> Unit,
    onRequestPermission: () -> Unit,
    onPickFolder: (() -> Unit)?,
    onRemoveFolder: (String) -> Unit,
    onTrackClick: (TrackId) -> Unit,
    onAlbumClick: (AlbumUi) -> Unit,
    onArtistClick: (ArtistUi) -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LibrarySearchBar(
                query = uiState.searchQuery,
                isScanning = uiState.isScanning,
                onQueryChange = onSearchQueryChange,
                onRequestScan = onRequestScan,
                onPickFolder = onPickFolder,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = ScreenHorizontalPadding, vertical = 12.dp),
            )

            if (uiState.isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (onPickFolder != null && uiState.localMusicFolders.isNotEmpty()) {
                LibraryFoldersRow(
                    folders = uiState.localMusicFolders,
                    onRemoveFolder = onRemoveFolder,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            PrimaryTabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
                LibraryTab.entries.forEach { tab ->
                    Tab(
                        selected = uiState.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = { Text(text = tab.label, maxLines = 1) },
                    )
                }
            }

            if (uiState.activeFilter !is LibraryFilter.None) {
                LibraryFilterRow(
                    filter = uiState.activeFilter,
                    onClearFilter = onClearFilter,
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(
                                horizontal = ScreenHorizontalPadding,
                                vertical = ScreenVerticalSpacing,
                            ),
                )
            }

            LibraryTabBody(
                uiState = uiState,
                onRequestScan = onRequestScan,
                onRequestPermission = onRequestPermission,
                onPickFolder = onPickFolder,
                onTrackClick = onTrackClick,
                onAlbumClick = onAlbumClick,
                onArtistClick = onArtistClick,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun LibraryTabBody(
    uiState: LibraryUiState,
    onRequestScan: () -> Unit,
    onRequestPermission: () -> Unit,
    onPickFolder: (() -> Unit)?,
    onTrackClick: (TrackId) -> Unit,
    onAlbumClick: (AlbumUi) -> Unit,
    onArtistClick: (ArtistUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isPermissionRequired) {
        LibraryEmptyState(
            title = "Audio access needed",
            body = "Grant audio storage permission so Timbre can index your local music.",
            primaryActionLabel = "Grant permission",
            onPrimaryAction = onRequestPermission,
            secondaryActionLabel = null,
            onSecondaryAction = null,
            modifier = modifier,
        )
        return
    }

    when (uiState.selectedTab) {
        LibraryTab.TRACKS ->
            TracksTab(
                tracks = uiState.tracks,
                currentlyPlayingTrackId = uiState.currentlyPlayingTrackId,
                isPlaybackActive = uiState.isPlaybackActive,
                hasSearchQuery = uiState.searchQuery.isNotBlank(),
                hasFolders = uiState.localMusicFolders.isNotEmpty(),
                onTrackClick = onTrackClick,
                onRequestScan = onRequestScan,
                onPickFolder = onPickFolder,
                modifier = modifier,
            )

        LibraryTab.ALBUMS ->
            AlbumsTab(
                albums = uiState.albums,
                onAlbumClick = onAlbumClick,
                onRequestScan = onRequestScan,
                onPickFolder = onPickFolder,
                modifier = modifier,
            )

        LibraryTab.ARTISTS ->
            ArtistsTab(
                artists = uiState.artists,
                onArtistClick = onArtistClick,
                onRequestScan = onRequestScan,
                onPickFolder = onPickFolder,
                modifier = modifier,
            )
    }
}

@Composable
private fun EmptyTracksState(
    hasSearchQuery: Boolean,
    hasFolders: Boolean,
    onRequestScan: () -> Unit,
    onPickFolder: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    when {
        hasSearchQuery ->
            LibraryEmptyState(
                title = "No matching tracks",
                body = "Try a different title, artist, album, or genre query.",
                primaryActionLabel = null,
                onPrimaryAction = null,
                secondaryActionLabel = null,
                onSecondaryAction = null,
                modifier = modifier,
            )

        onPickFolder != null && !hasFolders ->
            LibraryEmptyState(
                title = "Your library is empty",
                body = "Add a local music folder to start scanning your tracks.",
                primaryActionLabel = ADD_FOLDER_LABEL,
                onPrimaryAction = onPickFolder,
                secondaryActionLabel = null,
                onSecondaryAction = null,
                modifier = modifier,
            )

        else ->
            LibraryEmptyState(
                title = "Your library is empty",
                body = "Scan your device to import local audio files.",
                primaryActionLabel = SCAN_LIBRARY_LABEL,
                onPrimaryAction = onRequestScan,
                secondaryActionLabel = if (onPickFolder != null) ADD_FOLDER_LABEL else null,
                onSecondaryAction = onPickFolder,
                modifier = modifier,
            )
    }
}

@Composable
private fun LibrarySearchBar(
    query: String,
    isScanning: Boolean,
    onQueryChange: (String) -> Unit,
    onRequestScan: () -> Unit,
    onPickFolder: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val fieldState = rememberTextFieldState(initialText = query)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }
            .drop(1)
            .collect { text -> currentOnQueryChange(text) }
    }
    val currentQuery by rememberUpdatedState(query)
    LaunchedEffect(fieldState) {
        snapshotFlow { currentQuery }
            .collect { externalQuery ->
                if (!isFocused && externalQuery != fieldState.text.toString()) {
                    fieldState.setTextAndPlaceCursorAtEnd(externalQuery)
                }
            }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            state = fieldState,
            lineLimits = TextFieldLineLimits.SingleLine,
            placeholder = { Text(text = "Search tracks, artists, albums") },
            trailingIcon =
                if (fieldState.text.isNotEmpty()) {
                    { TextButton(onClick = fieldState::clearText) { Text(text = "Clear") } }
                } else {
                    null
                },
            interactionSource = interactionSource,
            modifier = Modifier.weight(1f),
        )

        FilledTonalButton(
            onClick = onRequestScan,
            enabled = !isScanning,
        ) {
            Text(text = if (isScanning) "Scanning" else "Scan")
        }

        if (onPickFolder != null) {
            OutlinedButton(onClick = onPickFolder) { Text(text = ADD_FOLDER_LABEL) }
        }
    }
}

@Composable
private fun LibraryFoldersRow(
    folders: ImmutableList<String>,
    onRemoveFolder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = folders,
            key = { folder -> folder },
            contentType = { FOLDER_CONTENT_TYPE },
        ) { folder ->
            InputChip(
                selected = false,
                onClick = { onRemoveFolder(folder) },
                label = {
                    Text(
                        text = folder,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = { Text(text = "×") },
            )
        }
    }
}

@Composable
private fun LibraryFilterRow(
    filter: LibraryFilter,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label =
        when (filter) {
            LibraryFilter.None -> ""
            LibraryFilter.LikedSongs -> "Liked songs"
            is LibraryFilter.ByAlbum -> "Album: ${filter.title}"
            is LibraryFilter.ByArtist -> "Artist: ${filter.name}"
        }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InputChip(
            selected = true,
            onClick = onClearFilter,
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = { Text(text = "×") },
        )
    }
}

@Composable
private fun TracksTab(
    tracks: ImmutableList<TrackUi>,
    currentlyPlayingTrackId: TrackId?,
    isPlaybackActive: Boolean,
    hasSearchQuery: Boolean,
    hasFolders: Boolean,
    onTrackClick: (TrackId) -> Unit,
    onRequestScan: () -> Unit,
    onPickFolder: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (tracks.isEmpty()) {
        EmptyTracksState(
            hasSearchQuery = hasSearchQuery,
            hasFolders = hasFolders,
            onRequestScan = onRequestScan,
            onPickFolder = onPickFolder,
            modifier = modifier,
        )
        return
    }

    val listState = rememberLazyListState()
    val trackRowStyle = rememberTrackRowStyle()
    TrackScrollJank(scrollableState = listState, stateName = "library_tracks_scroll")

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(
            items = tracks,
            key = { track -> track.id.value },
            contentType = { TRACK_CONTENT_TYPE },
        ) { track ->
            TrackRow(
                track = track,
                playbackState =
                    TrackPlaybackState.of(
                        isCurrent = track.id == currentlyPlayingTrackId,
                        isPlaybackActive = isPlaybackActive,
                    ),
                onClick = { onTrackClick(track.id) },
                style = trackRowStyle,
            )
        }
    }
}

@Composable
private fun AlbumsTab(
    albums: ImmutableList<AlbumUi>,
    onAlbumClick: (AlbumUi) -> Unit,
    onRequestScan: () -> Unit,
    onPickFolder: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (albums.isEmpty()) {
        LibraryEmptyState(
            title = "No albums yet",
            body = "Scan your local library to browse albums.",
            primaryActionLabel = SCAN_LIBRARY_LABEL,
            onPrimaryAction = onRequestScan,
            secondaryActionLabel = if (onPickFolder != null) ADD_FOLDER_LABEL else null,
            onSecondaryAction = onPickFolder,
            modifier = modifier,
        )
        return
    }

    val gridState = rememberLazyGridState()
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM)
    val typography = MaterialTheme.typography
    val colorScheme = MaterialTheme.colorScheme
    val titleStyle =
        remember(typography, colorScheme) {
            typography.titleSmall.copy(color = colorScheme.onSurface)
        }
    val artistStyle =
        remember(typography, colorScheme) {
            typography.bodySmall.copy(color = colorScheme.onSurfaceVariant)
        }
    TrackScrollJank(scrollableState = gridState, stateName = "library_albums_scroll")

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = AlbumGridMinCellSize),
        state = gridState,
        modifier = modifier,
        contentPadding = PaddingValues(all = ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(AlbumGridSpacing),
        verticalArrangement = Arrangement.spacedBy(AlbumGridSpacing),
    ) {
        items(
            items = albums,
            key = { album -> album.id.value },
            contentType = { ALBUM_CONTENT_TYPE },
        ) { album ->
            AlbumCard(
                album = album,
                titleStyle = titleStyle,
                artistStyle = artistStyle,
                artworkDefaults = artworkDefaults,
                onClick = { onAlbumClick(album) },
            )
        }
    }
}

@Composable
private fun AlbumCard(
    album: AlbumUi,
    titleStyle: TextStyle,
    artistStyle: TextStyle,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier) {
        Column {
            TimbreArtwork(
                artworkUri = album.artworkUri,
                contentDescription = null,
                glyphSeed = album.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                decodeSizePx = ALBUM_CARD_ARTWORK_DECODE_SIZE_PX,
                defaults = artworkDefaults,
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                BasicText(
                    text = album.title,
                    style = titleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = album.artistName,
                    style = artistStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArtistsTab(
    artists: ImmutableList<ArtistUi>,
    onArtistClick: (ArtistUi) -> Unit,
    onRequestScan: () -> Unit,
    onPickFolder: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (artists.isEmpty()) {
        LibraryEmptyState(
            title = "No artists yet",
            body = "Scan your local library to browse artists.",
            primaryActionLabel = SCAN_LIBRARY_LABEL,
            onPrimaryAction = onRequestScan,
            secondaryActionLabel = if (onPickFolder != null) ADD_FOLDER_LABEL else null,
            onSecondaryAction = onPickFolder,
            modifier = modifier,
        )
        return
    }

    val listState = rememberLazyListState()
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ARTIST)
    val typography = MaterialTheme.typography
    val colorScheme = MaterialTheme.colorScheme
    val artistNameStyle =
        remember(typography, colorScheme) {
            typography.bodyLarge.copy(color = colorScheme.onSurface)
        }
    TrackScrollJank(scrollableState = listState, stateName = "library_artists_scroll")

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(
            items = artists,
            key = { artist -> artist.id.value },
            contentType = { ARTIST_CONTENT_TYPE },
        ) { artist ->
            ArtistRow(
                artist = artist,
                nameStyle = artistNameStyle,
                artworkDefaults = artworkDefaults,
                onClick = { onArtistClick(artist) },
            )
        }
    }
}

@Composable
private fun ArtistRow(
    artist: ArtistUi,
    nameStyle: TextStyle,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(ArtistRowMinHeight)
                .clickable(onClick = onClick)
                .padding(
                    horizontal = ScreenHorizontalPadding,
                    vertical = ArtistRowVerticalPadding,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArtistRowContentSpacing),
    ) {
        TimbreArtwork(
            artworkUri = artist.artworkUri,
            contentDescription = null,
            glyphSeed = artist.name,
            modifier = Modifier.size(ArtistArtworkSize),
            defaults = artworkDefaults,
        )
        BasicText(
            text = artist.name,
            style = nameStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LibraryEmptyState(
    title: String,
    body: String,
    primaryActionLabel: String?,
    onPrimaryAction: (() -> Unit)?,
    secondaryActionLabel: String?,
    onSecondaryAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Button(onClick = onPrimaryAction) { Text(text = primaryActionLabel) }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                OutlinedButton(onClick = onSecondaryAction) { Text(text = secondaryActionLabel) }
            }
        }
    }
}
