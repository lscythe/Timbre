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

package dev.lscythe.app.timbre.source.local

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

class LocalMusicSource(
    private val scanner: LocalAudioScanner,
    private val settingsRepository: TimbreSettingsRepository,
) : CatalogMusicSource {
    private val cachedTracks = MutableStateFlow<List<SourceTrack>>(emptyList())

    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = SOURCE_ID,
            name = SOURCE_NAME,
            version = SOURCE_VERSION,
            apiVersion = ExtensionManifest.CURRENT_API_VERSION,
            author = SOURCE_AUTHOR,
            capabilities =
                setOf(
                    ExtensionCapability.BROWSE_LIBRARY,
                    ExtensionCapability.SEARCH,
                    ExtensionCapability.STREAM_AUDIO,
                ),
            isBuiltIn = true,
        )

    override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> {
        val settings = settingsRepository.settings.first()
        return scanner
            .scan(settings.localMusicFolders, settings.localLibrary.skippedFolders)
            .map { scan ->
                val filteredTracks =
                    scan.tracks.mapNotNull { track ->
                        LocalScanFilter.filterTrack(track, settings.localLibrary)
                    }
                val keptIds = filteredTracks.mapTo(HashSet(), SourceTrack::providerTrackId)
                val filteredPlaylists =
                    if (settings.localLibrary.isImportM3uPlaylistsEnabled) {
                        scan.playlists.mapNotNull { playlist ->
                            val trackIds = playlist.trackProviderIds.filter { id -> id in keptIds }
                            if (trackIds.isEmpty()) {
                                null
                            } else {
                                playlist.copy(trackProviderIds = trackIds)
                            }
                        }
                    } else {
                        emptyList()
                    }
                scan.copy(tracks = filteredTracks, playlists = filteredPlaylists)
            }
            .onRight { scan -> cachedTracks.value = scan.tracks }
    }

    override suspend fun search(
        query: String,
        limit: Int,
    ): Either<ExtensionError, List<SourceTrack>> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty() || limit <= 0) {
            return emptyList<SourceTrack>().right()
        }
        val matches =
            cachedTracks.value
                .asSequence()
                .filter { track -> track.matchesQuery(normalizedQuery) }
                .take(limit)
                .toList()
        return matches.right()
    }

    override suspend fun resolveStreams(
        providerTrackId: String,
        requestedQuality: SourceAudioQuality,
    ): Either<ExtensionError, List<StreamCandidate>> =
        scanner.resolveStream(providerTrackId).map(::listOf)

    private fun SourceTrack.matchesQuery(query: String): Boolean =
        title.contains(query, ignoreCase = true) ||
            artistName.contains(query, ignoreCase = true) ||
            albumTitle?.contains(query, ignoreCase = true) == true

    companion object {
        const val SOURCE_ID = "builtin.local"
        private const val SOURCE_NAME = "Local Library"
        private const val SOURCE_VERSION = "1.0.0"
        private const val SOURCE_AUTHOR = "Timbre"
    }
}

object LocalSourceIds {
    const val LOCAL_SOURCE_ID = LocalMusicSource.SOURCE_ID
    val Local = SourceId(LOCAL_SOURCE_ID)
}
