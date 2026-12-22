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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_webview_message_browser_data_cleared
import dev.lscythe.app.timbre.core.i18n.common_webview_message_link_copied
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreBottomSheet
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val ContentCornerRadius = 24.dp
private val DockHorizontalPadding = 16.dp
private val DockBottomPadding = 12.dp
private val SnackbarAboveDockPadding = 90.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimbreWebViewSheet(
    url: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TimbreBottomSheet(
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        sheetMaxWidth = Dp.Unspecified,
        shape = RoundedCornerShape(topStart = ContentCornerRadius, topEnd = ContentCornerRadius),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier.fillMaxSize(),
    ) {
        TimbreWebViewScreen(
            url = url,
            onClose = onDismiss,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Suppress("DEPRECATION")
@Composable
fun TimbreWebViewScreen(
    url: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val webState = remember(url) { TimbreWebViewState(initialUrl = url) }
    val actions = rememberWebBrowserActions()
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val linkCopiedMessage = stringResource(I18nRes.string.common_webview_message_link_copied)
    val dataClearedMessage =
        stringResource(I18nRes.string.common_webview_message_browser_data_cleared)
    var isMenuOpen by remember { mutableStateOf(false) }

    val copyCurrentLink: () -> Unit = {
        clipboard.setText(AnnotatedString(webState.currentUrl))
        coroutineScope.launch { snackbarHostState.showSnackbar(linkCopiedMessage) }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            WebViewTopBar(
                state = webState,
                onClose = onClose,
                onOpenMenu = { isMenuOpen = true },
            )
            AnimatedVisibility(visible = webState.isFindBarVisible) {
                WebViewFindBar(
                    query = webState.findQuery,
                    activeMatch = webState.findActiveMatch,
                    totalMatches = webState.findTotalMatches,
                    onQueryChange = webState::updateFindQuery,
                    onFindPrev = { webState.findNext(isForward = false) },
                    onFindNext = { webState.findNext(isForward = true) },
                    onClose = webState::closeFindBar,
                )
            }
            WebViewContentArea(
                webState = webState,
                onOpenExternal = actions.openExternal,
                onCopyLink = copyCurrentLink,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = SnackbarAboveDockPadding),
        )
        WebViewFloatingDock(
            hasBackHistory = webState.hasBackHistory,
            hasForwardHistory = webState.hasForwardHistory,
            onBack = webState::goBack,
            onForward = webState::goForward,
            onReload = webState::reload,
            onShare = { actions.shareUrl(webState.currentUrl) },
            onOpenExternal = { actions.openExternal(webState.currentUrl) },
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = DockHorizontalPadding)
                    .padding(bottom = DockBottomPadding),
        )
    }

    if (isMenuOpen) {
        WebViewOptionsSheet(
            defaultBrowserLabel = actions.defaultBrowserLabel,
            selectedTextSize = webState.textSize,
            onCopyLink = {
                isMenuOpen = false
                copyCurrentLink()
            },
            onFindInPage = {
                isMenuOpen = false
                webState.openFindBar()
            },
            onOpenExternal = {
                isMenuOpen = false
                actions.openExternal(webState.currentUrl)
            },
            onClearBrowserData = {
                isMenuOpen = false
                webState.clearBrowserData()
                coroutineScope.launch { snackbarHostState.showSnackbar(dataClearedMessage) }
            },
            onSelectTextSize = webState::selectTextSize,
            onDismiss = { isMenuOpen = false },
        )
    }
}

@Composable
private fun WebViewContentArea(
    webState: TimbreWebViewState,
    onOpenExternal: (String) -> Unit,
    onCopyLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(topStart = ContentCornerRadius, topEnd = ContentCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            PlatformWebView(
                state = webState,
                onOpenExternal = onOpenExternal,
                modifier = Modifier.fillMaxSize(),
            )
            if (webState.hasError) {
                WebViewErrorView(
                    host = webState.host,
                    onRetry = webState::reload,
                    onCopyLink = onCopyLink,
                )
            }
        }
    }
}
