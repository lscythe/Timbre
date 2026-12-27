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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing

internal val SearchHorizontalPadding = TimbreSpacing.Medium
internal val SearchSectionSpacing = 22.dp
internal val SearchLabelInset = 4.dp
internal val SearchDarkCardSurface = Color(0xFF171719)
internal val SearchDarkElevatedSurface = Color(0xFF1D1D20)
internal val SearchDarkChipSurface = Color(0xFF28282C)
internal val SearchDarkSubtleText = Color(0xFFA09E9A)
internal val SearchOnlineGreen = Color(0xFF2EAD5B)
internal val SearchDarkInk = Color(0xFF171719)
private val SearchInvertedDarkBg = Color(0xFFF5F5F5)
private val SearchInvertedDarkContent = Color(0xFF121212)
private val UnderlinedActionShape = RoundedCornerShape(8.dp)

@Composable
@ReadOnlyComposable
internal fun searchCardSurfaceColor(): Color =
    if (LocalTimbreDarkTheme.current) SearchDarkElevatedSurface else Color.White

@Composable
@ReadOnlyComposable
internal fun searchHeroSurfaceColor(): Color =
    if (LocalTimbreDarkTheme.current) SearchDarkElevatedSurface else SearchDarkCardSurface

@Composable
@ReadOnlyComposable
internal fun searchInvertedPillBg(): Color =
    if (LocalTimbreDarkTheme.current) SearchInvertedDarkBg else SearchDarkInk

@Composable
@ReadOnlyComposable
internal fun searchInvertedPillContent(): Color =
    if (LocalTimbreDarkTheme.current) SearchInvertedDarkContent else Color.White

@Composable
internal fun SearchMonoSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style =
            MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = SearchLabelInset),
    )
}

@Composable
internal fun SearchTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    decoration: TextDecoration = TextDecoration.None,
) {
    Text(
        text = text,
        style =
            MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                textDecoration = decoration,
            ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .clip(UnderlinedActionShape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = SearchLabelInset, vertical = SearchLabelInset),
    )
}
