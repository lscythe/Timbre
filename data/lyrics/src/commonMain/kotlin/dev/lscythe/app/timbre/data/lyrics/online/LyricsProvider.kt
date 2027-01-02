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
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.data.lyrics.LyricsFormat
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders

private const val USER_AGENT = "Timbre/1.0 (https://github.com/lscythe/Timbre)"
private const val REQUEST_TIMEOUT_MILLIS = 8_000L
private const val MILLIS_PER_SECOND = 1_000L

private val Bracketed = Regex("""\s*[(\[]([^()\[\]]*)[)\]]""")
private val Noise =
    Regex(
        """official|remaster|^(feat|ft|featuring)\b|""" +
            """^(lyrics?( video)?|music video|video|audio|hd|hq|4k|mv|visuali[sz]er)$""",
        RegexOption.IGNORE_CASE,
    )
private val RemasterSuffix = Regex("""\s+-\s+[^-]*remaster[^-]*$""", RegexOption.IGNORE_CASE)
private val UnknownNames = setOf("", "unknown artist", "unknown title", "<unknown>")

data class LyricsQuery(
    val title: String,
    val artist: String,
    val album: String?,
    val durationSeconds: Long,
)

sealed interface ProviderLyrics {
    data class Found(
        val format: LyricsFormat,
        val body: String,
        val credit: LyricsCredit = LyricsCredit(),
        val etag: String? = null,
    ) : ProviderLyrics

    data object Instrumental : ProviderLyrics

    data object NotFound : ProviderLyrics

    data object NotModified : ProviderLyrics
}

interface LyricsProvider {
    val source: LyricsSource

    suspend fun fetch(
        query: LyricsQuery,
        etag: String? = null,
    ): Either<AppError, ProviderLyrics>
}

fun createLyricsProviders(httpClient: HttpClient): List<LyricsProvider> =
    listOf(
        UnisonProvider(httpClient),
        LrclibProvider(httpClient),
        BetterLyricsProvider(httpClient),
    )

internal fun lyricsQueryOf(track: Track): LyricsQuery? {
    val title = track.title.trim()
    val artist = track.artistDisplayName.trim()
    if (title.lowercase() in UnknownNames || artist.lowercase() in UnknownNames) return null
    return LyricsQuery(
        title = cleanTitle(title),
        artist = artist,
        album = track.albumTitle?.takeIf(String::isNotBlank),
        durationSeconds = track.durationMs / MILLIS_PER_SECOND,
    )
}

private fun cleanTitle(title: String): String =
    Bracketed.replace(title) { match ->
            if (Noise.containsMatchIn(match.groupValues[1].trim())) "" else match.value
        }
        .replace(RemasterSuffix, "")
        .trim()
        .ifEmpty { title }

internal suspend fun lyricsRequest(
    httpClient: HttpClient,
    url: String,
    configure: HttpRequestBuilder.() -> Unit,
): HttpResponse =
    httpClient.get(url) {
        header(HttpHeaders.UserAgent, USER_AGENT)
        timeout { requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS }
        configure()
    }

internal suspend fun LyricsProvider.attempt(
    request: suspend () -> ProviderLyrics,
): Either<AppError, ProviderLyrics> =
    Either.catch { request() }
        .mapLeft { error ->
            AppError.Source.ProviderFailure(
                sourceId = source.name,
                message = error.message ?: "Lyrics request failed",
                cause = error,
            )
        }
