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

package dev.lscythe.app.timbre.feature.settings.sources

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotProgressIndicator
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.resources.icons.Cloud
import dev.lscythe.app.timbre.core.resources.icons.Jellyfin
import dev.lscythe.app.timbre.core.resources.icons.OpenSubsonic
import dev.lscythe.app.timbre.core.resources.icons.Plex
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Track
import dev.lscythe.app.timbre.core.resources.icons.WarningDiamond
import org.jetbrains.compose.resources.stringResource

private val GroupOuterRadius = 24.dp
private val GroupInnerRadius = 6.dp
private val StatusDotSize = 7.dp
private val LeadingIconSize = 20.dp
internal val WarningIconSize = 16.dp
private val BadgeHeight = 20.dp
private const val GLYPH_ICON_FRACTION = 0.5f

private val OkTone = Color(0xFF2E9E5B)
private val WarningTone = Color(0xFFC77700)
private val SyncingTone = Color(0xFF2F6FDB)

private data class GlyphColors(val container: Color, val content: Color)

private val OpenSubsonicGlyph = GlyphColors(Color(0xFF2F6FDB), Color.White)
private val JellyfinGlyph = GlyphColors(Color(0xFF6B4FBB), Color.White)
private val PlexGlyph = GlyphColors(Color(0xFF5E5C57), Color.White)
private val LocalFilesGlyph = GlyphColors(Color(0xFFE4E1DA), Color(0xFF1C1B1F))
private val ServiceConfigGlyph = GlyphColors(Color(0xFF2E8B7A), Color.White)

private fun SourceMark.glyphColors(): GlyphColors =
    when (this) {
        SourceMark.OPENSUBSONIC -> OpenSubsonicGlyph
        SourceMark.JELLYFIN -> JellyfinGlyph
        SourceMark.PLEX -> PlexGlyph
        SourceMark.LOCAL_FILES -> LocalFilesGlyph
        SourceMark.SERVICE_CONFIG -> ServiceConfigGlyph
    }

internal val SourceMark.icon: ImageVector
    get() =
        when (this) {
            SourceMark.OPENSUBSONIC -> TimbreIcons.OpenSubsonic
            SourceMark.JELLYFIN -> TimbreIcons.Jellyfin
            SourceMark.PLEX -> TimbreIcons.Plex
            SourceMark.LOCAL_FILES -> TimbreIcons.Track
            SourceMark.SERVICE_CONFIG -> TimbreIcons.Cloud
        }

internal val SourceStatusTone.icon: ImageVector?
    get() = if (this == SourceStatusTone.WARNING) TimbreIcons.WarningDiamond else null

internal fun groupedShape(index: Int, count: Int): Shape =
    when {
        count <= 1 -> RoundedCornerShape(GroupOuterRadius)
        index == 0 ->
            RoundedCornerShape(
                topStart = GroupOuterRadius,
                topEnd = GroupOuterRadius,
                bottomStart = GroupInnerRadius,
                bottomEnd = GroupInnerRadius,
            )
        index == count - 1 ->
            RoundedCornerShape(
                topStart = GroupInnerRadius,
                topEnd = GroupInnerRadius,
                bottomStart = GroupOuterRadius,
                bottomEnd = GroupOuterRadius,
            )
        else -> RoundedCornerShape(GroupInnerRadius)
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SourceGlyph(
    mark: SourceMark,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = mark.glyphColors()
    Box(
        modifier =
            modifier
                .size(size)
                .background(colors.container, MaterialShapes.Cookie12Sided.toShape()),
        contentAlignment = Alignment.Center,
    ) {
        PixelIcon(
            imageVector = mark.icon,
            contentDescription = null,
            tint = colors.content,
            modifier = Modifier.size(size * GLYPH_ICON_FRACTION),
        )
    }
}

@Composable
internal fun TrustBadge(
    trust: SourceTrust,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val (container, content, border) =
        when (trust) {
            SourceTrust.BUILT_IN ->
                Triple(colorScheme.surfaceContainerHigh, colorScheme.onSurface, null)
            SourceTrust.OFFICIAL ->
                Triple(colorScheme.inverseSurface, colorScheme.inverseOnSurface, null)
            SourceTrust.UNOFFICIAL ->
                Triple(
                    Color.Transparent,
                    colorScheme.onSurface,
                    BorderStroke(1.5.dp, colorScheme.outline),
                )
        }
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = container,
        contentColor = content,
        border = border,
        modifier = modifier.height(BadgeHeight),
    ) {
        Box(modifier = Modifier.padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(trust.labelRes),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun SourceTitleBlock(
    name: String,
    trust: SourceTrust,
    kindLabel: String,
    modifier: Modifier = Modifier,
    status: SourceStatus? = null,
    footnote: String? = null,
    isLarge: Boolean = false,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val typography = MaterialTheme.typography
        val nameStyle = if (isLarge) typography.titleLarge else typography.titleMedium
        Text(
            text = name,
            style = nameStyle.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (isLarge) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
        TrustKindLine(trust = trust, kindLabel = kindLabel)
        status?.let { SourceStatusLine(status = it) }
        footnote?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrustKindLine(trust: SourceTrust, kindLabel: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TrustBadge(trust = trust)
        Text(
            text = kindLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SourceStatusLine(
    status: SourceStatus,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val colorScheme = MaterialTheme.colorScheme
    val dot =
        when (status.tone) {
            SourceStatusTone.OK -> OkTone
            SourceStatusTone.SYNCING -> SyncingTone
            SourceStatusTone.WARNING -> WarningTone
            SourceStatusTone.PAUSED,
            SourceStatusTone.NEUTRAL -> colorScheme.outline
        }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatusMark(icon = status.tone.icon, color = dot)
        Text(
            text = status.text.asString(),
            style = MaterialTheme.typography.labelSmall,
            color =
                if (status.tone == SourceStatusTone.WARNING) dot else colorScheme.onSurfaceVariant,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusMark(icon: ImageVector?, color: Color) {
    if (icon == null) {
        Box(modifier = Modifier.size(StatusDotSize).clip(CircleShape).background(color))
    } else {
        PixelIcon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(WarningIconSize),
        )
    }
}

@Composable
internal fun SourcesLeadingIcon(icon: ImageVector, modifier: Modifier = Modifier) {
    PixelIcon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(LeadingIconSize),
    )
}

@Composable
internal fun SourcesSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style =
            MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 8.dp),
    )
}

@Composable
internal fun SourcesBodyNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 8.dp),
    )
}

@Composable
internal fun SourcesSettingRow(
    title: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    isSubtitleMonospace: Boolean = false,
    isLoading: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colorScheme = MaterialTheme.colorScheme
    val content: @Composable () -> Unit = {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                icon?.let { SourcesLeadingIcon(icon = it) }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = title,
                        style =
                            MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                        color = colorScheme.onSurface,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style =
                                MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontFamily =
                                        if (isSubtitleMonospace) FontFamily.Monospace else null,
                                ),
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                trailing()
            }
            AnimatedVisibility(visible = isLoading) {
                DotProgressIndicator(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = colorScheme.surfaceContainerLowest,
            modifier = modifier.fillMaxWidth(),
            content = content,
        )
    } else {
        Surface(
            shape = shape,
            color = colorScheme.surfaceContainerLowest,
            modifier = modifier.fillMaxWidth(),
            content = content,
        )
    }
}
