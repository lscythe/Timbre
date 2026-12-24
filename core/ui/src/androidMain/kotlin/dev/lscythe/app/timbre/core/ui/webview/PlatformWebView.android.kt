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

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

private const val PROGRESS_COMPLETE = 100
private const val BROWSER_PROBE_URL = "https://example.com"
private const val MAILTO_SCHEME = "mailto:"
private const val TEL_SCHEME = "tel:"

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PlatformWebView(
    state: TimbreWebViewState,
    onOpenExternal: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val webView = remember(context) { createConfiguredWebView(context, state, onOpenExternal) }

    DisposableEffect(webView, state) {
        val controller = createAndroidWebViewController(webView, state)
        state.controller = controller
        if (isAllowedWebUrl(state.currentUrl)) {
            webView.loadUrl(state.currentUrl)
        } else {
            state.hasError = true
            state.isLoading = false
        }
        onDispose {
            if (state.controller === controller) {
                state.controller = null
            }
            webView.stopLoading()
            webView.destroy()
        }
    }

    AndroidView(factory = { webView }, modifier = modifier)
}

@Composable
internal fun rememberWebBrowserActions(): WebBrowserPlatformActions {
    val context = LocalContext.current
    return remember(context) {
        WebBrowserPlatformActions(
            defaultBrowserLabel = resolveDefaultBrowserLabel(context),
            shareUrl = { url -> shareExternalUrl(context, url) },
            openExternal = { url -> openExternalUrl(context, url) },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(
    context: Context,
    state: TimbreWebViewState,
    onOpenExternal: (String) -> Unit,
): WebView {
    val view = WebView(context)
    view.layoutParams =
        ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
    view.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        textZoom = state.textSize.zoomPercent
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = true
        }
    }
    view.setFindListener { activeOrdinal, numberOfMatches, _ ->
        state.onFindMatchesUpdated(activeOrdinal, numberOfMatches)
    }
    view.webViewClient = createWebViewClient(state, onOpenExternal)
    view.webChromeClient = createWebChromeClient(state)
    return view
}

private fun createWebViewClient(
    state: TimbreWebViewState,
    onOpenExternal: (String) -> Unit,
): WebViewClient =
    object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?,
        ): Boolean {
            val targetUrl = request?.url?.toString().orEmpty()
            return handleUrlNavigation(targetUrl, onOpenExternal)
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            if (!url.isNullOrBlank()) {
                state.currentUrl = url
            }
            state.hasError = false
            state.isLoading = true
            syncHistory(view, state)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            if (!url.isNullOrBlank()) {
                state.currentUrl = url
            }
            state.isLoading = false
            state.onProgressChanged(PROGRESS_COMPLETE)
            val title = view?.title.orEmpty()
            if (title.isNotBlank()) {
                state.pageTitle = title
            }
            syncHistory(view, state)
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?,
        ) {
            if (request?.isForMainFrame == true) {
                state.hasError = true
                state.isLoading = false
                syncHistory(view, state)
            }
        }
    }

private fun createWebChromeClient(state: TimbreWebViewState): WebChromeClient =
    object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            state.onProgressChanged(newProgress)
        }

        override fun onReceivedTitle(view: WebView?, title: String?) {
            if (!title.isNullOrBlank()) {
                state.pageTitle = title
            }
        }
    }

private fun createAndroidWebViewController(
    webView: WebView,
    state: TimbreWebViewState,
): PlatformWebViewController =
    object : PlatformWebViewController {
        override fun goBack() {
            if (webView.canGoBack()) {
                webView.goBack()
            }
        }

        override fun goForward() {
            if (webView.canGoForward()) {
                webView.goForward()
            }
        }

        override fun reload() {
            if (isAllowedWebUrl(state.currentUrl)) {
                webView.loadUrl(state.currentUrl)
            } else {
                webView.reload()
            }
        }

        override fun clearBrowserData() {
            WebStorage.getInstance().deleteAllData()
            webView.clearCache(true)
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies {
                cookieManager.flush()
                if (state.controller === this) {
                    reload()
                }
            }
        }

        override fun findInPage(query: String) {
            webView.findAllAsync(query)
        }

        override fun findNext(isForward: Boolean) {
            webView.findNext(isForward)
        }

        override fun clearFind() {
            webView.clearMatches()
        }

        override fun applyTextSize(size: WebViewTextSize) {
            webView.settings.textZoom = size.zoomPercent
        }
    }

internal fun handleUrlNavigation(targetUrl: String, onOpenExternal: (String) -> Unit): Boolean =
    when {
        isAllowedWebUrl(targetUrl) -> {
            false
        }
        targetUrl.startsWith(HTTP_PREFIX, ignoreCase = true) ||
            targetUrl.startsWith(MAILTO_SCHEME, ignoreCase = true) ||
            targetUrl.startsWith(TEL_SCHEME, ignoreCase = true) -> {
            onOpenExternal(targetUrl)
            true
        }
        else -> {
            true
        }
    }

private fun syncHistory(view: WebView?, state: TimbreWebViewState) {
    state.hasBackHistory = view?.canGoBack() == true
    state.hasForwardHistory = view?.canGoForward() == true
}

@Suppress("DEPRECATION")
private fun resolveDefaultBrowserLabel(context: Context): String? {
    val probeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(BROWSER_PROBE_URL))
    val packageManager = context.packageManager
    val resolved =
        packageManager.resolveActivity(probeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?: return null
    val packageName = resolved.activityInfo?.packageName.orEmpty()
    if (packageName.isBlank() || packageName == "android") {
        return null
    }
    val label = resolved.loadLabel(packageManager).toString().trim()
    return label.ifBlank { null }?.uppercase()
}

private fun shareExternalUrl(context: Context, url: String) {
    val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
    val chooser = Intent.createChooser(sendIntent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val viewIntent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(viewIntent)
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }
}
