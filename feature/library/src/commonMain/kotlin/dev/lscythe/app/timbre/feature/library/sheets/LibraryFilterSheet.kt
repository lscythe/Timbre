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

package dev.lscythe.app.timbre.feature.library.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.library_filter_action_reset
import dev.lscythe.app.timbre.core.i18n.library_filter_section_made_by
import dev.lscythe.app.timbre.core.i18n.library_filter_section_sort
import dev.lscythe.app.timbre.core.i18n.library_filter_section_source
import dev.lscythe.app.timbre.core.i18n.library_filter_show_albums
import dev.lscythe.app.timbre.core.i18n.library_filter_show_artists
import dev.lscythe.app.timbre.core.i18n.library_filter_show_playlists
import dev.lscythe.app.timbre.core.i18n.library_filter_show_songs
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import dev.lscythe.app.timbre.feature.library.AlbumSortOrder
import dev.lscythe.app.timbre.feature.library.ArtistSortOrder
import dev.lscythe.app.timbre.feature.library.LibraryFilterConfig
import dev.lscythe.app.timbre.feature.library.LibrarySourceFilter
import dev.lscythe.app.timbre.feature.library.LibraryTab
import dev.lscythe.app.timbre.feature.library.LibraryUiState
import dev.lscythe.app.timbre.feature.library.PlaylistMadeByFilter
import dev.lscythe.app.timbre.feature.library.PlaylistSortOrder
import dev.lscythe.app.timbre.feature.library.SongSortOrder
import dev.lscythe.app.timbre.feature.library.label
import dev.lscythe.app.timbre.feature.library.labelRes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val SheetCornerRadius = 28.dp
private val CtaButtonHeight = 56.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryFilterBottomSheet(
    uiState: LibraryUiState,
    onUpdateFilterConfig: ((LibraryFilterConfig) -> LibraryFilterConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val sheetContainerColor =
        if (LocalTimbreDarkTheme.current) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.background
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
        containerColor = sheetContainerColor,
        dragHandle = { PixelSheetDragHandle() },
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            FilterSheetHeader(title = filterSheetTitle(uiState.selectedTab), onReset = onReset)

            FilterSheetTabSections(
                uiState = uiState,
                onUpdateFilterConfig = onUpdateFilterConfig,
            )

            FilterSheetShowButton(
                label = filterSheetCtaLabel(uiState),
                onClick = onDismiss,
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun FilterSheetHeader(
    title: String,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(I18nRes.string.library_filter_action_reset),
            style =
                MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onReset)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun FilterSheetTabSections(
    uiState: LibraryUiState,
    onUpdateFilterConfig: ((LibraryFilterConfig) -> LibraryFilterConfig) -> Unit,
) {
    val sourceLabels = LibrarySourceFilter.entries.map { it.label().asString() }.toImmutableList()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        when (uiState.selectedTab) {
            LibraryTab.PLAYLISTS -> PlaylistsFilterControls(uiState, onUpdateFilterConfig)
            LibraryTab.ARTISTS -> ArtistsFilterControls(uiState, sourceLabels, onUpdateFilterConfig)
            LibraryTab.ALBUMS -> AlbumsFilterControls(uiState, sourceLabels, onUpdateFilterConfig)
            LibraryTab.ALL,
            LibraryTab.TRACKS -> SongsFilterControls(uiState, sourceLabels, onUpdateFilterConfig)
        }
    }
}

@Composable
private fun PlaylistsFilterControls(
    uiState: LibraryUiState,
    onUpdateFilterConfig: ((LibraryFilterConfig) -> LibraryFilterConfig) -> Unit,
) {
    val sortLabels =
        PlaylistSortOrder.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    val madeByLabels =
        PlaylistMadeByFilter.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.playlistSortOrder.ordinal,
            onSelect = { idx ->
                val next = PlaylistSortOrder.entries[idx]
                onUpdateFilterConfig { it.copy(playlistSortOrder = next) }
            },
        )
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_made_by),
            labels = madeByLabels,
            selectedIndex = uiState.playlistMadeByFilter.ordinal,
            onSelect = { idx ->
                val next = PlaylistMadeByFilter.entries[idx]
                onUpdateFilterConfig { it.copy(playlistMadeByFilter = next) }
            },
        )
    }
}

@Composable
private fun ArtistsFilterControls(
    uiState: LibraryUiState,
    sourceLabels: ImmutableList<String>,
    onUpdateFilterConfig: ((LibraryFilterConfig) -> LibraryFilterConfig) -> Unit,
) {
    val sortLabels = ArtistSortOrder.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.artistSortOrder.ordinal,
            onSelect = { idx ->
                val next = ArtistSortOrder.entries[idx]
                onUpdateFilterConfig { it.copy(artistSortOrder = next) }
            },
        )
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_source),
            labels = sourceLabels,
            selectedIndex = uiState.artistSourceFilter.ordinal,
            onSelect = { idx ->
                val next = LibrarySourceFilter.entries[idx]
                onUpdateFilterConfig { it.copy(artistSourceFilter = next) }
            },
        )
    }
}

@Composable
private fun AlbumsFilterControls(
    uiState: LibraryUiState,
    sourceLabels: ImmutableList<String>,
    onUpdateFilterConfig: ((LibraryFilterConfig) -> LibraryFilterConfig) -> Unit,
) {
    val sortLabels = AlbumSortOrder.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.albumSortOrder.ordinal,
            onSelect = { idx ->
                val next = AlbumSortOrder.entries[idx]
                onUpdateFilterConfig { it.copy(albumSortOrder = next) }
            },
        )
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_source),
            labels = sourceLabels,
            selectedIndex = uiState.albumSourceFilter.ordinal,
            onSelect = { idx ->
                val next = LibrarySourceFilter.entries[idx]
                onUpdateFilterConfig { it.copy(albumSourceFilter = next) }
            },
        )
        DownloadedOnlyToggleCard(
            isChecked = uiState.isAlbumsDownloadedOnly,
            onCheckedChange = { checked ->
                onUpdateFilterConfig { it.copy(isAlbumsDownloadedOnly = checked) }
            },
        )
    }
}

@Composable
private fun SongsFilterControls(
    uiState: LibraryUiState,
    sourceLabels: ImmutableList<String>,
    onUpdateFilterConfig: ((LibraryFilterConfig) -> LibraryFilterConfig) -> Unit,
) {
    val sortLabels = SongSortOrder.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.songSortOrder.ordinal,
            onSelect = { idx ->
                val next = SongSortOrder.entries[idx]
                onUpdateFilterConfig { it.copy(songSortOrder = next) }
            },
        )
        FilterSectionBlock(
            eyebrow = stringResource(I18nRes.string.library_filter_section_source),
            labels = sourceLabels,
            selectedIndex = uiState.songSourceFilter.ordinal,
            onSelect = { idx ->
                val next = LibrarySourceFilter.entries[idx]
                onUpdateFilterConfig { it.copy(songSourceFilter = next) }
            },
        )
        DownloadedOnlyToggleCard(
            isChecked = uiState.isSongsDownloadedOnly,
            onCheckedChange = { checked ->
                onUpdateFilterConfig { it.copy(isSongsDownloadedOnly = checked) }
            },
        )
    }
}

@Composable
private fun FilterSheetShowButton(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().height(CtaButtonHeight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
            )
        }
    }
}

@Composable
private fun filterSheetTitle(tab: LibraryTab): String =
    when (tab) {
        LibraryTab.PLAYLISTS -> stringResource(LibraryTab.PLAYLISTS.labelRes())
        LibraryTab.ARTISTS -> stringResource(LibraryTab.ARTISTS.labelRes())
        LibraryTab.ALBUMS -> stringResource(LibraryTab.ALBUMS.labelRes())
        LibraryTab.ALL,
        LibraryTab.TRACKS -> stringResource(LibraryTab.TRACKS.labelRes())
    }

@Composable
private fun filterSheetCtaLabel(uiState: LibraryUiState): String =
    when (uiState.selectedTab) {
        LibraryTab.PLAYLISTS ->
            pluralStringResource(
                I18nRes.plurals.library_filter_show_playlists,
                uiState.totalPlaylistCount,
                uiState.totalPlaylistCount,
            )
        LibraryTab.ARTISTS ->
            pluralStringResource(
                I18nRes.plurals.library_filter_show_artists,
                uiState.artists.size,
                uiState.artists.size,
            )
        LibraryTab.ALBUMS ->
            pluralStringResource(
                I18nRes.plurals.library_filter_show_albums,
                uiState.albums.size,
                uiState.albums.size,
            )
        LibraryTab.ALL,
        LibraryTab.TRACKS ->
            pluralStringResource(
                I18nRes.plurals.library_filter_show_songs,
                uiState.tracks.size,
                uiState.tracks.size,
            )
    }
