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
import dev.lscythe.app.timbre.data.lyrics.detectLyricsFormat
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

private const val BASE_URL = "https://unison.betterlyrics.org"
private const val MAX_RETRY_AFTER_SECONDS = 10

@Serializable private data class UnisonResponse(val data: UnisonEntry? = null)

@Serializable
private data class UnisonEntry(
    val videoId: String? = null,
    val lyrics: String,
    val format: String? = null,
    val submitter: UnisonSubmitter? = null,
)

@Serializable
private data class UnisonSubmitter(val keyId: String? = null, val displayName: String? = null)

class UnisonProvider(private val httpClient: HttpClient) : LyricsProvider {
    override val source = LyricsSource.UNISON

    override suspend fun fetch(
        query: LyricsQuery,
        etag: String?,
    ): Either<AppError, ProviderLyrics> = attempt {
        var response = request(query, etag)
        val retryAfter = response.retryAfterSeconds()
        if (retryAfter != null && retryAfter <= MAX_RETRY_AFTER_SECONDS) {
            delay(retryAfter.seconds)
            response = request(query, etag)
        }
        read(response)
    }

    private suspend fun request(query: LyricsQuery, etag: String?): HttpResponse =
        lyricsRequest(httpClient, "$BASE_URL/lyrics") {
            parameter("song", query.title)
            parameter("artist", query.artist)
            parameter("album", query.album)
            parameter("duration", query.durationSeconds.takeIf { it > 0 })
            etag?.let { header(HttpHeaders.IfNoneMatch, it) }
        }

    private fun HttpResponse.retryAfterSeconds(): Int? =
        headers[HttpHeaders.RetryAfter]?.toIntOrNull()?.takeIf {
            status == HttpStatusCode.ServiceUnavailable && it >= 0
        }

    private suspend fun read(response: HttpResponse): ProviderLyrics =
        when (response.status) {
            HttpStatusCode.NotModified -> {
                ProviderLyrics.NotModified
            }
            HttpStatusCode.NotFound -> {
                ProviderLyrics.NotFound
            }
            else -> {
                check(response.status.isSuccess()) { "Unison answered ${response.status}" }
                val answer =
                    TimbreNetworkJson.decodeFromString<UnisonResponse>(response.bodyAsText())
                val entry = checkNotNull(answer.data) { "Unison answered without lyrics" }
                ProviderLyrics.Found(
                    format = entry.lyricsFormat(),
                    body = entry.lyrics,
                    credit = entry.credit(),
                    etag = response.headers[HttpHeaders.ETag],
                )
            }
        }

    private fun UnisonEntry.lyricsFormat(): LyricsFormat =
        LyricsFormat.entries.firstOrNull { it.name.equals(format, ignoreCase = true) }
            ?: detectLyricsFormat(lyrics)

    private fun UnisonEntry.credit(): LyricsCredit =
        LyricsCredit(
            pageUrl = videoId?.let { "$BASE_URL/song/${it.encodeURLPathPart()}" },
            submitterName = submitter?.displayName,
            submitterUrl = submitter?.keyId?.let { "$BASE_URL/curator/${it.encodeURLPathPart()}" },
        )
}
