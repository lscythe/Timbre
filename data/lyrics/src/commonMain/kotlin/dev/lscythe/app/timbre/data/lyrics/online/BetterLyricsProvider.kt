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

package dev.lscythe.app.timbre.data.lyrics.online

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.LyricsCredit
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.data.lyrics.LyricsFormat
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable

private const val LYRICS_URL = "https://api.betterlyrics.org/getLyrics"
private const val CREDIT_URL = "https://better-lyrics.boidu.dev"

private val NotCached =
    setOf(HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden, HttpStatusCode.NotFound)

@Serializable private data class BetterLyricsResponse(val ttml: String)

class BetterLyricsProvider(private val httpClient: HttpClient) : LyricsProvider {
    override val source = LyricsSource.BETTER_LYRICS

    override suspend fun fetch(
        query: LyricsQuery,
        etag: String?,
    ): Either<AppError, ProviderLyrics> = attempt {
        val response =
            lyricsRequest(httpClient, LYRICS_URL) {
                parameter("s", query.title)
                parameter("a", query.artist)
                parameter("al", query.album)
                parameter("d", query.durationSeconds.takeIf { it > 0 })
            }
        if (response.status in NotCached) return@attempt ProviderLyrics.NotFound
        check(response.status.isSuccess()) { "Better Lyrics answered ${response.status}" }
        val answer = TimbreNetworkJson.decodeFromString<BetterLyricsResponse>(response.bodyAsText())
        ProviderLyrics.Found(
            format = LyricsFormat.TTML,
            body = answer.ttml,
            credit = LyricsCredit(pageUrl = CREDIT_URL),
        )
    }
}
