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

package dev.lscythe.app.timbre.extension.api

import kotlinx.serialization.Serializable

@Serializable
data class ExtensionManifest(
    val id: String,
    val name: String,
    val version: String,
    val apiVersion: Int = CURRENT_API_VERSION,
    val author: String,
    val capabilities: Set<ExtensionCapability>,
    val isBuiltIn: Boolean = false,
) {
    companion object {
        const val CURRENT_API_VERSION: Int = 1
    }
}

@Serializable
enum class ExtensionCapability {
    BROWSE_LIBRARY,
    SEARCH,
    STREAM_AUDIO,
    DOWNLOAD_AUDIO,
    LYRICS,
    RADIO,
    SCROBBLE,
    PLAYLIST_IMPORT,
    AUDIO_DECODER,
}
