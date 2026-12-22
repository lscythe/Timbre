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

package dev.lscythe.app.timbre.core.ui.webview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_webview_action_copy_link
import dev.lscythe.app.timbre.core.i18n.common_webview_action_try_again
import dev.lscythe.app.timbre.core.i18n.common_webview_error_body
import dev.lscythe.app.timbre.core.i18n.common_webview_error_eyebrow
import dev.lscythe.app.timbre.core.i18n.common_webview_error_heading
import dev.lscythe.app.timbre.core.i18n.common_webview_menu_clear_browser_data
import dev.lscythe.app.timbre.core.i18n.common_webview_menu_copy_link
import dev.lscythe.app.timbre.core.i18n.common_webview_menu_default_browser
import dev.lscythe.app.timbre.core.i18n.common_webview_menu_find_in_page
import dev.lscythe.app.timbre.core.i18n.common_webview_menu_open_browser
import dev.lscythe.app.timbre.core.i18n.common_webview_menu_text_size
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreBottomSheet
import org.jetbrains.compose.resources.stringResource

private const val MATRIX_SIZE = 11
private const val DOT_RADIUS_FRACTION = 0.03f
private const val INACTIVE_DOT_ALPHA = 0.25f
private const val MUTED_ARC_ALPHA = 0.5f
private val ErrorGlyphSize = 132.dp
private val ActionButtonHeight = 52.dp
private val MenuOuterRadius = 20.dp
private val MenuInnerRadius = 6.dp
private val TextSizePillWidth = 48.dp
private val TextSizePillHeight = 40.dp

private val MutedWifiDots =
    setOf(
        1 to 3,
        1 to 4,
        1 to 5,
        1 to 6,
        1 to 7,
        2 to 2,
        2 to 8,
        3 to 1,
        3 to 9,
    )

private val ActiveWifiDots =
    setOf(
        4 to 4,
        4 to 5,
        4 to 6,
        5 to 3,
        5 to 7,
        6 to 4,
        6 to 5,
        6 to 6,
        7 to 3,
        7 to 7,
    )

private val AccentWifiDot = 9 to 5

@Composable
internal fun WebViewErrorView(
    host: String,
    onRetry: () -> Unit,
    onCopyLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier.fillMaxSize().background(colorScheme.background).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        DisconnectedWifiGlyph(modifier = Modifier.size(ErrorGlyphSize))
        Text(
            text = stringResource(I18nRes.string.common_webview_error_eyebrow),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                ),
            color = colorScheme.error,
        )
        Text(
            text = stringResource(I18nRes.string.common_webview_error_heading, host),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(I18nRes.string.common_webview_error_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onRetry,
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                    ),
                modifier = Modifier.weight(1.2f).height(ActionButtonHeight),
            ) {
                Text(
                    text = stringResource(I18nRes.string.common_webview_action_try_again),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                        ),
                )
            }
            Button(
                onClick = onCopyLink,
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.weight(1f).height(ActionButtonHeight),
            ) {
                Text(
                    text = stringResource(I18nRes.string.common_webview_action_copy_link),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                        ),
                )
            }
        }
    }
}

@Composable
private fun DisconnectedWifiGlyph(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val activeColor = colorScheme.onSurface
    val mutedColor = colorScheme.onSurfaceVariant.copy(alpha = MUTED_ARC_ALPHA)
    val inactiveColor = colorScheme.onSurfaceVariant.copy(alpha = INACTIVE_DOT_ALPHA)
    val errorAccentColor = colorScheme.error
    Canvas(modifier = modifier) {
        val radius = size.minDimension * DOT_RADIUS_FRACTION
        val span = size.minDimension - 2f * radius
        val step = span / (MATRIX_SIZE - 1)
        for (row in 0 until MATRIX_SIZE) {
            val cy = radius + row * step
            for (col in 0 until MATRIX_SIZE) {
                val cx = radius + col * step
                val dotPoint = row to col
                val dotColor =
                    when (dotPoint) {
                        AccentWifiDot -> errorAccentColor
                        in ActiveWifiDots -> activeColor
                        in MutedWifiDots -> mutedColor
                        else -> inactiveColor
                    }
                val dotRadius = if (dotPoint == AccentWifiDot) radius * 1.6f else radius
                drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx, cy))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WebViewOptionsSheet(
    defaultBrowserLabel: String?,
    selectedTextSize: WebViewTextSize,
    onCopyLink: () -> Unit,
    onFindInPage: () -> Unit,
    onOpenExternal: () -> Unit,
    onClearBrowserData: () -> Unit,
    onSelectTextSize: (WebViewTextSize) -> Unit,
    onDismiss: () -> Unit,
) {
    val browserBadge =
        defaultBrowserLabel ?: stringResource(I18nRes.string.common_webview_menu_default_browser)
    TimbreBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                MenuActionRow(
                    title = stringResource(I18nRes.string.common_webview_menu_copy_link),
                    shape =
                        RoundedCornerShape(
                            topStart = MenuOuterRadius,
                            topEnd = MenuOuterRadius,
                            bottomStart = MenuInnerRadius,
                            bottomEnd = MenuInnerRadius,
                        ),
                    onClick = onCopyLink,
                )
                MenuActionRow(
                    title = stringResource(I18nRes.string.common_webview_menu_find_in_page),
                    shape = RoundedCornerShape(MenuInnerRadius),
                    onClick = onFindInPage,
                )
                MenuActionRow(
                    title = stringResource(I18nRes.string.common_webview_menu_open_browser),
                    trailingLabel = browserBadge,
                    shape = RoundedCornerShape(MenuInnerRadius),
                    onClick = onOpenExternal,
                )
                MenuActionRow(
                    title = stringResource(I18nRes.string.common_webview_menu_clear_browser_data),
                    isDestructive = true,
                    shape =
                        RoundedCornerShape(
                            topStart = MenuInnerRadius,
                            topEnd = MenuInnerRadius,
                            bottomStart = MenuOuterRadius,
                            bottomEnd = MenuOuterRadius,
                        ),
                    onClick = onClearBrowserData,
                )
            }
            TextSizeSelectorRow(
                selectedTextSize = selectedTextSize,
                onSelectTextSize = onSelectTextSize,
            )
        }
    }
}

@Composable
private fun MenuActionRow(
    title: String,
    shape: Shape,
    onClick: () -> Unit,
    trailingLabel: String? = null,
    isDestructive: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = shape,
        color = colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDestructive) colorScheme.error else colorScheme.onSurface,
            )
            if (!trailingLabel.isNullOrBlank()) {
                Text(
                    text = trailingLabel,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TextSizeSelectorRow(
    selectedTextSize: WebViewTextSize,
    onSelectTextSize: (WebViewTextSize) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(I18nRes.string.common_webview_menu_text_size),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.2.sp,
                ),
            color = colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WebViewTextSize.entries.forEach { size ->
                TextSizePill(
                    size = size,
                    isSelected = size == selectedTextSize,
                    onClick = { onSelectTextSize(size) },
                )
            }
        }
    }
}

@Composable
private fun TextSizePill(
    size: WebViewTextSize,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val labelSize =
        when (size) {
            WebViewTextSize.SMALL -> 13.sp
            WebViewTextSize.MEDIUM -> 16.sp
            WebViewTextSize.LARGE -> 19.sp
        }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color =
            if (isSelected) {
                colorScheme.inverseSurface
            } else {
                colorScheme.surfaceContainerHigh
            },
        contentColor = if (isSelected) colorScheme.inverseOnSurface else colorScheme.onSurface,
        modifier = Modifier.size(width = TextSizePillWidth, height = TextSizePillHeight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "A",
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
