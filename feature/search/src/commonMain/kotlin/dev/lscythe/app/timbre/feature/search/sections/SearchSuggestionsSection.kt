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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_live_badge
import dev.lscythe.app.timbre.core.i18n.search_see_all_results
import dev.lscythe.app.timbre.core.i18n.search_song_count
import dev.lscythe.app.timbre.core.i18n.search_type_album
import dev.lscythe.app.timbre.core.i18n.search_type_artist
import dev.lscythe.app.timbre.core.i18n.search_type_song
import dev.lscythe.app.timbre.core.i18n.search_type_station
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.feature.search.SearchSuggestionMatchUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SUGGESTION_ARTWORK_DECODE_PX = 128
private val MatchRowHeight = 64.dp
private val MatchArtworkSize = 44.dp
private val MatchArtworkShape = RoundedCornerShape(12.dp)
private val CompletionHeight = 36.dp
private val ChipIconSize = 14.dp
private val RowPadding = SearchHorizontalPadding + SearchLabelInset

@Composable
internal fun SearchSuggestionsContent(
    query: String,
    suggestions: ImmutableList<String>,
    instantMatches: ImmutableList<SearchSuggestionMatchUi>,
    onSuggestionChipClick: (String) -> Unit,
    onInstantMatchClick: (SearchSuggestionMatchUi) -> Unit,
    onSeeAllResultsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (suggestions.isNotEmpty()) {
            SuggestionsChipRow(
                query = query,
                suggestions = suggestions,
                onSuggestionChipClick = onSuggestionChipClick,
            )
        }
        if (instantMatches.isNotEmpty()) {
            InstantMatchesList(
                query = query,
                instantMatches = instantMatches,
                onInstantMatchClick = onInstantMatchClick,
            )
        }
        SeeAllResultsRow(query = query, onClick = onSeeAllResultsClick)
    }
}

@Composable
private fun SuggestionsChipRow(
    query: String,
    suggestions: ImmutableList<String>,
    onSuggestionChipClick: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    LazyRow(
        modifier = rememberRiseIn(0),
        contentPadding = PaddingValues(horizontal = SearchHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(items = suggestions, key = { item -> item }) { suggestion ->
            Surface(
                onClick = { onSuggestionChipClick(suggestion) },
                shape = CircleShape,
                color = colorScheme.surfaceContainerHigh,
                contentColor = colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier.height(CompletionHeight).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PixelIcon(
                        imageVector = TimbreIcons.Search,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(ChipIconSize),
                    )
                    Text(
                        text =
                            buildPrefixBoldText(
                                text = suggestion,
                                query = query,
                                matchColor = colorScheme.onSurface,
                                restColor = colorScheme.onSurfaceVariant,
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun InstantMatchesList(
    query: String,
    instantMatches: ImmutableList<SearchSuggestionMatchUi>,
    onInstantMatchClick: (SearchSuggestionMatchUi) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().then(rememberRiseIn(1))) {
        instantMatches.forEach { match ->
            InstantMatchRow(
                match = match,
                query = query,
                onClick = { onInstantMatchClick(match) },
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = SearchHorizontalPadding),
            )
        }
    }
}

@Composable
private fun SeeAllResultsRow(query: String, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = RowPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "${stringResource(I18nRes.string.search_see_all_results, query.trim())}  →",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class MatchRowContent(
    val title: String,
    val typeLabel: String,
    val detail: String,
    val artworkUri: String?,
    val glyphSeed: String,
    val kind: ArtworkKind,
)

@Composable
private fun matchRowContent(match: SearchSuggestionMatchUi): MatchRowContent =
    when (match) {
        is SearchSuggestionMatchUi.Track ->
            MatchRowContent(
                title = match.track.title,
                typeLabel = stringResource(I18nRes.string.search_type_song),
                detail = match.track.artistDisplayName,
                artworkUri = match.track.artworkUri,
                glyphSeed = match.track.glyphSeed,
                kind = ArtworkKind.TRACK,
            )
        is SearchSuggestionMatchUi.Artist ->
            MatchRowContent(
                title = match.artist.name,
                typeLabel = stringResource(I18nRes.string.search_type_artist),
                detail =
                    pluralStringResource(
                            I18nRes.plurals.search_song_count,
                            match.artist.trackCount,
                            match.artist.trackCount,
                        )
                        .lowercase(),
                artworkUri = match.artist.artworkUri,
                glyphSeed = match.artist.name,
                kind = ArtworkKind.ARTIST,
            )
        is SearchSuggestionMatchUi.Album ->
            MatchRowContent(
                title = match.album.title,
                typeLabel = stringResource(I18nRes.string.search_type_album),
                detail = match.album.artistName,
                artworkUri = match.album.artworkUri,
                glyphSeed = match.album.title,
                kind = ArtworkKind.ALBUM,
            )
        is SearchSuggestionMatchUi.Station ->
            MatchRowContent(
                title = match.station.name,
                typeLabel = stringResource(I18nRes.string.search_type_station),
                detail = match.station.detail,
                artworkUri = match.station.artworkUrl,
                glyphSeed = match.station.name,
                kind = ArtworkKind.TRACK,
            )
    }

@Composable
private fun matchArtworkShape(match: SearchSuggestionMatchUi): Shape =
    when (match) {
        is SearchSuggestionMatchUi.Artist ->
            rememberExpressiveShape(seed = match.artist.name, role = ExpressiveShapeRole.ARTIST)
        is SearchSuggestionMatchUi.Station -> CircleShape
        is SearchSuggestionMatchUi.Track,
        is SearchSuggestionMatchUi.Album -> MatchArtworkShape
    }

@Composable
private fun InstantMatchRow(
    match: SearchSuggestionMatchUi,
    query: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val content = matchRowContent(match)
    val isStation = match is SearchSuggestionMatchUi.Station

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = MatchRowHeight)
                .padding(horizontal = RowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TimbreArtwork(
            artworkUri = content.artworkUri,
            contentDescription = null,
            decodeSizePx = SUGGESTION_ARTWORK_DECODE_PX,
            glyphSeed = content.glyphSeed,
            shapeOverride = matchArtworkShape(match),
            containerColorOverride = if (isStation) SearchDarkCardSurface else null,
            glyphPaletteOverride =
                if (isStation) GlyphPalette(Color.White, timbreAccentFill()) else null,
            defaults = rememberTimbreArtworkDefaults(content.kind),
            modifier = Modifier.size(MatchArtworkSize),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text =
                    buildPrefixBoldText(
                        text = content.title,
                        query = query,
                        matchColor = colorScheme.onSurface,
                        restColor = colorScheme.onSurfaceVariant,
                    ),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    listOf(content.typeLabel, content.detail)
                        .filter(String::isNotBlank)
                        .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isStation) {
            Text(
                text = "● ${stringResource(I18nRes.string.search_live_badge)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = timbreAccentFill(),
                maxLines = 1,
            )
        }
    }
}
