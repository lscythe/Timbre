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
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.domain.server.UpdateCheckResult
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest

private const val SAMPLE_RELEASES_JSON =
    """
    [
      {
        "tag_name": "v1.2.0-beta1",
        "name": "Timbre 1.2.0 Beta",
        "body": "Preview build",
        "html_url": "https://github.com/lscythe/Timbre/releases/tag/v1.2.0-beta1",
        "published_at": "2026-12-21T10:00:00Z",
        "prerelease": true
      },
      {
        "tag_name": "v1.1.0",
        "name": "Timbre 1.1.0",
        "body": "Bug fixes and improvements",
        "html_url": "https://github.com/lscythe/Timbre/releases/tag/v1.1.0",
        "published_at": "2026-12-20T09:00:00Z",
        "prerelease": false
      }
    ]
    """

class GitHubAppReleaseRepositoryTest :
    FunSpec({
        test("fetches and parses releases from GitHub") {
            runTest {
                HttpClient(
                        MockEngine {
                            respond(
                                content = SAMPLE_RELEASES_JSON,
                                status = HttpStatusCode.OK,
                                headers =
                                    headersOf(
                                        HttpHeaders.ContentType,
                                        ContentType.Application.Json.toString(),
                                    ),
                            )
                        },
                    )
                    .use { client ->
                        val result = GitHubAppReleaseRepository(client).fetchReleases()
                        val releases = result.shouldBeInstanceOf<Either.Right<List<*>>>().value
                        releases shouldHaveSize 2
                    }
            }
        }

        test("reports update available when latest stable release is newer") {
            runTest {
                HttpClient(
                        MockEngine {
                            respond(
                                content = SAMPLE_RELEASES_JSON,
                                status = HttpStatusCode.OK,
                                headers =
                                    headersOf(
                                        HttpHeaders.ContentType,
                                        ContentType.Application.Json.toString(),
                                    ),
                            )
                        },
                    )
                    .use { client ->
                        val result = GitHubAppReleaseRepository(client).checkForUpdate("1.0")
                        val check =
                            result
                                .shouldBeInstanceOf<
                                    Either.Right<UpdateCheckResult.UpdateAvailable>,
                                >()
                                .value
                        check.release.tagName shouldBe "v1.1.0"
                    }
            }
        }

        test("reports up to date when current version matches latest stable release") {
            runTest {
                HttpClient(
                        MockEngine {
                            respond(
                                content = SAMPLE_RELEASES_JSON,
                                status = HttpStatusCode.OK,
                                headers =
                                    headersOf(
                                        HttpHeaders.ContentType,
                                        ContentType.Application.Json.toString(),
                                    ),
                            )
                        },
                    )
                    .use { client ->
                        val result = GitHubAppReleaseRepository(client).checkForUpdate("1.1.0")
                        result.shouldBeInstanceOf<Either.Right<UpdateCheckResult.UpToDate>>()
                    }
            }
        }

        test("returns error on non-success response") {
            runTest {
                HttpClient(
                        MockEngine {
                            respond(
                                content = "rate limited",
                                status = HttpStatusCode.TooManyRequests,
                            )
                        },
                    )
                    .use { client ->
                        val result = GitHubAppReleaseRepository(client).fetchReleases()
                        val error =
                            result.shouldBeInstanceOf<Either.Left<AppError.Unexpected>>().value
                        error.message shouldBe "GitHub releases returned HTTP 429"
                    }
            }
        }
    })
