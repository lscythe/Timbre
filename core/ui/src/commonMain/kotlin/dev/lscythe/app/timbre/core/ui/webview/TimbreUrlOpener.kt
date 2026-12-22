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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalUriHandler

fun interface TimbreUrlOpener {
    fun open(url: String)
}

val LocalTimbreUrlOpener = staticCompositionLocalOf<TimbreUrlOpener?> { null }

@Composable
@ReadOnlyComposable
fun rememberTimbreUrlOpener(): (String) -> Unit {
    val urlOpener = LocalTimbreUrlOpener.current
    val uriHandler = LocalUriHandler.current
    return { url ->
        if (urlOpener != null) {
            urlOpener.open(url)
        } else {
            uriHandler.openUri(url)
        }
    }
}
