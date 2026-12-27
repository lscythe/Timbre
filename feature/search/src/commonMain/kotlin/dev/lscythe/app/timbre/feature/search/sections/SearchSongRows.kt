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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.search_section_songs
import dev.lscythe.app.timbre.core.i18n.search_see_all
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.feature.search.SearchScreenActions
import dev.lscythe.app.timbre.feature.search.SearchTrackItemUi
import dev.lscythe.app.timbre.feature.search.SearchUiState
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val SONG_ARTWORK_DECODE_PX = 160
private val SongRowHeight = 64.dp
private val SongArtworkSize = 44.dp
private val SongArtworkShape = RoundedCornerShape(12.dp)
private val SourceBadgeShape = RoundedCornerShape(5.dp)
private val SourceBadgeHeight = 18.dp
private val DurationMinWidth = 32.dp
private val HeartIconSize = 12.dp
internal val SearchRowGap = 2.dp
internal val SearchHeaderGap = 8.dp

internal fun LazyListScope.searchSongsSection(
    uiState: SearchUiState,
    actions: SearchScreenActions,
    order: Int,
) {
    val preview = songsPreview(uiState.tracks, uiState.selectedCategory)
    item(key = "songs_header", contentType = "search_section_header") {
        SearchSectionHeader(
            title = stringResource(I18nRes.string.search_section_songs),
            count = uiState.counts.songs,
            modifier = Modifier.padding(top = SearchSectionSpacing).then(rememberRiseIn(order)),
        ) {
            if (preview.hasMore) {
                SearchTextAction(
                    text = stringResource(I18nRes.string.search_see_all),
                    onClick = { actions.onSelectCategory(SearchCategory.SONGS) },
                )
            }
        }
    }
    itemsIndexed(
        items = preview.rows,
        key = { _, item -> "song:${item.track.id.value}" },
        contentType = { _, _ -> "search_song_row" },
    ) { index, item ->
        SearchGroupedCard(
            index = index,
            total = preview.rows.size,
            modifier = rememberRiseIn(order),
        ) {
            SearchSongRow(
                item = item,
                highlightTerms = uiState.highlightTerms,
                onClick = { actions.onTrackClick(item.track) },
                onLongClick = { actions.onTrackMoreClick(item.track) },
            )
        }
    }
}

@Composable
internal fun SearchSectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SearchHorizontalPadding)
                .padding(bottom = SearchHeaderGap),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchMonoSectionLabel(text = "$title · $count")
        action()
    }
}

@Composable
internal fun SearchGroupedCard(
    index: Int,
    total: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = groupedCardShape(index, total),
        color = searchCardSurfaceColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SearchHorizontalPadding)
                .padding(top = if (index == 0) 0.dp else SearchRowGap),
        content = content,
    )
}

@Composable
private fun SearchSongRow(
    item: SearchTrackItemUi,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = timbreAccentFill()
    val track = item.track

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .combinedClickable(
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .heightIn(min = SongRowHeight)
                .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TimbreArtwork(
            artworkUri = track.artworkUri,
            contentDescription = null,
            decodeSizePx = SONG_ARTWORK_DECODE_PX,
            glyphSeed = track.glyphSeed,
            shapeOverride = SongArtworkShape,
            defaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK),
            modifier = Modifier.size(SongArtworkSize),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text =
                    buildHighlightedText(
                        text = track.title,
                        terms = highlightTerms,
                        highlightBackground = accent,
                        highlightForeground = Color.White,
                    ),
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isPlaying) accent else colorScheme.onSurface,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (track.isFavorite) {
                    PixelIcon(
                        imageVector = TimbreIcons.HeartFilled,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(HeartIconSize),
                    )
                }
                Text(
                    text =
                        buildHighlightedText(
                            text = track.subtitle,
                            terms = highlightTerms,
                            highlightBackground = accent,
                            highlightForeground = Color.White,
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item.sourceBadge?.let { sourceBadge -> SourceBadge(sourceBadge.asString()) }
        Text(
            text = track.formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = DurationMinWidth),
        )
    }
}

@Composable
private fun SourceBadge(label: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = SourceBadgeShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier.height(SourceBadgeHeight).padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
