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

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotMatrixSkeleton
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonBar
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonWaveScope
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.feature.library.LibraryChip
import dev.lscythe.app.timbre.feature.library.LibraryLayout

private const val GRID_SKELETON_COUNT = 6
private const val LIST_SKELETON_COUNT = 8
private val GridMinCell = 148.dp
private val ContentHorizontalPadding = 16.dp
private val ContentBottomPadding = 64.dp
private val GridItemShape = RoundedCornerShape(18.dp)
private val ListItemShape = RoundedCornerShape(12.dp)
private val ListArtworkSize = 52.dp
private val TitleBarHeight = 14.dp
private val SubtitleBarHeight = 10.dp

@Composable
internal fun LibrarySkeletonContent(
    layout: LibraryLayout,
    chip: LibraryChip?,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    SkeletonWaveScope {
        if (layout == LibraryLayout.GRID) {
            LibrarySkeletonGrid(chip = chip, topInset = topInset, modifier = modifier)
        } else {
            LibrarySkeletonList(chip = chip, topInset = topInset, modifier = modifier)
        }
    }
}

@Composable
private fun LibrarySkeletonGrid(
    chip: LibraryChip?,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = GridMinCell),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = ContentHorizontalPadding,
                end = ContentHorizontalPadding,
                top = topInset,
                bottom = LocalSnackbarBottomPadding.current + ContentBottomPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        items(
            count = GRID_SKELETON_COUNT,
            key = { index -> "library_skeleton_grid_$index" },
            contentType = { "library_skeleton_grid" },
        ) { index ->
            val isCircular = chip == LibraryChip.ARTISTS || chip == null && index % 2 == 1
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DotMatrixSkeleton(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    shape = if (isCircular) CircleShape else GridItemShape,
                    isCircular = isCircular,
                    staggerIndex = index,
                )
                SkeletonBar(
                    modifier = Modifier.fillMaxWidth(0.75f).height(TitleBarHeight),
                    staggerIndex = index,
                )
                SkeletonBar(
                    modifier = Modifier.fillMaxWidth(0.5f).height(SubtitleBarHeight),
                    staggerIndex = index,
                )
            }
        }
    }
}

@Composable
private fun LibrarySkeletonList(
    chip: LibraryChip?,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val isCircular = chip == LibraryChip.ARTISTS
    LazyColumn(
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                top = topInset,
                bottom = LocalSnackbarBottomPadding.current + ContentBottomPadding,
            ),
    ) {
        items(
            count = LIST_SKELETON_COUNT,
            key = { index -> "library_skeleton_list_$index" },
            contentType = { "library_skeleton_list" },
        ) { index ->
            LibrarySkeletonListRow(isCircular = isCircular, staggerIndex = index)
        }
    }
}

@Composable
private fun LibrarySkeletonListRow(
    isCircular: Boolean,
    staggerIndex: Int,
) {
    Column {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = ContentHorizontalPadding, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DotMatrixSkeleton(
                modifier = Modifier.size(ListArtworkSize),
                shape = if (isCircular) CircleShape else ListItemShape,
                isCircular = isCircular,
                staggerIndex = staggerIndex,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SkeletonBar(
                    modifier = Modifier.fillMaxWidth(0.6f).height(TitleBarHeight),
                    staggerIndex = staggerIndex,
                )
                SkeletonBar(
                    modifier = Modifier.fillMaxWidth(0.38f).height(SubtitleBarHeight),
                    staggerIndex = staggerIndex,
                )
            }
        }
        LibraryRowDivider()
    }
}
