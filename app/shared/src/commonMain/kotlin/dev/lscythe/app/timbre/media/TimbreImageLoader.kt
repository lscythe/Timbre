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

package dev.lscythe.app.timbre.media

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.annotation.ExperimentalCoilApi
import coil3.memory.MemoryCache
import coil3.network.CacheStrategy
import coil3.network.ktor3.KtorNetworkFetcherFactory
import dev.lscythe.app.timbre.data.server.ServerSourceCoordinator
import io.ktor.client.HttpClient

private const val ARTWORK_MEMORY_CACHE_PERCENT = 0.25

@OptIn(ExperimentalCoilApi::class)
fun createTimbreImageLoader(
    context: PlatformContext,
    httpClient: HttpClient,
    serverSourceCoordinator: ServerSourceCoordinator,
    configure: ImageLoader.Builder.() -> Unit = {},
): ImageLoader =
    ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder().maxSizePercent(context, ARTWORK_MEMORY_CACHE_PERCENT).build()
        }
        .components {
            add(
                OpenSubsonicCoverArtFetcher.Factory(
                    httpClient = httpClient,
                    serverSourceCoordinator = serverSourceCoordinator,
                ),
            )
            add(
                KtorNetworkFetcherFactory(
                    httpClient = { httpClient },
                    cacheStrategy = { CacheStrategy.DEFAULT },
                ),
            )
        }
        .apply(configure)
        .build()
