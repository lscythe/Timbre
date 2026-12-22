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

package dev.lscythe.app.timbre.feature.home.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotMatrixSkeleton
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonBar
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonWaveScope

private const val SPEED_DIAL_ROWS = 2
private const val SPEED_DIAL_COLUMNS = 2
private const val FEATURED_CARD_COUNT = 3
private const val ALBUM_SKELETON_ROWS = 2
private const val ALBUM_SKELETON_COLUMNS = 2

private val SpeedDialTileHeight = 64.dp
private val SpeedDialTileShape = RoundedCornerShape(18.dp)
private val SpeedDialGap = 10.dp
private val SpeedDialTitleWidth = 72.dp
private val SpeedDialSubtitleWidth = 48.dp

private val FeaturedCardSize = 156.dp
private val FeaturedCardShape = RoundedCornerShape(24.dp)
private val FeaturedCardGap = 14.dp
private val FeaturedCaptionWidth = 116.dp

private val AlbumCardShape = RoundedCornerShape(22.dp)
private val AlbumColumnGap = 14.dp
private val AlbumRowGap = 18.dp

private val HeaderBarHeight = 20.dp
private val TitleBarHeight = 12.dp
private val SubtitleBarHeight = 10.dp
private val FeaturedHeaderWidth = 140.dp
private val AlbumsHeaderWidth = 120.dp
private val SectionGap = 14.dp

@Composable
internal fun HomeSkeletonSection(modifier: Modifier = Modifier) {
    SkeletonWaveScope {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(HomeSectionSpacing),
        ) {
            HomeSpeedDialSkeleton()
            HomeFeaturedShelfSkeleton()
            HomeAlbumsGridSkeleton()
        }
    }
}

@Composable
private fun HomeSpeedDialSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(SpeedDialGap),
    ) {
        repeat(SPEED_DIAL_ROWS) { rowIndex ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpeedDialGap),
            ) {
                repeat(SPEED_DIAL_COLUMNS) { colIndex ->
                    val staggerIndex = rowIndex * SPEED_DIAL_COLUMNS + colIndex
                    HomeSpeedDialTileSkeleton(
                        staggerIndex = staggerIndex,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSpeedDialTileSkeleton(
    staggerIndex: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .height(SpeedDialTileHeight)
                .clip(SpeedDialTileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotMatrixSkeleton(
            modifier = Modifier.size(SpeedDialTileHeight),
            shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
            staggerIndex = staggerIndex,
        )
        Column(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SkeletonBar(
                modifier = Modifier.width(SpeedDialTitleWidth).height(TitleBarHeight),
                staggerIndex = staggerIndex,
            )
            SkeletonBar(
                modifier = Modifier.width(SpeedDialSubtitleWidth).height(SubtitleBarHeight),
                staggerIndex = staggerIndex,
            )
        }
    }
}

@Composable
private fun HomeFeaturedShelfSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        SkeletonBar(
            modifier =
                Modifier.padding(horizontal = HomeHorizontalPadding)
                    .width(FeaturedHeaderWidth)
                    .height(HeaderBarHeight),
            staggerIndex = 0,
        )
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState(), enabled = false)
                    .padding(start = HomeHorizontalPadding, end = HomeHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(FeaturedCardGap),
        ) {
            repeat(FEATURED_CARD_COUNT) { index ->
                val isCircular = index % 2 == 1
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DotMatrixSkeleton(
                        modifier = Modifier.size(FeaturedCardSize),
                        shape = if (isCircular) CircleShape else FeaturedCardShape,
                        isCircular = isCircular,
                        staggerIndex = index,
                    )
                    SkeletonBar(
                        modifier = Modifier.width(FeaturedCaptionWidth).height(14.dp),
                        staggerIndex = index,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeAlbumsGridSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        SkeletonBar(
            modifier = Modifier.width(AlbumsHeaderWidth).height(HeaderBarHeight),
            staggerIndex = 0,
        )
        Column(verticalArrangement = Arrangement.spacedBy(AlbumRowGap)) {
            repeat(ALBUM_SKELETON_ROWS) { rowIndex ->
                HomeAlbumSkeletonRow(rowIndex = rowIndex)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HomeAlbumSkeletonRow(rowIndex: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AlbumColumnGap),
    ) {
        repeat(ALBUM_SKELETON_COLUMNS) { colIndex ->
            HomeAlbumSkeletonCard(
                staggerIndex = rowIndex * ALBUM_SKELETON_COLUMNS + colIndex,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HomeAlbumSkeletonCard(
    staggerIndex: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DotMatrixSkeleton(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            shape = AlbumCardShape,
            staggerIndex = staggerIndex,
        )
        SkeletonBar(
            modifier = Modifier.fillMaxWidth(0.75f).height(TitleBarHeight),
            staggerIndex = staggerIndex,
        )
        SkeletonBar(
            modifier = Modifier.fillMaxWidth(0.5f).height(SubtitleBarHeight),
            staggerIndex = staggerIndex,
        )
    }
}
