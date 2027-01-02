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
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.data.lyrics.LyricsFormat
import dev.lscythe.app.timbre.data.lyrics.parseLyricsfile
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlin.math.abs
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val SEARCH_URL = "https://lrclib.net/api/search"
private const val DURATION_TOLERANCE_SECONDS = 3
private const val NO_LYRICS_RANK = 3

@Serializable
private data class LrclibEntry(
    val duration: Double = 0.0,
    @SerialName("instrumental") val isInstrumental: Boolean = false,
    val hasWordSync: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
    val lyricsfile: String? = null,
) {
    val rank: Int
        get() =
            when {
                hasWordSync && !lyricsfile.isNullOrBlank() -> 0
                !syncedLyrics.isNullOrBlank() -> 1
                !plainLyrics.isNullOrBlank() -> 2
                else -> NO_LYRICS_RANK
            }

    fun toLyrics(): ProviderLyrics {
        val words = lyricsfile?.takeIf { hasWordSync && parseLyricsfile(it).isNotEmpty() }
        return when {
            words != null -> ProviderLyrics.Found(LyricsFormat.LYRICSFILE, words)
            !syncedLyrics.isNullOrBlank() -> ProviderLyrics.Found(LyricsFormat.LRC, syncedLyrics)
            !plainLyrics.isNullOrBlank() -> ProviderLyrics.Found(LyricsFormat.PLAIN, plainLyrics)
            isInstrumental -> ProviderLyrics.Instrumental
            else -> ProviderLyrics.NotFound
        }
    }
}

class LrclibProvider(private val httpClient: HttpClient) : LyricsProvider {
    override val source = LyricsSource.LRCLIB

    override suspend fun fetch(
        query: LyricsQuery,
        etag: String?,
    ): Either<AppError, ProviderLyrics> = attempt {
        val response =
            lyricsRequest(httpClient, SEARCH_URL) {
                parameter("artist_name", query.artist)
                parameter("track_name", query.title)
            }
        if (response.status == HttpStatusCode.NotFound) return@attempt ProviderLyrics.NotFound
        check(response.status.isSuccess()) { "LRCLIB answered ${response.status}" }
        TimbreNetworkJson.decodeFromString<List<LrclibEntry>>(response.bodyAsText())
            .bestFor(query.durationSeconds)
    }

    private fun List<LrclibEntry>.bestFor(durationSeconds: Long): ProviderLyrics =
        filter { entry ->
                durationSeconds == 0L ||
                    abs(entry.duration - durationSeconds) <= DURATION_TOLERANCE_SECONDS
            }
            .filter { entry -> entry.rank < NO_LYRICS_RANK || entry.isInstrumental }
            .minWithOrNull(
                compareBy<LrclibEntry> { it.rank }.thenBy { abs(it.duration - durationSeconds) },
            )
            ?.toLyrics() ?: ProviderLyrics.NotFound
}
