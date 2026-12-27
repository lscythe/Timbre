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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_live_badge
import dev.lscythe.app.timbre.core.i18n.search_section_live_radio
import dev.lscythe.app.timbre.feature.search.SearchScreenActions
import dev.lscythe.app.timbre.feature.search.SearchStationUi
import dev.lscythe.app.timbre.feature.search.SearchUiState
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val StationRowHeight = 60.dp

internal fun LazyListScope.searchStationsSection(
    uiState: SearchUiState,
    actions: SearchScreenActions,
    order: Int,
) {
    item(key = "stations_header", contentType = "search_section_header") {
        SearchSectionHeader(
            title = stringResource(I18nRes.string.search_section_live_radio),
            count = uiState.stations.size,
            modifier = Modifier.padding(top = SearchSectionSpacing).then(rememberRiseIn(order)),
        )
    }
    itemsIndexed(
        items = uiState.stations,
        key = { _, station -> "station:${station.id}" },
        contentType = { _, _ -> "search_station_row" },
    ) { index, station ->
        SearchStationRow(
            station = station,
            highlightTerms = uiState.highlightTerms,
            onClick = { actions.onStationClick(station) },
            modifier =
                rememberRiseIn(order)
                    .padding(horizontal = SearchHorizontalPadding)
                    .padding(top = if (index == 0) 0.dp else SearchRowGap),
            position = index to uiState.stations.size,
        )
    }
}

@Composable
private fun SearchStationRow(
    station: SearchStationUi,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
    position: Pair<Int, Int>,
    modifier: Modifier = Modifier,
) {
    val accent = timbreAccentFill()
    val (index, total) = position
    Surface(
        selected = station.isPlaying,
        onClick = onClick,
        shape = groupedCardShape(index, total),
        color = searchHeroSurfaceColor(),
        contentColor = Color.White,
        border = if (station.isPlaying) BorderStroke(2.dp, accent) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = StationRowHeight).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SearchBlinkingDot()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text =
                        buildHighlightedText(
                            text = station.name,
                            terms = highlightTerms,
                            highlightBackground = accent,
                            highlightForeground = Color.White,
                        ),
                    style =
                        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (station.isPlaying) accent else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = station.detail.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = SearchDarkSubtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(I18nRes.string.search_live_badge),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (station.isPlaying) accent else SearchDarkSubtleText,
                maxLines = 1,
            )
        }
    }
}
