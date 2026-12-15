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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.DotProgressIndicator
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_cd_clear_search
import dev.lscythe.app.timbre.core.i18n.library_action_add_folder
import dev.lscythe.app.timbre.core.i18n.library_action_scan
import dev.lscythe.app.timbre.core.i18n.library_action_scanning
import dev.lscythe.app.timbre.core.i18n.library_cd_close_search
import dev.lscythe.app.timbre.core.i18n.library_cd_search
import dev.lscythe.app.timbre.core.i18n.library_header_eyebrow
import dev.lscythe.app.timbre.core.i18n.library_header_title
import dev.lscythe.app.timbre.core.i18n.library_search_placeholder
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.FolderPlus
import dev.lscythe.app.timbre.core.resources.icons.Scan
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.feature.library.components.LibraryEmptyState
import dev.lscythe.app.timbre.feature.library.components.LibraryFoldersRow
import dev.lscythe.app.timbre.feature.library.components.LibraryPermissionState
import dev.lscythe.app.timbre.feature.library.sections.LibraryAlbumsSection
import dev.lscythe.app.timbre.feature.library.sections.LibraryArtistsSection
import dev.lscythe.app.timbre.feature.library.sections.LibraryOverviewSection
import dev.lscythe.app.timbre.feature.library.sections.LibraryPlaylistsSection
import dev.lscythe.app.timbre.feature.library.sections.LibrarySongsSection
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val HeaderButtonSize = 44.dp
private val HeaderIconSize = 20.dp
private val ActiveChipDotSize = 6.dp

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    snackbarHostState: SnackbarHostState,
    actions: LibraryScreenActions,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    var isSearchExpanded by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    val isSearchFieldVisible = isSearchExpanded || uiState.searchQuery.isNotEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LibraryTopHeader(
                isScanning = uiState.isScanning,
                isSearchExpanded = isSearchFieldVisible,
                onToggleSearch = {
                    if (isSearchFieldVisible) {
                        actions.onSearchQueryChange("")
                        isSearchExpanded = false
                    } else {
                        isSearchExpanded = true
                    }
                },
                onRequestScan = actions.onRequestScan,
                onPickFolder = actions.onPickFolder,
            )

            LibrarySearchAndScanChrome(
                isSearchVisible = isSearchFieldVisible,
                uiState = uiState,
                actions = actions,
            )

            LibraryCategoryChipRow(
                selectedTab = uiState.selectedTab,
                onSelectTab = actions.onSelectTab,
            )

            LibraryMainContent(
                uiState = uiState,
                actions = actions,
                sharedTransitionHost = sharedTransitionHost,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

@Composable
private fun LibrarySearchAndScanChrome(
    isSearchVisible: Boolean,
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = isSearchVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            LibraryInlineSearchField(
                query = uiState.searchQuery,
                onQueryChange = { next ->
                    actions.onSearchQueryChange(next)
                    if (next.isNotBlank() && uiState.selectedTab != LibraryTab.TRACKS) {
                        actions.onSelectTab(LibraryTab.TRACKS)
                    }
                },
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = ScreenHorizontalPadding, vertical = 4.dp),
            )
        }

        if (uiState.isScanning) {
            DotProgressIndicator(
                modifier = Modifier.padding(top = 4.dp),
                litColor = MaterialTheme.colorScheme.primary,
            )
        }

        if (actions.onPickFolder != null && uiState.localMusicFolders.isNotEmpty()) {
            LibraryFoldersRow(
                folders = uiState.localMusicFolders,
                onRemoveFolder = actions.onRemoveFolder,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LibraryTopHeader(
    isScanning: Boolean,
    isSearchExpanded: Boolean,
    onToggleSearch: () -> Unit,
    onRequestScan: () -> Unit,
    onPickFolder: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = ScreenHorizontalPadding,
                    end = ScreenHorizontalPadding,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(I18nRes.string.library_header_eyebrow),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = stringResource(I18nRes.string.library_header_title),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onPickFolder != null) {
                HeaderCircleButton(
                    icon = TimbreIcons.FolderPlus,
                    contentDescription = stringResource(I18nRes.string.library_action_add_folder),
                    onClick = onPickFolder,
                )
            }
            HeaderCircleButton(
                icon = TimbreIcons.Scan,
                contentDescription =
                    stringResource(
                        if (isScanning) {
                            I18nRes.string.library_action_scanning
                        } else {
                            I18nRes.string.library_action_scan
                        },
                    ),
                isEnabled = !isScanning,
                onClick = onRequestScan,
            )
            HeaderCircleButton(
                icon = if (isSearchExpanded) TimbreIcons.Close else TimbreIcons.Search,
                contentDescription =
                    stringResource(
                        if (isSearchExpanded) {
                            I18nRes.string.library_cd_close_search
                        } else {
                            I18nRes.string.library_cd_search
                        },
                    ),
                onClick = onToggleSearch,
            )
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    isEnabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = isEnabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(HeaderButtonSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(HeaderIconSize),
            )
        }
    }
}

@Composable
private fun LibraryCategoryChipRow(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = LibraryTab.entries,
            key = { tab -> tab.name },
            contentType = { "category_chip" },
        ) { tab ->
            LibraryCategoryChip(
                label = stringResource(tab.labelRes()),
                isSelected = tab == selectedTab,
                onClick = { onSelectTab(tab) },
            )
        }
    }
}

@Composable
private fun LibraryCategoryChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.background
        }
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val border =
        if (isSelected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isSelected) {
                Box(
                    modifier =
                        Modifier.size(ActiveChipDotSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LibraryMainContent(
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    val isShowingEmptyCatalog =
        uiState.isCatalogEmpty() && uiState.selectedTab != LibraryTab.PLAYLISTS

    Box(modifier = modifier) {
        when {
            uiState.isPermissionRequired -> {
                LibraryPermissionState(
                    onGrantPermission = actions.onRequestPermission,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            isShowingEmptyCatalog -> {
                LibraryEmptyState(
                    isScanning = uiState.isScanning,
                    scanError = uiState.scanError,
                    onRequestScan = actions.onRequestScan,
                    onPickFolder = actions.onPickFolder,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                LibraryTabContent(
                    uiState = uiState,
                    actions = actions,
                    sharedTransitionHost = sharedTransitionHost,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun LibraryUiState.isCatalogEmpty(): Boolean =
    totalTrackCount == 0 &&
        albums.isEmpty() &&
        artists.isEmpty() &&
        totalPlaylistCount == 0 &&
        searchQuery.isBlank()

@Composable
private fun LibraryTabContent(
    uiState: LibraryUiState,
    actions: LibraryScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    when (uiState.selectedTab) {
        LibraryTab.ALL -> {
            LibraryOverviewSection(
                uiState = uiState,
                actions = actions,
                sharedTransitionHost = sharedTransitionHost,
                modifier = modifier,
            )
        }

        LibraryTab.PLAYLISTS -> {
            LibraryPlaylistsSection(
                groups = uiState.playlistGroups,
                flatPlaylists = uiState.flatPlaylists,
                totalPlaylistCount = uiState.totalPlaylistCount,
                sortOrder = uiState.playlistSortOrder,
                expandedGenreKeys = uiState.expandedGenreKeys,
                onToggleGenre = actions.onToggleGenreExpanded,
                onPlaylistClick = actions.onPlaylistClick,
                onOpenFilter = actions.onOpenFilterSheet,
                onCreatePlaylist = actions.onOpenCreatePlaylist,
                sharedTransitionHost = sharedTransitionHost,
                modifier = modifier,
            )
        }

        LibraryTab.TRACKS -> {
            LibrarySongsSection(
                uiState = uiState,
                onTrackClick = actions.onTrackClick,
                onTrackMoreClick = actions.onTrackMoreClick,
                onLikedSongsClick = actions.onLikedSongsClick,
                onClearFilter = actions.onClearFilter,
                onOpenFilter = actions.onOpenFilterSheet,
                modifier = modifier,
            )
        }

        LibraryTab.ARTISTS -> {
            LibraryArtistsSection(
                artists = uiState.artists,
                sortOrder = uiState.artistSortOrder,
                onArtistClick = actions.onArtistClick,
                onOpenFilter = actions.onOpenFilterSheet,
                sharedTransitionHost = sharedTransitionHost,
                modifier = modifier,
            )
        }

        LibraryTab.ALBUMS -> {
            LibraryAlbumsSection(
                albums = uiState.albums,
                sortOrder = uiState.albumSortOrder,
                onAlbumClick = actions.onAlbumClick,
                onPlayAlbum = actions.onPlayAlbum,
                onOpenFilter = actions.onOpenFilterSheet,
                sharedTransitionHost = sharedTransitionHost,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun LibraryInlineSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textFieldState = rememberTextFieldState(initialText = query)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val colorScheme = MaterialTheme.colorScheme

    SideEffect {
        if (!isFocused && textFieldState.text.toString() != query) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .drop(1)
            .collect { latest -> latestOnQueryChange(latest) }
    }

    Surface(
        shape = CircleShape,
        color = colorScheme.surface,
        border = BorderStroke(1.25.dp, colorScheme.onSurface.copy(alpha = 0.65f)),
        modifier = modifier.height(46.dp),
    ) {
        LibrarySearchFieldRow(
            textFieldState = textFieldState,
            interactionSource = interactionSource,
            onClear = {
                textFieldState.clearText()
                latestOnQueryChange("")
            },
        )
    }
}

@Composable
private fun LibrarySearchFieldRow(
    textFieldState: TextFieldState,
    interactionSource: MutableInteractionSource,
    onClear: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PixelIcon(
            imageVector = TimbreIcons.Search,
            contentDescription = null,
            tint = colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
        BasicTextField(
            state = textFieldState,
            interactionSource = interactionSource,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
            cursorBrush = SolidColor(colorScheme.primary),
            modifier = Modifier.weight(1f),
            decorator = { inner ->
                LibrarySearchPlaceholderBox(
                    isEmpty = textFieldState.text.isEmpty(),
                    innerTextField = inner,
                )
            },
        )
        if (textFieldState.text.isNotEmpty()) {
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription = stringResource(I18nRes.string.common_cd_clear_search),
                tint = colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.size(18.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onClear,
                        ),
            )
        }
    }
}

@Composable
private fun LibrarySearchPlaceholderBox(
    isEmpty: Boolean,
    innerTextField: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isEmpty) {
            Text(
                text = stringResource(I18nRes.string.library_search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        innerTextField()
    }
}
