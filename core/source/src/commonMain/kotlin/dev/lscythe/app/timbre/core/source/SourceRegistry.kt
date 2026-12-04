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

package dev.lscythe.app.timbre.core.source

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.extension.api.MusicSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SourceRegistry(
    builtInSources: Set<MusicSource>,
    externalExtensionLoader: ExternalExtensionLoader,
    scope: CoroutineScope,
) {
    private val staticSources: List<MusicSource> = builtInSources.sortedBy { it.manifest.id }

    val sources: StateFlow<List<MusicSource>> =
        externalExtensionLoader.externalSources
            .map { external -> mergeSources(staticSources, external) }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue =
                    mergeSources(
                        staticSources,
                        externalExtensionLoader.externalSources.value,
                    ),
            )

    fun findById(sourceId: SourceId): Either<AppError.Source.NotFound, MusicSource> =
        sources.value.firstOrNull { it.manifest.id == sourceId.value }?.right()
            ?: AppError.Source.NotFound(
                    sourceId = sourceId.value,
                    message = "Music source '${sourceId.value}' is not registered",
                )
                .left()

    fun orderTrackSources(
        candidates: List<TrackSource>,
        providerOrder: List<SourceId>,
    ): List<TrackSource> {
        val orderLookup = providerOrder.withIndex().associate { [index, id] -> id to index }
        return candidates.sortedWith(
            compareBy<TrackSource> { orderLookup[it.sourceId] ?: Int.MAX_VALUE }
                .thenBy { it.priority },
        )
    }

    private fun mergeSources(
        builtIn: List<MusicSource>,
        external: List<MusicSource>,
    ): List<MusicSource> {
        val seen = LinkedHashMap<String, MusicSource>(builtIn.size + external.size)
        for (source in builtIn) {
            seen[source.manifest.id] = source
        }
        for (source in external) {
            if (source.manifest.id !in seen) {
                seen[source.manifest.id] = source
            }
        }
        return seen.values.toList()
    }
}
