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

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private const val MAX_PROGRESS = 100
private const val HTTPS_PREFIX = "https://"
private const val HTTP_PREFIX = "http://"
private const val WWW_PREFIX = "www."
private const val SMALL_ZOOM_PERCENT = 85
private const val MEDIUM_ZOOM_PERCENT = 100
private const val LARGE_ZOOM_PERCENT = 120

enum class WebViewTextSize(val zoomPercent: Int) {
    SMALL(SMALL_ZOOM_PERCENT),
    MEDIUM(MEDIUM_ZOOM_PERCENT),
    LARGE(LARGE_ZOOM_PERCENT),
}

internal data class WebBrowserPlatformActions(
    val defaultBrowserLabel: String?,
    val shareUrl: (String) -> Unit,
    val openExternal: (String) -> Unit,
)

internal interface PlatformWebViewController {
    fun goBack()

    fun goForward()

    fun reload()

    fun clearBrowserData()

    fun findInPage(query: String)

    fun findNext(isForward: Boolean)

    fun clearFind()

    fun applyTextSize(size: WebViewTextSize)
}

@Stable
class TimbreWebViewState(initialUrl: String) {
    var currentUrl: String by mutableStateOf(initialUrl)
        internal set

    var pageTitle: String by mutableStateOf("")
        internal set

    var progress: Int by mutableIntStateOf(0)
        internal set

    var isLoading: Boolean by mutableStateOf(true)
        internal set

    var hasBackHistory: Boolean by mutableStateOf(false)
        internal set

    var hasForwardHistory: Boolean by mutableStateOf(false)
        internal set

    var hasError: Boolean by mutableStateOf(false)
        internal set

    var textSize: WebViewTextSize by mutableStateOf(WebViewTextSize.MEDIUM)
        internal set

    var isFindBarVisible: Boolean by mutableStateOf(false)
        internal set

    var findQuery: String by mutableStateOf("")
        internal set

    var findActiveMatch: Int by mutableIntStateOf(0)
        internal set

    var findTotalMatches: Int by mutableIntStateOf(0)
        internal set

    internal var controller: PlatformWebViewController? = null

    val host: String
        get() = extractWebHost(currentUrl)

    val isSecure: Boolean
        get() = currentUrl.startsWith(HTTPS_PREFIX, ignoreCase = true)

    fun goBack() {
        controller?.goBack()
    }

    fun goForward() {
        controller?.goForward()
    }

    fun reload() {
        hasError = false
        isLoading = true
        progress = 0
        controller?.reload()
    }

    fun clearBrowserData() {
        hasError = false
        isLoading = true
        progress = 0
        controller?.clearBrowserData()
    }

    fun selectTextSize(size: WebViewTextSize) {
        textSize = size
        controller?.applyTextSize(size)
    }

    fun openFindBar() {
        isFindBarVisible = true
    }

    fun closeFindBar() {
        isFindBarVisible = false
        findQuery = ""
        findActiveMatch = 0
        findTotalMatches = 0
        controller?.clearFind()
    }

    fun updateFindQuery(query: String) {
        findQuery = query
        if (query.isBlank()) {
            findActiveMatch = 0
            findTotalMatches = 0
            controller?.clearFind()
        } else {
            controller?.findInPage(query)
        }
    }

    fun findNext(isForward: Boolean) {
        if (findQuery.isNotBlank()) {
            controller?.findNext(isForward)
        }
    }

    internal fun onProgressChanged(value: Int) {
        progress = value.coerceIn(0, MAX_PROGRESS)
    }

    internal fun onFindMatchesUpdated(activeMatchOrdinal: Int, numberOfMatches: Int) {
        findTotalMatches = numberOfMatches.coerceAtLeast(0)
        findActiveMatch = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
    }
}

internal fun extractWebHost(url: String): String {
    val trimmed = url.trim()
    val withoutScheme =
        when {
            trimmed.startsWith(HTTPS_PREFIX, ignoreCase = true) ->
                trimmed.substring(HTTPS_PREFIX.length)
            trimmed.startsWith(HTTP_PREFIX, ignoreCase = true) ->
                trimmed.substring(HTTP_PREFIX.length)
            else -> trimmed
        }
    val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    val hostOnly = authority.substringAfterLast('@').substringBefore(':')
    return if (hostOnly.startsWith(WWW_PREFIX, ignoreCase = true)) {
        hostOnly.substring(WWW_PREFIX.length)
    } else {
        hostOnly
    }
}

internal fun isAllowedWebUrl(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.startsWith(HTTPS_PREFIX, ignoreCase = true) ||
        trimmed.startsWith(HTTP_PREFIX, ignoreCase = true)
}
