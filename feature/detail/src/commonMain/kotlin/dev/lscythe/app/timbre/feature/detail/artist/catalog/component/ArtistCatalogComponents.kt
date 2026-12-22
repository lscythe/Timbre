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

package dev.lscythe.app.timbre.feature.detail.artist.catalog.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.common_action_back
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogTopBarTitle
import org.jetbrains.compose.resources.stringResource

private const val CATALOG_ARTIST_AVATAR_DECODE_PX = 192
private val TopBarButtonSize = 42.dp
private val ArtistBannerAvatarSize = 64.dp

@Composable
internal fun ArtistCatalogTopBar(
    title: String,
    artistName: String,
    onNavigateBack: () -> Unit,
    trailingContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            onClick = onNavigateBack,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(TopBarButtonSize),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PixelIcon(
                    imageVector = TimbreIcons.ChevronLeft,
                    contentDescription = stringResource(I18nRes.string.common_action_back),
                    modifier = Modifier.size(22.dp).offset(x = (-1).dp),
                )
            }
        }
        CatalogTopBarTitle(
            title = title,
            subtitle = artistName,
            modifier = Modifier.weight(1f),
        )
        trailingContent()
    }
}

@Composable
internal fun ArtistCatalogIdentityBanner(
    eyebrow: String,
    artistName: String,
    artworkUri: String?,
    metaLine: UiText,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
) {
    val isDark = LocalTimbreDarkTheme.current
    val shape = rememberExpressiveShape(seed = artistName, role = ExpressiveShapeRole.ARTIST)
    val tileColors =
        remember(artistName, isDark) {
            expressiveGlyphTileColorsFor(seed = artistName, isDarkTheme = isDark)
        }
    val resolvedMetaLine = metaLine.asString()

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TimbreArtwork(
            artworkUri = artworkUri,
            contentDescription = artistName,
            decodeSizePx = CATALOG_ARTIST_AVATAR_DECODE_PX,
            glyphSeed = artistName,
            shapeOverride = shape,
            containerColorOverride = tileColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(dotColor = tileColors.dotColor, accentColor = tileColors.accentColor),
            modifier = Modifier.size(ArtistBannerAvatarSize),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = artistName.uppercase(),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (resolvedMetaLine.isNotEmpty()) {
                Text(
                    text = resolvedMetaLine,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
