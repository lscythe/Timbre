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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.loading.TimbrePullToRefreshBox
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.library_fab_new
import dev.lscythe.app.timbre.core.i18n.library_fab_shuffle_all
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.feature.library.components.LibraryChipRow
import dev.lscythe.app.timbre.feature.library.components.LibraryEntriesContent
import dev.lscythe.app.timbre.feature.library.components.LibrarySortRow
import dev.lscythe.app.timbre.feature.library.components.LibraryTopHeader
import dev.lscythe.app.timbre.feature.library.components.labelRes
import dev.lscythe.app.timbre.feature.library.components.rememberLibraryTopBarState
import dev.lscythe.app.timbre.feature.library.sheets.LibraryNewSheet
import dev.lscythe.app.timbre.feature.library.sheets.LibrarySortSheet
import dev.lscythe.app.timbre.feature.library.sheets.LibrarySourceSheet
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

private const val FAB_ENTER_MS = 180
private const val FAB_EXIT_MS = 140
private const val FAB_SCALE = 0.88f
private val ScreenHorizontalPadding = 16.dp
private val ContentTopGap = 4.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    snackbarHostState: SnackbarHostState,
    actions: LibraryScreenActions,
    modifier: Modifier = Modifier,
) {
    var isSearchExpanded by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    var isSearchFocusRequested by remember { mutableStateOf(false) }
    var isSortSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isSourceSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isNewSheetOpen by rememberSaveable { mutableStateOf(false) }
    val isSearchFieldVisible = isSearchExpanded || uiState.searchQuery.isNotEmpty()

    val topBarState = rememberLibraryTopBarState()
    val density = LocalDensity.current
    val topInset = with(density) { topBarState.heightPx.toDp() } + ContentTopGap
    val isScrollable = !uiState.isLoading && uiState.emptyState == null
    DisposableEffect(
        uiState.chip,
        uiState.subChip,
        uiState.sort,
        uiState.selectedSource,
        isScrollable,
    ) {
        topBarState.reveal()
        onDispose {}
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .statusBarsPadding()
                .clipToBounds()
                .then(
                    if (isScrollable) Modifier.nestedScroll(topBarState.connection) else Modifier,
                ),
    ) {
        TimbrePullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = actions.onRefresh,
            indicatorTopPadding = topInset,
            modifier = Modifier.fillMaxSize(),
        ) {
            LibraryEntriesContent(
                uiState = uiState,
                actions = actions,
                topBarState = topBarState,
                topInset = topInset,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .onSizeChanged { size -> topBarState.updateHeight(size.height.toFloat()) }
                    .offset { IntOffset(0, topBarState.offsetPx.roundToInt()) }
                    .background(MaterialTheme.colorScheme.background),
        ) {
            LibraryTopHeader(
                isSearchExpanded = isSearchFieldVisible,
                query = uiState.searchQuery,
                onQueryChange = actions.onSearchQueryChange,
                shouldFocusSearch = isSearchFocusRequested,
                onOpenSearch = {
                    isSearchFocusRequested = true
                    isSearchExpanded = true
                },
                onCloseSearch = {
                    actions.onSearchQueryChange("")
                    isSearchFocusRequested = false
                    isSearchExpanded = false
                },
                onOpenHistory = actions.onOpenHistory,
            )
            LibraryChipRow(
                chip = uiState.chip,
                subChip = uiState.subChip,
                subChips = uiState.subChips,
                onChipSelect = actions.onChipSelected,
                onChipClear = actions.onChipCleared,
                onSubChipSelect = actions.onSubChipSelected,
            )
            if (uiState.hasSortRow) {
                LibrarySortRow(
                    sort = uiState.sort,
                    layout = uiState.layout,
                    hasSourceFilter = uiState.sources.isNotEmpty(),
                    selectedSource = uiState.selectedSource,
                    onOpenSort = { isSortSheetOpen = true },
                    onOpenSources = { isSourceSheetOpen = true },
                    onLayoutSelect = actions.onLayoutSelected,
                )
            }
        }

        LibraryFab(
            kind = uiState.fab,
            onNew = { isNewSheetOpen = true },
            onShuffleAll = actions.onShuffleAll,
            modifier =
                Modifier.align(Alignment.BottomEnd)
                    .padding(
                        end = ScreenHorizontalPadding,
                        bottom = LocalSnackbarBottomPadding.current,
                    ),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }

    if (isSortSheetOpen) {
        LibrarySortSheet(
            eyebrow = uiState.chip?.let { chip -> stringResource(chip.labelRes()).uppercase() },
            options = uiState.sortOptions,
            selected = uiState.sort,
            onSelect = actions.onSortSelected,
            onDismiss = { isSortSheetOpen = false },
        )
    }
    if (isSourceSheetOpen) {
        LibrarySourceSheet(
            sources = uiState.sources,
            selected = uiState.selectedSource,
            onSelect = actions.onSourceSelected,
            onDismiss = { isSourceSheetOpen = false },
        )
    }
    if (isNewSheetOpen) {
        LibraryNewSheet(
            onNewPlaylist = actions.onNewPlaylist,
            onTasteMatch = actions.onTasteMatch,
            onMix = actions.onMix,
            onDismiss = { isNewSheetOpen = false },
        )
    }
}

@Composable
private fun LibraryFab(
    kind: LibraryFabKind,
    onNew: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = kind,
        transitionSpec = {
            val enter =
                fadeIn(tween(FAB_ENTER_MS)) +
                    scaleIn(initialScale = FAB_SCALE, animationSpec = tween(FAB_ENTER_MS))
            val exit =
                fadeOut(tween(FAB_EXIT_MS)) +
                    scaleOut(targetScale = FAB_SCALE, animationSpec = tween(FAB_EXIT_MS))
            enter togetherWith exit
        },
        label = "library_fab",
        modifier = modifier,
    ) { targetKind ->
        when (targetKind) {
            LibraryFabKind.NONE -> Unit
            LibraryFabKind.NEW ->
                LibraryFabButton(
                    label = stringResource(I18nRes.string.library_fab_new),
                    icon = TimbreIcons.Plus,
                    onClick = onNew,
                )
            LibraryFabKind.SHUFFLE_ALL ->
                LibraryFabButton(
                    label = stringResource(I18nRes.string.library_fab_shuffle_all),
                    icon = TimbreIcons.Shuffle,
                    onClick = onShuffleAll,
                )
        }
    }
}

@Composable
private fun LibraryFabButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(onClick = onClick, modifier = modifier) {
        PixelIcon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label)
    }
}
