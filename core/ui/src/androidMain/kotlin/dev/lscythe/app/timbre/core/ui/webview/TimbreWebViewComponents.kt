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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotProgressIndicator
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_close
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_back
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_find_next
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_find_prev
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_forward
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_more
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_open_external
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_reload
import dev.lscythe.app.timbre.core.i18n.common_webview_cd_share
import dev.lscythe.app.timbre.core.i18n.common_webview_error_title
import dev.lscythe.app.timbre.core.i18n.common_webview_find_matches
import dev.lscythe.app.timbre.core.i18n.common_webview_find_placeholder
import dev.lscythe.app.timbre.core.i18n.common_webview_loading
import dev.lscythe.app.timbre.core.resources.icons.ChevronDown
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.ChevronRight
import dev.lscythe.app.timbre.core.resources.icons.ChevronUp
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.ExternalLink
import dev.lscythe.app.timbre.core.resources.icons.MoreVertical
import dev.lscythe.app.timbre.core.resources.icons.Reload
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import org.jetbrains.compose.resources.stringResource

private val StatusSecureGreen = Color(0xFF2EA043)
private val LightDockContainer = Color(0xFF141416)
private val TopBarHeight = 60.dp
private val StatusDotSize = 8.dp
private val DockHeight = 64.dp
private val DockRadius = 28.dp
private val DockActionSize = 48.dp
private val ExternalButtonWidth = 60.dp
private val ExternalButtonHeight = 48.dp
private val ExternalButtonRadius = 18.dp
private const val DISABLED_ICON_ALPHA = 0.35f
private const val DOCK_BORDER_ALPHA = 0.45f

@Composable
internal fun WebViewTopBar(
    state: TimbreWebViewState,
    onClose: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val displayTitle =
        when {
            state.hasError -> stringResource(I18nRes.string.common_webview_error_title)
            state.pageTitle.isNotBlank() -> state.pageTitle
            else -> stringResource(I18nRes.string.common_webview_loading)
        }
    val statusColor =
        when {
            state.hasError || !state.isSecure -> colorScheme.error
            state.isLoading -> colorScheme.onSurfaceVariant
            else -> StatusSecureGreen
        }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onClose) {
                PixelIcon(
                    imageVector = TimbreIcons.Close,
                    contentDescription = stringResource(I18nRes.string.common_action_close),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
            TopBarTitleBlock(
                displayTitle = displayTitle,
                host = state.host,
                statusColor = statusColor,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onOpenMenu) {
                PixelIcon(
                    imageVector = TimbreIcons.MoreVertical,
                    contentDescription = stringResource(I18nRes.string.common_webview_cd_more),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (state.isLoading) {
            DotProgressIndicator(
                litColor = colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun TopBarTitleBlock(
    displayTitle: String,
    host: String,
    statusColor: Color,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = displayTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.size(StatusDotSize).clip(CircleShape).background(statusColor),
            )
            Text(
                text = host,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    ),
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun WebViewFindBar(
    query: String,
    activeMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val textFieldState = rememberTextFieldState(initialText = query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { latestOnQueryChange(it) }
    }
    Surface(
        color = colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicTextField(
                state = textFieldState,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = { onFindNext() },
                decorator = { innerTextField ->
                    if (textFieldState.text.isEmpty()) {
                        Text(
                            text = stringResource(I18nRes.string.common_webview_find_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                },
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
            if (query.isNotBlank()) {
                Text(
                    text =
                        stringResource(
                            I18nRes.string.common_webview_find_matches,
                            activeMatch,
                            totalMatches,
                        ),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    color = colorScheme.onSurfaceVariant,
                )
            }
            FindBarIconButton(
                icon = TimbreIcons.ChevronUp,
                contentDescription = stringResource(I18nRes.string.common_webview_cd_find_prev),
                onClick = onFindPrev,
            )
            FindBarIconButton(
                icon = TimbreIcons.ChevronDown,
                contentDescription = stringResource(I18nRes.string.common_webview_cd_find_next),
                onClick = onFindNext,
            )
            FindBarIconButton(
                icon = TimbreIcons.Close,
                contentDescription = stringResource(I18nRes.string.common_action_close),
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun FindBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        PixelIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun WebViewFloatingDock(
    hasBackHistory: Boolean,
    hasForwardHistory: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val dockContainer = if (isDark) colorScheme.surfaceContainerHigh else LightDockContainer
    val dockBorder =
        if (isDark) {
            BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = DOCK_BORDER_ALPHA))
        } else {
            null
        }
    val activeTint = if (isDark) colorScheme.onSurface else Color.White

    Surface(
        shape = RoundedCornerShape(DockRadius),
        color = dockContainer,
        border = dockBorder,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth().height(DockHeight),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DockIconButton(
                icon = TimbreIcons.ChevronLeft,
                contentDescription = stringResource(I18nRes.string.common_webview_cd_back),
                enabled = hasBackHistory,
                activeTint = activeTint,
                onClick = onBack,
            )
            DockIconButton(
                icon = TimbreIcons.ChevronRight,
                contentDescription = stringResource(I18nRes.string.common_webview_cd_forward),
                enabled = hasForwardHistory,
                activeTint = activeTint,
                onClick = onForward,
            )
            DockIconButton(
                icon = TimbreIcons.Reload,
                contentDescription = stringResource(I18nRes.string.common_webview_cd_reload),
                enabled = true,
                activeTint = activeTint,
                onClick = onReload,
            )
            DockIconButton(
                icon = TimbreIcons.Share,
                contentDescription = stringResource(I18nRes.string.common_webview_cd_share),
                enabled = true,
                activeTint = activeTint,
                onClick = onShare,
            )
            DockExternalButton(onClick = onOpenExternal)
        }
    }
}

@Composable
private fun DockExternalButton(onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ExternalButtonRadius),
        color = colorScheme.primary,
        contentColor = colorScheme.onPrimary,
        modifier = Modifier.size(width = ExternalButtonWidth, height = ExternalButtonHeight),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = TimbreIcons.ExternalLink,
                contentDescription = stringResource(I18nRes.string.common_webview_cd_open_external),
                tint = colorScheme.onPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(DockActionSize),
    ) {
        PixelIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) activeTint else activeTint.copy(alpha = DISABLED_ICON_ALPHA),
            modifier = Modifier.size(22.dp),
        )
    }
}
