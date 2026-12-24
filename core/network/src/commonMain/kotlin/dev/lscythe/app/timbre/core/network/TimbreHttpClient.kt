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

package dev.lscythe.app.timbre.core.network

import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

private const val CONNECT_TIMEOUT_MILLIS = 15_000L
private const val REQUEST_TIMEOUT_MILLIS = 30_000L
private const val SOCKET_TIMEOUT_MILLIS = 30_000L

val TimbreNetworkJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
}

fun createTimbreHttpClient(
    json: Json = TimbreNetworkJson,
    plainHttpPolicy: suspend () -> PlainHttpPolicy,
): HttpClient = createPlatformHttpClient { applyTimbreDefaults(json, plainHttpPolicy) }

fun <T : HttpClientEngineConfig> createTimbreHttpClient(
    engineFactory: HttpClientEngineFactory<T>,
    json: Json = TimbreNetworkJson,
    plainHttpPolicy: suspend () -> PlainHttpPolicy = { PlainHttpPolicy.ANY_SERVER },
    engineConfig: T.() -> Unit = {},
): HttpClient =
    HttpClient(engineFactory) {
        applyTimbreDefaults(json, plainHttpPolicy)
        engine(engineConfig)
    }

private fun HttpClientConfig<*>.applyTimbreDefaults(
    json: Json,
    plainHttpPolicy: suspend () -> PlainHttpPolicy,
) {
    expectSuccess = false
    install(plainHttpGuard(plainHttpPolicy))
    install(ContentNegotiation) { json(json) }
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
        requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
        socketTimeoutMillis = SOCKET_TIMEOUT_MILLIS
    }
}
