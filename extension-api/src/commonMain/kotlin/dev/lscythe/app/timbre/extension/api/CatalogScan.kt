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

data class SourcePlaylist(
    val providerPlaylistId: String,
    val name: String,
    val trackProviderIds: List<String>,
)

data class CatalogScan(
    val tracks: List<SourceTrack>,
    val coverage: ScanCoverage = ScanCoverage.Complete,
    val playlists: List<SourcePlaylist> = emptyList(),
)

sealed interface ScanCoverage {
    fun covers(uri: String): Boolean

    data object Complete : ScanCoverage {
        override fun covers(uri: String): Boolean = true
    }

    data class Only(val uriPrefixes: Set<String>) : ScanCoverage {
        override fun covers(uri: String): Boolean = uriPrefixes.any(uri::startsWith)
    }

    data class AllExcept(val uriPrefixes: Set<String>) : ScanCoverage {
        override fun covers(uri: String): Boolean = uriPrefixes.none(uri::startsWith)
    }

    data class Union(val parts: List<ScanCoverage>) : ScanCoverage {
        override fun covers(uri: String): Boolean = parts.any { part -> part.covers(uri) }
    }
}
