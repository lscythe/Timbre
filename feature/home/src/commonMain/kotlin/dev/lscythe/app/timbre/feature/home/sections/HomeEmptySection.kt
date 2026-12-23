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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphFamily
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.home_empty_open_library
import dev.lscythe.app.timbre.core.i18n.home_empty_open_settings
import dev.lscythe.app.timbre.core.i18n.home_empty_subtitle
import dev.lscythe.app.timbre.core.i18n.home_empty_title
import org.jetbrains.compose.resources.stringResource

private const val EMPTY_STATE_GLYPH_SEED = "timbre_home_quiet"
private val EmptyCardCorner = 28.dp
private val EmptyCardPadding = 24.dp
private val EmptyGlyphSize = 56.dp

/** Monochrome onboarding card displayed when the catalog has no tracks yet. */
@Composable
internal fun HomeEmptySection(
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val glyph = remember {
        NameGlyphGenerator.generate(
            seed = EMPTY_STATE_GLYPH_SEED,
            family = GlyphFamily.CONCENTRIC_RINGS,
        )
    }

    Surface(
        shape = RoundedCornerShape(EmptyCardCorner),
        color = homeCardSurfaceColor(),
        contentColor = colorScheme.onSurface,
        modifier = modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EmptyCardPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GlyphCanvas(
                pattern = glyph,
                dotColor = colorScheme.onSurface,
                accentColor = colorScheme.primary,
                containerColor = colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(EmptyGlyphSize).clip(CircleShape),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(I18nRes.string.home_empty_title),
                    style =
                        MaterialTheme.typography.displaySmall.copy(
                            letterSpacing = 0.8.sp,
                        ),
                    color = colorScheme.onSurface,
                )
                Text(
                    text = stringResource(I18nRes.string.home_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            HomeEmptyActionsRow(
                onOpenLibrary = onOpenLibrary,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
private fun HomeEmptyActionsRow(
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onOpenLibrary,
            shape = CircleShape,
            color = timbreAccentFill(),
            contentColor = Color.White,
        ) {
            Text(
                text = stringResource(I18nRes.string.home_empty_open_library),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        Surface(
            onClick = onOpenSettings,
            shape = CircleShape,
            color = Color.Transparent,
            contentColor = colorScheme.onSurface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Text(
                text = stringResource(I18nRes.string.home_empty_open_settings),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
    }
}
