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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.search_did_you_mean
import dev.lscythe.app.timbre.core.i18n.search_invidious_subtitle
import dev.lscythe.app.timbre.core.i18n.search_invidious_title
import dev.lscythe.app.timbre.core.i18n.search_look_further
import dev.lscythe.app.timbre.core.i18n.search_radio_stations_subtitle
import dev.lscythe.app.timbre.core.i18n.search_radio_stations_title
import dev.lscythe.app.timbre.core.i18n.search_rescan_subtitle
import dev.lscythe.app.timbre.core.i18n.search_rescan_title
import dev.lscythe.app.timbre.core.i18n.search_tip_filters
import dev.lscythe.app.timbre.core.i18n.search_tip_offline
import dev.lscythe.app.timbre.core.i18n.search_tip_spelling
import dev.lscythe.app.timbre.core.i18n.search_tips_title
import dev.lscythe.app.timbre.core.i18n.search_zero_results_meta
import dev.lscythe.app.timbre.core.i18n.search_zero_results_title
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Refresh
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.feature.search.SearchDidYouMeanUi
import dev.lscythe.app.timbre.feature.search.SearchSourceStatusUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val DID_YOU_MEAN_DECODE_PX = 160
private const val LOOK_FURTHER_COUNT = 3
private const val DOT_RADIUS_FRACTION = 0.35f
private const val BACKGROUND_RADIUS_FRACTION = 0.15f
private val GlyphSize = 110.dp
private val ActionBadgeShape = RoundedCornerShape(12.dp)
private val ActionBadgeSize = 36.dp
private val ActionIconSize = 16.dp
private val LookFurtherRowHeight = 60.dp
private val SuggestionArtworkSize = 52.dp
private val SuggestionArtworkShape = RoundedCornerShape(12.dp)
private val TipDotSize = 5.dp
private val RadioBadge = Color(0xFF1C1B1F)
private val RescanBadge = Color(0xFF86837C)
private val MagnifierRows =
    listOf(
        "00111110000",
        "01100011000",
        "11000001100",
        "10001100100",
        "10010010100",
        "10000100100",
        "11000101100",
        "01100011100",
        "00111110110",
        "00000100011",
        "00000000001",
    )
private val MagnifierAccentRows = 3..6
private val MagnifierAccentColumns = 3..6

@Composable
internal fun SearchEmptyContent(
    query: String,
    activeSourceCount: Int,
    offlineSources: ImmutableList<SearchSourceStatusUi>,
    didYouMean: SearchDidYouMeanUi?,
    onDidYouMeanClick: (String) -> Unit,
    onSearchInvidiousClick: () -> Unit,
    onSearchRadioClick: () -> Unit,
    onRescanMusicClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SearchHorizontalPadding)
                .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ZeroResultsHeader(query, activeSourceCount, rememberRiseIn(0))
        if (didYouMean != null) {
            DidYouMeanCard(
                candidate = didYouMean,
                onClick = { onDidYouMeanClick(didYouMean.queryText) },
                modifier = rememberRiseIn(1),
            )
        }
        LookFurtherSection(
            onSearchInvidiousClick = onSearchInvidiousClick,
            onSearchRadioClick = onSearchRadioClick,
            onRescanMusicClick = onRescanMusicClick,
            modifier = rememberRiseIn(2),
        )
        TipsSection(offlineSources, rememberRiseIn(3))
    }
}

@Composable
private fun ZeroResultsHeader(
    query: String,
    activeSourceCount: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DotMatrixMagnifierGlyph(
            dotColor = colorScheme.onSurface,
            accentColor = timbreAccentFill(),
            backgroundDotColor = colorScheme.outlineVariant,
            modifier = Modifier.size(GlyphSize),
        )
        Text(
            text =
                pluralStringResource(
                    I18nRes.plurals.search_zero_results_meta,
                    activeSourceCount,
                    activeSourceCount,
                ),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
            color = timbreAccentFill(),
        )
        Text(
            text = stringResource(I18nRes.string.search_zero_results_title, query),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DidYouMeanCard(
    candidate: SearchDidYouMeanUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = TimbreShapeTokens.Large,
        color = searchCardSurfaceColor(),
        contentColor = colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TimbreArtwork(
                artworkUri = candidate.artworkUri,
                contentDescription = null,
                decodeSizePx = DID_YOU_MEAN_DECODE_PX,
                glyphSeed = candidate.glyphSeed,
                shapeOverride = SuggestionArtworkShape,
                defaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK),
                modifier = Modifier.size(SuggestionArtworkSize),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(I18nRes.string.search_did_you_mean),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        ),
                    color = timbreAccentFill(),
                )
                Text(
                    text = candidate.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = candidate.subtitle.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(text = "→", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun LookFurtherSection(
    onSearchInvidiousClick: () -> Unit,
    onSearchRadioClick: () -> Unit,
    onRescanMusicClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SearchRowGap)) {
        SearchMonoSectionLabel(
            text = stringResource(I18nRes.string.search_look_further),
            modifier = Modifier.padding(bottom = SearchHeaderGap),
        )
        LookFurtherRow(
            icon = TimbreIcons.PlayFilled,
            badgeColor = timbreAccentFill(),
            title = stringResource(I18nRes.string.search_invidious_title),
            subtitle = stringResource(I18nRes.string.search_invidious_subtitle),
            index = 0,
            onClick = onSearchInvidiousClick,
        )
        LookFurtherRow(
            icon = TimbreIcons.Radio,
            badgeColor = RadioBadge,
            title = stringResource(I18nRes.string.search_radio_stations_title),
            subtitle = stringResource(I18nRes.string.search_radio_stations_subtitle),
            index = 1,
            onClick = onSearchRadioClick,
        )
        LookFurtherRow(
            icon = TimbreIcons.Refresh,
            badgeColor = RescanBadge,
            title = stringResource(I18nRes.string.search_rescan_title),
            subtitle = stringResource(I18nRes.string.search_rescan_subtitle),
            index = 2,
            onClick = onRescanMusicClick,
        )
    }
}

@Composable
private fun LookFurtherRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String,
    index: Int,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = groupedCardShape(index, LOOK_FURTHER_COUNT),
        color = searchCardSurfaceColor(),
        contentColor = colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onClick)
                    .heightIn(min = LookFurtherRowHeight)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(ActionBadgeSize).background(badgeColor, ActionBadgeShape),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(ActionIconSize),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(text = "→", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TipsSection(
    offlineSources: ImmutableList<SearchSourceStatusUi>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SearchMonoSectionLabel(text = stringResource(I18nRes.string.search_tips_title))
        offlineSongSources(offlineSources).forEach { source ->
            TipRow(stringResource(I18nRes.string.search_tip_offline, source.label.asString()))
        }
        TipRow(stringResource(I18nRes.string.search_tip_spelling))
        TipRow(stringResource(I18nRes.string.search_tip_filters))
    }
}

@Composable
private fun TipRow(text: String) {
    Row(
        modifier = Modifier.padding(horizontal = SearchLabelInset),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier =
                Modifier.padding(top = 6.dp)
                    .size(TipDotSize)
                    .background(MaterialTheme.colorScheme.outline, CircleShape),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DotMatrixMagnifierGlyph(
    dotColor: Color,
    accentColor: Color,
    backgroundDotColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val step = size.width / MagnifierRows.size
        MagnifierRows.forEachIndexed { y, row ->
            row.forEachIndexed { x, cell ->
                val isOn = cell == '1'
                val color =
                    when {
                        !isOn -> backgroundDotColor
                        y in MagnifierAccentRows && x in MagnifierAccentColumns -> accentColor
                        else -> dotColor
                    }
                drawCircle(
                    color = color,
                    radius = step * if (isOn) DOT_RADIUS_FRACTION else BACKGROUND_RADIUS_FRACTION,
                    center = Offset(x = (x + 0.5f) * step, y = (y + 0.5f) * step),
                )
            }
        }
    }
}
