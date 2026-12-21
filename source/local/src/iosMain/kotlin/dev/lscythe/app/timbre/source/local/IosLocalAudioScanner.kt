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
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.StreamCandidate

class IosLocalAudioScanner : LocalAudioScanner {
    override suspend fun scan(
        configuredFolders: List<String>,
        skippedFolders: List<String>,
    ): Either<ExtensionError, CatalogScan> = CatalogScan(tracks = emptyList()).right()

    override suspend fun resolveStream(
        providerTrackId: String,
    ): Either<ExtensionError, StreamCandidate> =
        ExtensionError.NotFound(
                message = "Local audio scanning is not yet available on iOS: $providerTrackId",
            )
            .left()
}
