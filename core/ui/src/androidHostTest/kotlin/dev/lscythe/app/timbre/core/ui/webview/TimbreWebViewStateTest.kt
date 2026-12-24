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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class TimbreWebViewStateTest :
    FunSpec({
        test("extractWebHost strips scheme, www, port, path, and query") {
            extractWebHost("https://www.github.com/lscythe/Timbre?tab=readme#top") shouldBe
                "github.com"
            extractWebHost("http://example.org:8080/docs/page") shouldBe "example.org"
            extractWebHost("https://timbre.lscythe.dev/privacy/") shouldBe "timbre.lscythe.dev"
        }

        test("plain HTTP links leave the in-app browser") {
            val openedExternally = mutableListOf<String>()

            handleUrlNavigation("http://example.com/page", openedExternally::add) shouldBe true
            handleUrlNavigation("https://example.com/page", openedExternally::add) shouldBe false

            openedExternally shouldBe listOf("http://example.com/page")
        }

        test("isAllowedWebUrl allows only the https scheme") {
            isAllowedWebUrl("https://github.com/lscythe/Timbre") shouldBe true
            isAllowedWebUrl("http://example.com") shouldBe false
            isAllowedWebUrl("javascript:alert(1)") shouldBe false
            isAllowedWebUrl("file:///etc/passwd") shouldBe false
            isAllowedWebUrl("mailto:test@example.com") shouldBe false
        }

        test("isSecure reflects https scheme on currentUrl") {
            val secureState = TimbreWebViewState("https://github.com/lscythe/Timbre")
            secureState.isSecure shouldBe true
            secureState.host shouldBe "github.com"

            val insecureState = TimbreWebViewState("http://example.com")
            insecureState.isSecure shouldBe false
        }

        test("controller delegation forwards navigation, find, clear, and text size actions") {
            val recorder = RecordingController()
            val state = TimbreWebViewState("https://github.com/lscythe/Timbre")
            state.controller = recorder

            state.goBack()
            state.goForward()
            state.reload()
            state.selectTextSize(WebViewTextSize.LARGE)
            state.openFindBar()
            state.updateFindQuery("timbre")
            state.onFindMatchesUpdated(activeMatchOrdinal = 1, numberOfMatches = 4)
            state.findNext(isForward = false)
            state.closeFindBar()
            state.clearBrowserData()

            recorder.backCount shouldBe 1
            recorder.forwardCount shouldBe 1
            recorder.reloadCount shouldBe 1
            recorder.lastTextSize shouldBe WebViewTextSize.LARGE
            recorder.lastQuery shouldBe "timbre"
            recorder.isLastFindForward shouldBe false
            recorder.clearFindCount shouldBe 1
            recorder.clearBrowserDataCount shouldBe 1
            state.findActiveMatch shouldBe 0
            state.findTotalMatches shouldBe 0
            state.isFindBarVisible shouldBe false
        }
    })

private class RecordingController : PlatformWebViewController {
    var backCount = 0
    var forwardCount = 0
    var reloadCount = 0
    var clearBrowserDataCount = 0
    var clearFindCount = 0
    var lastQuery: String? = null
    var isLastFindForward: Boolean? = null
    var lastTextSize: WebViewTextSize? = null

    override fun goBack() {
        backCount++
    }

    override fun goForward() {
        forwardCount++
    }

    override fun reload() {
        reloadCount++
    }

    override fun clearBrowserData() {
        clearBrowserDataCount++
    }

    override fun findInPage(query: String) {
        lastQuery = query
    }

    override fun findNext(isForward: Boolean) {
        isLastFindForward = isForward
    }

    override fun clearFind() {
        clearFindCount++
    }

    override fun applyTextSize(size: WebViewTextSize) {
        lastTextSize = size
    }
}
