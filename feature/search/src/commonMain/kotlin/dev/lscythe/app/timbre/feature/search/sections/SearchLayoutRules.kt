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

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.domain.radio.RadioSourceId
import dev.lscythe.app.timbre.feature.search.SearchSourceStatusUi
import dev.lscythe.app.timbre.feature.search.SearchTrackItemUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MAX_ALL_CHIP_SONGS = 4
private const val RISE_STAGGER_MS = 60
private const val MAX_STAGGERED_SECTIONS = 6
private val OuterRadius = 20.dp
private val InnerRadius = 6.dp
private val AlbumCoverShapes: List<Shape> =
    listOf(
        RoundedCornerShape(24.dp),
        CircleShape,
        RoundedCornerShape(24.dp, 24.dp, 8.dp, 8.dp),
    )

internal fun groupedCardShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) OuterRadius else InnerRadius
    val bottom = if (index == count - 1) OuterRadius else InnerRadius
    return RoundedCornerShape(top, top, bottom, bottom)
}

internal data class SongsPreview(
    val rows: ImmutableList<SearchTrackItemUi>,
    val hasMore: Boolean,
)

internal fun songsPreview(
    tracks: ImmutableList<SearchTrackItemUi>,
    category: SearchCategory,
): SongsPreview {
    val isCapped = category == SearchCategory.ALL && tracks.size > MAX_ALL_CHIP_SONGS
    val rows = if (isCapped) tracks.take(MAX_ALL_CHIP_SONGS).toImmutableList() else tracks
    return SongsPreview(rows = rows, hasMore = isCapped)
}

internal fun isOnlyRadioOffline(offlineSources: List<SearchSourceStatusUi>): Boolean =
    offlineSources.singleOrNull()?.sourceId == RadioSourceId

internal fun offlineSongSources(
    offlineSources: List<SearchSourceStatusUi>,
): List<SearchSourceStatusUi> = offlineSources.filter { source -> source.sourceId != RadioSourceId }

internal enum class SourceProgress {
    SEARCHING,
    DONE,
    OFFLINE,
}

internal fun sourceProgress(status: SearchSourceStatusUi): SourceProgress =
    when {
        status.isOffline -> SourceProgress.OFFLINE
        status.isCompleted -> SourceProgress.DONE
        else -> SourceProgress.SEARCHING
    }

internal fun albumCoverShape(index: Int): Shape = AlbumCoverShapes[index % AlbumCoverShapes.size]

internal fun riseDelayMillis(order: Int): Int =
    order.coerceAtMost(MAX_STAGGERED_SECTIONS) * RISE_STAGGER_MS
