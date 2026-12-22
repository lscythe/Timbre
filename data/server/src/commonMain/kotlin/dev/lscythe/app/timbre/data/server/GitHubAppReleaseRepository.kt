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

package dev.lscythe.app.timbre.data.server

import arrow.core.Either
import arrow.core.left
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.domain.server.AppRelease
import dev.lscythe.app.timbre.domain.server.AppReleaseRepository
import dev.lscythe.app.timbre.domain.server.UpdateCheckResult
import dev.lscythe.app.timbre.domain.server.isNewerReleaseVersion
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val RELEASES_URL = "https://api.github.com/repos/lscythe/Timbre/releases"
private const val GITHUB_ACCEPT_HEADER = "application/vnd.github+json"
private const val TIMBRE_USER_AGENT = "Timbre"
private val ReleaseJson = Json { ignoreUnknownKeys = true }

class GitHubAppReleaseRepository(
    private val httpClient: HttpClient,
) : AppReleaseRepository {
    override suspend fun fetchReleases(limit: Int): Either<AppError, List<AppRelease>> {
        val safeLimit = limit.coerceAtLeast(1)
        val response =
            Either.catch {
                    httpClient.get("$RELEASES_URL?per_page=$safeLimit") {
                        header(HttpHeaders.Accept, GITHUB_ACCEPT_HEADER)
                        header(HttpHeaders.UserAgent, TIMBRE_USER_AGENT)
                    }
                }
                .fold(
                    ifLeft = { error ->
                        if (error is CancellationException) throw error
                        return AppError.Unexpected(
                                message = "Failed to reach GitHub releases",
                                cause = error,
                            )
                            .left()
                    },
                    ifRight = { it },
                )

        if (!response.status.isSuccess()) {
            return AppError.Unexpected(
                    message = "GitHub releases returned HTTP ${response.status.value}",
                )
                .left()
        }

        return Either.catch {
                val rawBody = response.bodyAsText()
                ReleaseJson.decodeFromString<List<GitHubReleaseDto>>(rawBody)
                    .map(GitHubReleaseDto::toDomain)
            }
            .mapLeft { error ->
                if (error is CancellationException) throw error
                AppError.Unexpected(
                    message = "Failed to parse GitHub releases",
                    cause = error,
                )
            }
    }

    override suspend fun checkForUpdate(
        currentVersion: String,
    ): Either<AppError, UpdateCheckResult> =
        fetchReleases().map { releases ->
            val candidate =
                releases.firstOrNull { !it.isPrerelease }
                    ?: releases.firstOrNull()
                    ?: return@map UpdateCheckResult.UpToDate
            if (isNewerReleaseVersion(candidate.tagName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(candidate)
            } else {
                UpdateCheckResult.UpToDate
            }
        }
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("prerelease") val isPrerelease: Boolean = false,
) {
    fun toDomain(): AppRelease =
        AppRelease(
            tagName = tagName,
            name = name?.takeIf(String::isNotBlank) ?: tagName,
            body = body.orEmpty(),
            htmlUrl = htmlUrl,
            publishedAtIso = publishedAt.orEmpty(),
            isPrerelease = isPrerelease,
        )
}
