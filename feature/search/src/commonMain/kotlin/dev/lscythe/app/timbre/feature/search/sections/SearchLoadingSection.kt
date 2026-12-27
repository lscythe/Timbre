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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotMatrixSkeleton
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonBar
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonWaveScope
import dev.lscythe.app.timbre.core.designsystem.component.loading.TimbreLoadingDots
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.search_source_status_offline
import dev.lscythe.app.timbre.feature.search.SearchSourceStatusUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROW_COUNT = 5
private const val SEARCHING_DOT_ALPHA = 0.6f
private val HeroSkeletonHeight = 104.dp
private val RowArtworkShape = RoundedCornerShape(12.dp)
private val RowArtworkSize = 44.dp
private val StatusPillHeight = 30.dp
private val StatusDotSize = 6.dp

@Composable
internal fun SearchLoadingContent(
    sourceStatuses: ImmutableList<SearchSourceStatusUi>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            TimbreLoadingDots(color = timbreAccentFill())
        }

        if (sourceStatuses.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                sourceStatuses.forEach { status -> SourceStatusPill(status = status) }
            }
        }

        SkeletonWaveScope {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DotMatrixSkeleton(
                    shape = TimbreShapeTokens.ExtraLarge,
                    staggerIndex = 0,
                    modifier = Modifier.fillMaxWidth().height(HeroSkeletonHeight),
                )
                repeat(SKELETON_ROW_COUNT) { index ->
                    SearchSkeletonRow(index = index)
                }
            }
        }
    }
}

@Composable
private fun SourceStatusPill(status: SearchSourceStatusUi) {
    val colorScheme = MaterialTheme.colorScheme
    val progress = sourceProgress(status)
    val isDone = progress == SourceProgress.DONE
    val dotColor =
        when (progress) {
            SourceProgress.OFFLINE -> timbreAccentFill()
            SourceProgress.DONE -> SearchOnlineGreen
            SourceProgress.SEARCHING ->
                colorScheme.onSurfaceVariant.copy(alpha = SEARCHING_DOT_ALPHA)
        }
    val suffix =
        when (progress) {
            SourceProgress.OFFLINE -> stringResource(I18nRes.string.search_source_status_offline)
            SourceProgress.DONE -> "✓"
            SourceProgress.SEARCHING -> "…"
        }

    Surface(
        shape = CircleShape,
        color = if (isDone) searchCardSurfaceColor() else colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.height(StatusPillHeight).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(StatusDotSize).clip(CircleShape).background(dotColor))
            Text(
                text = "${status.label.asString().uppercase()} $suffix",
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                    ),
                color = if (isDone) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SearchSkeletonRow(index: Int) {
    val titleFraction = if (index % 2 == 0) 0.7f else 0.55f
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DotMatrixSkeleton(
            shape = RowArtworkShape,
            staggerIndex = index,
            modifier = Modifier.size(RowArtworkSize),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkeletonBar(
                staggerIndex = index,
                modifier = Modifier.fillMaxWidth(titleFraction).height(10.dp),
            )
            SkeletonBar(
                staggerIndex = index,
                modifier = Modifier.fillMaxWidth(0.4f).height(8.dp),
            )
        }
    }
}
