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

package dev.lscythe.app.timbre.core.audio

import dev.lscythe.app.timbre.core.model.PlainHttpAvailability
import dev.lscythe.app.timbre.core.model.plainHttpAvailability
import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response

internal fun createPlaybackHttpClient(policyProvider: PlainHttpPolicyProvider): OkHttpClient =
    OkHttpClient.Builder()
        .addNetworkInterceptor(PlainHttpInterceptor(policyProvider))
        .build()

internal fun HttpUrl.downgradesToPlainHttp(location: String?): Boolean =
    isHttps && location?.let(::resolve)?.isHttps == false

private class PlainHttpInterceptor(private val policyProvider: PlainHttpPolicyProvider) :
    Interceptor {
    @Suppress("MissingUseCall")
    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url
        val policy = runBlocking { policyProvider.currentPlainHttpPolicy() }
        val availability = plainHttpAvailability(url.toString(), policy)
        if (availability == PlainHttpAvailability.BLOCKED_BY_POLICY) {
            throw IOException("Plain HTTP is not allowed for ${url.host}")
        }
        val response = chain.proceed(chain.request())
        if (response.isRedirect && url.downgradesToPlainHttp(response.header("Location"))) {
            response.close()
            throw IOException("${url.host} redirected from HTTPS to plain HTTP")
        }
        return response
    }
}
