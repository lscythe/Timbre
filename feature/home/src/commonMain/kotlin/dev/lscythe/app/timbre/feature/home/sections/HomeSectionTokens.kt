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

package dev.lscythe.app.timbre.feature.home.sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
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

internal val HomeHorizontalPadding = TimbreSpacing.Medium
internal val HomeSectionSpacing = 28.dp
internal val HomeCrimsonAccent = Color(0xFFC81A22)
internal val HomeCrimsonLeadingBox = Color(0xFFB0141C)
internal val HomeDarkCardSurface = Color(0xFF171719)
internal val HomeDarkElevatedCardSurface = Color(0xFF1D1D20)
internal val HomeDarkTileSurface = Color(0xFF1A1A1D)
internal val HomeDarkSubtleText = Color(0xFFA09E9A)

private val HomeInvertedLightPillBg = Color(0xFF171719)
private val HomeInvertedDarkPillBg = Color(0xFFF5F5F5)
private val HomeInvertedDarkPillContent = Color(0xFF121212)
private val UnderlinedActionRippleShape = RoundedCornerShape(8.dp)

@Composable
@ReadOnlyComposable
internal fun homeCardSurfaceColor(): Color =
    if (LocalTimbreDarkTheme.current) HomeDarkTileSurface else Color.White

@Composable
@ReadOnlyComposable
internal fun homeHeroDarkSurfaceColor(): Color =
    if (LocalTimbreDarkTheme.current) HomeDarkElevatedCardSurface else HomeDarkCardSurface

@Composable
@ReadOnlyComposable
internal fun homeInvertedPillContainerColor(): Color =
    if (LocalTimbreDarkTheme.current) HomeInvertedDarkPillBg else HomeInvertedLightPillBg

@Composable
@ReadOnlyComposable
internal fun homeInvertedPillContentColor(): Color =
    if (LocalTimbreDarkTheme.current) HomeInvertedDarkPillContent else Color.White

/**
 * Shared section header pairing a bold Roboto Flex title, optional uppercase Space Mono subtitle,
 * and an optional trailing slot (action link, status label, or pill button).
 *
 * Callers in full-bleed containers should supply horizontal padding via [modifier].
 */
@Composable
internal fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style =
                    MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

/**
 * Underlined uppercase Space Mono action button (e.g. `SEE ALL`, `OPEN MAP`) with bounded ripple.
 */
@Composable
internal fun HomeUnderlinedAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style =
            MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                textDecoration = TextDecoration.Underline,
            ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .clip(UnderlinedActionRippleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 6.dp),
    )
}
