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

package dev.lscythe.app.timbre.feature.detail.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotMatrixSkeleton
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonBar
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonWaveScope

private const val HERO_TRACK_SKELETON_COUNT = 6
private const val DEFAULT_TRACK_SKELETON_COUNT = 8
private const val DEFAULT_GRID_SKELETON_COUNT = 6
private const val DEFAULT_CATALOG_LIST_SKELETON_COUNT = 8
private const val TRACK_TITLE_WIDTH_FRACTION = 0.62f
private const val TRACK_SUBTITLE_WIDTH_FRACTION = 0.38f
private const val GRID_TITLE_WIDTH_FRACTION = 0.75f
private const val GRID_SUBTITLE_WIDTH_FRACTION = 0.48f
private const val CATALOG_TITLE_WIDTH_FRACTION = 0.58f
private const val CATALOG_SUBTITLE_WIDTH_FRACTION = 0.35f

private val HeroCornerRadius = 32.dp
private val DetailHeroSkeletonSurface = Color(0xFF0E0E10)
private val DetailHeroSkeletonTile = Color(0xFF1C1C20)
private val DetailHeroSkeletonDot = Color(0x40FFFFFF)
private val HeroArtworkSize = 180.dp
private val HeroArtworkShape = RoundedCornerShape(24.dp)
private val HeroTitleWidth = 180.dp
private val HeroTitleHeight = 20.dp
private val HeroSubtitleWidth = 120.dp
private val HeroSubtitleHeight = 14.dp

private val TrackArtworkSize = 48.dp
private val TrackArtworkShape = RoundedCornerShape(10.dp)
private val CatalogListArtworkSize = 56.dp
private val CatalogListArtworkShape = RoundedCornerShape(12.dp)
private val GridTileShape = RoundedCornerShape(18.dp)
private val TitleBarHeight = 14.dp
private val SubtitleBarHeight = 10.dp
private val HorizontalPadding = 20.dp

@Composable
internal fun MaybeSkeletonWaveScope(
    isActive: Boolean,
    content: @Composable () -> Unit,
) {
    if (isActive) {
        SkeletonWaveScope(content = content)
    } else {
        content()
    }
}

@Composable
internal fun DetailHeroSkeleton(
    heroHeight: Dp,
    modifier: Modifier = Modifier,
    isCircularArtwork: Boolean = false,
) {
    SkeletonWaveScope {
        Column(modifier = modifier.fillMaxSize()) {
            Surface(
                shape =
                    RoundedCornerShape(
                        bottomStart = HeroCornerRadius,
                        bottomEnd = HeroCornerRadius,
                    ),
                color = DetailHeroSkeletonSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .statusBarsPadding()
                            .height(heroHeight)
                            .padding(horizontal = HorizontalPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    DotMatrixSkeleton(
                        modifier = Modifier.size(HeroArtworkSize),
                        shape = if (isCircularArtwork) CircleShape else HeroArtworkShape,
                        isCircular = isCircularArtwork,
                        staggerIndex = 0,
                        containerColor = DetailHeroSkeletonTile,
                        dotColor = DetailHeroSkeletonDot,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    SkeletonBar(
                        modifier = Modifier.width(HeroTitleWidth).height(HeroTitleHeight),
                        staggerIndex = 0,
                        baseColor = DetailHeroSkeletonTile,
                        dotColor = DetailHeroSkeletonDot,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SkeletonBar(
                        modifier = Modifier.width(HeroSubtitleWidth).height(HeroSubtitleHeight),
                        staggerIndex = 1,
                        baseColor = DetailHeroSkeletonTile,
                        dotColor = DetailHeroSkeletonDot,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            repeat(HERO_TRACK_SKELETON_COUNT) { index ->
                DetailTrackSkeletonRow(staggerIndex = index)
            }
        }
    }
}

@Composable
internal fun DetailTrackSkeletonRow(
    staggerIndex: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier.fillMaxWidth().padding(horizontal = HorizontalPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotMatrixSkeleton(
            modifier = Modifier.size(TrackArtworkSize),
            shape = TrackArtworkShape,
            staggerIndex = staggerIndex,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SkeletonBar(
                modifier = Modifier.fillMaxWidth(TRACK_TITLE_WIDTH_FRACTION).height(TitleBarHeight),
                staggerIndex = staggerIndex,
            )
            SkeletonBar(
                modifier =
                    Modifier.fillMaxWidth(TRACK_SUBTITLE_WIDTH_FRACTION).height(SubtitleBarHeight),
                staggerIndex = staggerIndex,
            )
        }
    }
}

internal fun LazyListScope.detailTrackSkeletonItems(count: Int = DEFAULT_TRACK_SKELETON_COUNT) {
    items(
        count = count,
        key = { index -> "detail_track_skeleton_$index" },
        contentType = { "detail_track_skeleton" },
    ) { index ->
        DetailTrackSkeletonRow(staggerIndex = index)
    }
}

internal fun LazyGridScope.detailGridSkeletonItems(
    count: Int = DEFAULT_GRID_SKELETON_COUNT,
    isCircular: Boolean = false,
) {
    items(
        count = count,
        key = { index -> "detail_grid_skeleton_$index" },
        contentType = { "detail_grid_skeleton" },
    ) { index ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DotMatrixSkeleton(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                shape = if (isCircular) CircleShape else GridTileShape,
                isCircular = isCircular,
                staggerIndex = index,
            )
            SkeletonBar(
                modifier = Modifier.fillMaxWidth(GRID_TITLE_WIDTH_FRACTION).height(TitleBarHeight),
                staggerIndex = index,
            )
            SkeletonBar(
                modifier =
                    Modifier.fillMaxWidth(GRID_SUBTITLE_WIDTH_FRACTION).height(SubtitleBarHeight),
                staggerIndex = index,
            )
        }
    }
}

internal fun LazyListScope.detailCatalogListSkeletonItems(
    count: Int = DEFAULT_CATALOG_LIST_SKELETON_COUNT,
    isCircular: Boolean = false,
) {
    items(
        count = count,
        key = { index -> "detail_catalog_list_skeleton_$index" },
        contentType = { "detail_catalog_list_skeleton" },
    ) { index ->
        Row(
            modifier =
                Modifier.fillMaxWidth().padding(horizontal = HorizontalPadding, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DotMatrixSkeleton(
                modifier = Modifier.size(CatalogListArtworkSize),
                shape = if (isCircular) CircleShape else CatalogListArtworkShape,
                isCircular = isCircular,
                staggerIndex = index,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SkeletonBar(
                    modifier =
                        Modifier.fillMaxWidth(CATALOG_TITLE_WIDTH_FRACTION).height(TitleBarHeight),
                    staggerIndex = index,
                )
                SkeletonBar(
                    modifier =
                        Modifier.fillMaxWidth(CATALOG_SUBTITLE_WIDTH_FRACTION)
                            .height(SubtitleBarHeight),
                    staggerIndex = index,
                )
            }
        }
    }
}
