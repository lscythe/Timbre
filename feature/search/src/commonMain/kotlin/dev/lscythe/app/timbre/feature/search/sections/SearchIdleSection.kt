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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_cd_remove_recent
import dev.lscythe.app.timbre.core.i18n.search_recent_clear
import dev.lscythe.app.timbre.core.i18n.search_recent_empty
import dev.lscythe.app.timbre.core.i18n.search_recent_title
import dev.lscythe.app.timbre.core.i18n.search_smarter_hint
import dev.lscythe.app.timbre.core.i18n.search_smarter_mix_prefix
import dev.lscythe.app.timbre.core.i18n.search_smarter_title
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Undo
import dev.lscythe.app.timbre.feature.search.SearchSmartChipUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val SmartChipShape = RoundedCornerShape(12.dp)
private val PillTargetHeight = 48.dp
private val PillHeight = 40.dp
private val SmartChipHeight = 36.dp
private val RecentIconSize = 14.dp
private val RemoveIconSize = 14.dp

@Composable
internal fun SearchIdleContent(
    recentQueries: ImmutableList<String>,
    smartChips: ImmutableList<SearchSmartChipUi>,
    smartMix: String?,
    onRecentQueryClick: (String) -> Unit,
    onRemoveRecentQuery: (String) -> Unit,
    onClearRecentQueries: () -> Unit,
    onSmartChipClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(SearchSectionSpacing),
    ) {
        RecentQueriesSection(
            recentQueries = recentQueries,
            onRecentQueryClick = onRecentQueryClick,
            onRemoveRecentQuery = onRemoveRecentQuery,
            onClearRecentQueries = onClearRecentQueries,
        )
        if (smartChips.isNotEmpty()) {
            SearchSmarterCard(
                smartChips = smartChips,
                smartMix = smartMix,
                onSmartChipClick = onSmartChipClick,
                modifier = rememberRiseIn(1),
            )
        }
    }
}

@Composable
private fun RecentQueriesSection(
    recentQueries: ImmutableList<String>,
    onRecentQueryClick: (String) -> Unit,
    onRemoveRecentQuery: (String) -> Unit,
    onClearRecentQueries: () -> Unit,
) {
    Column(modifier = rememberRiseIn(0), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchMonoSectionLabel(text = stringResource(I18nRes.string.search_recent_title))
            if (recentQueries.isNotEmpty()) {
                SearchTextAction(
                    text = stringResource(I18nRes.string.search_recent_clear),
                    onClick = onClearRecentQueries,
                    decoration = TextDecoration.Underline,
                )
            }
        }
        if (recentQueries.isEmpty()) {
            Text(
                text = stringResource(I18nRes.string.search_recent_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = SearchLabelInset),
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            recentQueries.forEach { query ->
                RecentQueryPill(
                    query = query,
                    onClick = { onRecentQueryClick(query) },
                    onRemove = { onRemoveRecentQuery(query) },
                )
            }
        }
    }
}

@Composable
private fun RecentQueryPill(
    query: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillColor = searchCardSurfaceColor()
    Row(
        modifier =
            Modifier.height(PillTargetHeight).drawBehind {
                val height = PillHeight.toPx()
                drawRoundRect(
                    color = pillColor,
                    topLeft = Offset(0f, (size.height - height) / 2),
                    size = Size(size.width, height),
                    cornerRadius = CornerRadius(height / 2),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier.fillMaxHeight()
                    .clickable(role = Role.Button, onClick = onClick)
                    .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Undo,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(RecentIconSize),
            )
            Text(
                text = query,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier =
                Modifier.size(PillTargetHeight).clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription = stringResource(I18nRes.string.search_cd_remove_recent),
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(RemoveIconSize),
            )
        }
    }
}

@Composable
private fun SearchSmarterCard(
    smartChips: ImmutableList<SearchSmartChipUi>,
    smartMix: String?,
    onSmartChipClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = TimbreShapeTokens.ExtraLarge,
        color = searchHeroSurfaceColor(),
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(I18nRes.string.search_smarter_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 20.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(I18nRes.string.search_smarter_hint),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = SearchDarkSubtleText,
                    maxLines = 1,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                smartChips.forEach { chip ->
                    SmartFilterChip(
                        chip = chip,
                        onClick = { onSmartChipClick(chip.queryToApply) },
                    )
                }
            }
            if (smartMix != null) {
                SmartMixExample(mix = smartMix, onClick = { onSmartChipClick(smartMix) })
            }
        }
    }
}

@Composable
private fun SmartMixExample(mix: String, onClick: () -> Unit) {
    val mixPrefix = stringResource(I18nRes.string.search_smarter_mix_prefix)
    Text(
        text =
            buildAnnotatedString {
                withStyle(SpanStyle(color = SearchDarkSubtleText)) {
                    append(mixPrefix)
                    append(' ')
                }
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Medium)) {
                    append(mix)
                }
            },
        style = MaterialTheme.typography.labelMedium,
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .clickable(role = Role.Button, onClick = onClick),
    )
}

@Composable
private fun SmartFilterChip(
    chip: SearchSmartChipUi,
    onClick: () -> Unit,
) {
    val accent = timbreAccentFill()
    Surface(
        onClick = onClick,
        shape = SmartChipShape,
        color = SearchDarkChipSurface,
        contentColor = Color.White,
    ) {
        Box(
            modifier = Modifier.height(SmartChipHeight).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text =
                    buildAnnotatedString {
                        if (chip.prefix != null) {
                            withStyle(SpanStyle(color = accent)) { append(chip.prefix) }
                            append(' ')
                        }
                        append(chip.value)
                    },
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
