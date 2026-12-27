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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_browse_eyebrow_explore
import dev.lscythe.app.timbre.core.i18n.search_browse_eyebrow_live
import dev.lscythe.app.timbre.core.i18n.search_browse_eyebrow_mood
import dev.lscythe.app.timbre.core.i18n.search_browse_genre_map
import dev.lscythe.app.timbre.core.i18n.search_browse_mood_focus
import dev.lscythe.app.timbre.core.i18n.search_browse_mood_late_night
import dev.lscythe.app.timbre.core.i18n.search_browse_mood_loud
import dev.lscythe.app.timbre.core.i18n.search_browse_mood_sunny
import dev.lscythe.app.timbre.core.i18n.search_browse_radio_by_city
import dev.lscythe.app.timbre.core.i18n.search_browse_title
import dev.lscythe.app.timbre.domain.library.search.SearchMood
import org.jetbrains.compose.resources.stringResource

private const val EYEBROW_ALPHA = 0.75f
private const val GLYPH_ALPHA = 0.9f
private val TileGap = 8.dp
private val MoodTileHeight = 120.dp
private val BannerTileHeight = 96.dp
private val GlyphSize = 84.dp
private val GlyphOverhang = 6.dp
private val SunnyShape = RoundedCornerShape(50.dp, 28.dp, 28.dp, 28.dp)
private val FocusShape = RoundedCornerShape(28.dp, 8.dp, 28.dp, 28.dp)

private val TileInk = Color(0xFF1C1B1F)
private val TileBlush = Color(0xFFFFDBCB)
private val TileStone = Color(0xFFE4E1DA)
private val TileNavy = Color(0xFF14213D)

@Immutable
private data class BrowseTileStyle(
    val container: Color,
    val content: Color,
    val accent: Color,
    val pattern: BrowsePattern,
    val shape: Shape = TimbreShapeTokens.ExtraLarge,
)

@Composable
internal fun SearchBrowseSection(
    onBrowseMoodClick: (SearchMood) -> Unit,
    onGenreMapClick: () -> Unit,
    onRadioByCityClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        SearchMonoSectionLabel(text = stringResource(I18nRes.string.search_browse_title))
        MoodTileRows(onBrowseMoodClick)
        val accent = timbreAccentFill()
        BrowseTileCard(
            eyebrow = stringResource(I18nRes.string.search_browse_eyebrow_explore),
            title = stringResource(I18nRes.string.search_browse_genre_map),
            style = BrowseTileStyle(TileNavy, Color.White, accent, BrowsePattern.SPIRAL),
            onClick = onGenreMapClick,
            modifier = Modifier.fillMaxWidth().height(BannerTileHeight),
        )
        BrowseTileCard(
            eyebrow = stringResource(I18nRes.string.search_browse_eyebrow_live),
            title = stringResource(I18nRes.string.search_browse_radio_by_city),
            style = BrowseTileStyle(TileInk, Color.White, accent, BrowsePattern.RINGS),
            onClick = onRadioByCityClick,
            modifier = Modifier.fillMaxWidth().height(BannerTileHeight),
        )
    }
}

@Composable
private fun MoodTileRows(onBrowseMoodClick: (SearchMood) -> Unit) {
    val eyebrow = stringResource(I18nRes.string.search_browse_eyebrow_mood)
    val accent = timbreAccentFill()
    Column(verticalArrangement = Arrangement.spacedBy(TileGap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
            BrowseTileCard(
                eyebrow = eyebrow,
                title = stringResource(I18nRes.string.search_browse_mood_late_night),
                style = BrowseTileStyle(TileInk, Color.White, accent, BrowsePattern.HALFTONE),
                onClick = { onBrowseMoodClick(SearchMood.LATE_NIGHT) },
                modifier = Modifier.weight(1f).height(MoodTileHeight),
            )
            BrowseTileCard(
                eyebrow = eyebrow,
                title = stringResource(I18nRes.string.search_browse_mood_sunny),
                style =
                    BrowseTileStyle(TileBlush, TileInk, accent, BrowsePattern.BURST, SunnyShape),
                onClick = { onBrowseMoodClick(SearchMood.SUNNY) },
                modifier = Modifier.weight(1f).height(MoodTileHeight),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
            BrowseTileCard(
                eyebrow = eyebrow,
                title = stringResource(I18nRes.string.search_browse_mood_focus),
                style = BrowseTileStyle(TileStone, TileInk, accent, BrowsePattern.GRID, FocusShape),
                onClick = { onBrowseMoodClick(SearchMood.FOCUS) },
                modifier = Modifier.weight(1f).height(MoodTileHeight),
            )
            BrowseTileCard(
                eyebrow = eyebrow,
                title = stringResource(I18nRes.string.search_browse_mood_loud),
                style = BrowseTileStyle(accent, Color.White, TileInk, BrowsePattern.EQUALIZER),
                onClick = { onBrowseMoodClick(SearchMood.LOUD) },
                modifier = Modifier.weight(1f).height(MoodTileHeight),
            )
        }
    }
}

@Composable
private fun BrowseTileCard(
    eyebrow: String,
    title: String,
    style: BrowseTileStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pattern = remember(style.pattern) { buildBrowsePattern(style.pattern) }
    Surface(
        onClick = onClick,
        shape = style.shape,
        color = style.container,
        contentColor = style.content,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GlyphCanvas(
                pattern = pattern,
                dotColor = style.content,
                accentColor = style.accent,
                containerColor = Color.Transparent,
                modifier =
                    Modifier.align(Alignment.TopEnd)
                        .offset(x = GlyphOverhang, y = -GlyphOverhang)
                        .size(GlyphSize)
                        .alpha(GLYPH_ALPHA),
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = eyebrow,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        ),
                    color = style.content.copy(alpha = EYEBROW_ALPHA),
                    maxLines = 1,
                )
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleSmall.copy(
                            fontSize = 22.sp,
                            lineHeight = 22.sp,
                        ),
                    color = style.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
