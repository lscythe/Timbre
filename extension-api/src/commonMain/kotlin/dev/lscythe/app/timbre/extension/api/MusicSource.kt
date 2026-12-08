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

import arrow.core.Either

interface MusicSource {
    val manifest: ExtensionManifest

    suspend fun search(query: String, limit: Int): Either<ExtensionError, List<SourceTrack>>

    suspend fun resolveStreams(
        providerTrackId: String,
        requestedQuality: SourceAudioQuality,
    ): Either<ExtensionError, List<StreamCandidate>>
}

interface CatalogMusicSource : MusicSource {
    suspend fun scanCatalog(): Either<ExtensionError, CatalogScan>
}
