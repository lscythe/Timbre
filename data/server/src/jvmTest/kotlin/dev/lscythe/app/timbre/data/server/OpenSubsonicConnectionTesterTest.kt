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

import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerConnectionInfo
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.source.jellyfin.JellyfinEndpoints
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicEndpoints
import dev.lscythe.app.timbre.source.plex.PlexEndpoints
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OpenSubsonicConnectionTesterTest :
    FunSpec({
        test("connects and saves a Jellyfin account that has no password") {
            runTest {
                val repo = accountRepository()
                val handler: MockRequestHandler = { request ->
                    when (request.url.encodedPath) {
                        JellyfinEndpoints.AUTH_BY_NAME_PATH ->
                            jsonResponse("""{"AccessToken":"tok","User":{"Id":"u-1"}}""")
                        JellyfinEndpoints.SYSTEM_INFO_PUBLIC_PATH ->
                            jsonResponse(
                                """{"Version":"10.10.3","ProductName":"Jellyfin Server"}""",
                            )
                        else -> respond(content = "", status = HttpStatusCode.NotFound)
                    }
                }
                val draft =
                    ServerAccountDraft(
                        serverType = ServerType.JELLYFIN,
                        displayName = "Home Jellyfin",
                        baseUrl = "https://jf.example.com/",
                        username = "alice",
                        password = null,
                    )

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        val tester =
                            OpenSubsonicConnectionTester(
                                httpClient = httpClient,
                                serverAccountRepository = repo,
                                connectionPolicy = testConnectionPolicy(),
                            )
                        val expected =
                            ServerConnectionInfo(
                                serverType = "Jellyfin Server",
                                serverVersion = "10.10.3",
                                apiVersion = null,
                                isOpenSubsonic = false,
                            )
                        tester.testConnection(draft).shouldBeRight() shouldBe expected

                        val saved = repo.saveAccount(draft).shouldBeRight()
                        val reloaded = repo.getAccount(saved.id).shouldBeRight().shouldNotBeNull()
                        reloaded.serverType shouldBe ServerType.JELLYFIN
                        reloaded.baseUrl shouldBe "https://jf.example.com"
                        tester.testConnection(draft.copy(id = saved.id)).shouldBeRight() shouldBe
                            expected
                    }
            }
        }

        test("connects and saves a Plex account and reuses its stored token") {
            runTest {
                val repo = accountRepository()
                val observedTokens = mutableListOf<String?>()
                val handler: MockRequestHandler = { request ->
                    if (request.url.encodedPath == PlexEndpoints.IDENTITY_PATH) {
                        observedTokens += request.headers[PlexEndpoints.TOKEN_HEADER]
                        jsonResponse(
                            """{"MediaContainer":{"friendlyName":"Home","version":"1.41.0"}}""",
                        )
                    } else {
                        respond(content = "", status = HttpStatusCode.NotFound)
                    }
                }
                val draft =
                    ServerAccountDraft(
                        serverType = ServerType.PLEX,
                        displayName = "Home Plex",
                        baseUrl = "https://pms.example.com:32400/",
                        username = "token",
                        password = "plex-token",
                    )

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        val tester =
                            OpenSubsonicConnectionTester(
                                httpClient = httpClient,
                                serverAccountRepository = repo,
                                connectionPolicy = testConnectionPolicy(),
                            )
                        val expected =
                            ServerConnectionInfo(
                                serverType = "Plex (Home)",
                                serverVersion = "1.41.0",
                                apiVersion = null,
                                isOpenSubsonic = false,
                            )
                        tester.testConnection(draft).shouldBeRight() shouldBe expected

                        val saved = repo.saveAccount(draft).shouldBeRight()
                        val reloaded = repo.getAccount(saved.id).shouldBeRight().shouldNotBeNull()
                        reloaded.serverType shouldBe ServerType.PLEX
                        tester
                            .testConnection(draft.copy(id = saved.id, password = null))
                            .shouldBeRight() shouldBe expected

                        observedTokens shouldBe listOf("plex-token", "plex-token")
                    }
            }
        }

        test("refuses a disallowed plain HTTP address without making any request") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = InMemorySecureCredentialStore(),
                        dispatchers = testDispatchers(),
                    )
                var requestCount = 0
                val handler: MockRequestHandler = {
                    requestCount += 1
                    respond(content = "", status = HttpStatusCode.OK)
                }

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        OpenSubsonicConnectionTester(
                                httpClient = httpClient,
                                serverAccountRepository = repo,
                                connectionPolicy = testConnectionPolicy(),
                            )
                            .testConnection(
                                ServerAccountDraft(
                                    displayName = "Public",
                                    baseUrl = "http://music.example.com",
                                    username = "alice",
                                    password = "sesame",
                                    isPlainHttpConfirmed = true,
                                ),
                            )
                            .shouldBeLeft()
                            .shouldBeInstanceOf<AppError.Source.ConnectionBlocked>()

                        requestCount shouldBe 0
                    }
            }
        }

        test("tests new draft and reads stored password for null or whitespace edit password") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        idGenerator = { "acct-test" },
                    )
                val observedTokens = mutableListOf<String?>()
                val observedLegacyParams = mutableListOf<String?>()
                val handler: MockRequestHandler = { request ->
                    if (request.url.encodedPath == OpenSubsonicEndpoints.PING_PATH) {
                        observedTokens += request.url.parameters["t"]
                        observedLegacyParams += request.url.parameters["p"]
                        jsonResponse(
                            """
                            {
                              "subsonic-response": {
                                "status": "ok",
                                "version": "1.16.1",
                                "type": "navidrome",
                                "serverVersion": "0.53.3",
                                "openSubsonic": true
                              }
                            }
                            """
                                .trimIndent(),
                        )
                    } else if (
                        request.url.encodedPath == OpenSubsonicEndpoints.GET_EXTENSIONS_PATH
                    ) {
                        jsonResponse(
                            """
                            {
                              "subsonic-response": {
                                "status": "ok",
                                "version": "1.16.1",
                                "openSubsonicExtensions": []
                              }
                            }
                            """
                                .trimIndent(),
                        )
                    } else {
                        respond(content = "", status = HttpStatusCode.NotFound)
                    }
                }

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        val tester =
                            OpenSubsonicConnectionTester(
                                httpClient = httpClient,
                                serverAccountRepository = repo,
                                connectionPolicy = testConnectionPolicy(),
                                saltGenerator = { "c19b2d" },
                            )

                        val draft =
                            ServerAccountDraft(
                                displayName = "Home Navidrome",
                                baseUrl = "https://music.example.com/",
                                username = "alice",
                                password = "sesame",
                            )
                        tester.testConnection(draft).shouldBeRight() shouldBe
                            ServerConnectionInfo(
                                serverType = "navidrome",
                                serverVersion = "0.53.3",
                                apiVersion = "1.16.1",
                                isOpenSubsonic = true,
                            )

                        val saved = repo.saveAccount(draft).shouldBeRight()
                        tester
                            .testConnection(
                                ServerAccountDraft(
                                    id = saved.id,
                                    displayName = "Home Navidrome Renamed",
                                    baseUrl = "https://music.example.com/rest",
                                    username = "alice",
                                    password = null,
                                ),
                            )
                            .shouldBeRight()

                        tester
                            .testConnection(
                                ServerAccountDraft(
                                    id = saved.id,
                                    displayName = "Home Navidrome Whitespace",
                                    baseUrl = "https://music.example.com",
                                    username = "alice",
                                    password = "   ",
                                ),
                            )
                            .shouldBeRight()

                        tester
                            .testConnection(
                                ServerAccountDraft(
                                    id = saved.id,
                                    displayName = "Legacy Auth Test",
                                    baseUrl = "https://music.example.com",
                                    username = "alice",
                                    password = null,
                                    isLegacyAuthEnabled = true,
                                ),
                            )
                            .shouldBeRight()

                        observedTokens shouldBe
                            listOf(
                                "26719a1196d2a940705a59634eb18eab",
                                "26719a1196d2a940705a59634eb18eab",
                                "26719a1196d2a940705a59634eb18eab",
                                null,
                            )
                        observedLegacyParams[3].shouldNotBeNull() shouldStartWith "enc:"
                    }
            }
        }

        test("handles missing edit ID, missing stored credential, and unauthorized responses") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        idGenerator = { "acct-missing-cred" },
                    )
                val handler: MockRequestHandler = {
                    jsonResponse(
                        """
                        {
                          "subsonic-response": {
                            "status": "failed",
                            "version": "1.16.1",
                            "error": {"code": 40, "message": "Wrong username or password"}
                          }
                        }
                        """
                            .trimIndent(),
                    )
                }

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        val tester =
                            OpenSubsonicConnectionTester(
                                httpClient = httpClient,
                                serverAccountRepository = repo,
                                connectionPolicy = testConnectionPolicy(),
                                saltGenerator = { "c19b2d" },
                            )

                        // New draft with null password fails with authorization required.
                        tester
                            .testConnection(
                                ServerAccountDraft(
                                    displayName = "Home",
                                    baseUrl = "https://music.example.com",
                                    username = "alice",
                                    password = null,
                                ),
                            )
                            .shouldBeLeft()
                            .shouldBeInstanceOf<AppError.Source.ProviderFailure>()
                            .isAuthorizationRequired shouldBe true

                        // Non-existent edit ID returns NotFound.
                        tester
                            .testConnection(
                                ServerAccountDraft(
                                    id = ServerAccountId("does-not-exist"),
                                    displayName = "Home",
                                    baseUrl = "https://music.example.com",
                                    username = "alice",
                                    password = null,
                                ),
                            )
                            .shouldBeLeft()
                            .shouldBeInstanceOf<AppError.Source.NotFound>()

                        // Existing edit account whose credential was removed returns auth required.
                        val saved =
                            repo
                                .saveAccount(
                                    ServerAccountDraft(
                                        displayName = "Orphaned Secret",
                                        baseUrl = "https://music.example.com",
                                        username = "alice",
                                        password = "secret",
                                    ),
                                )
                                .shouldBeRight()
                        credentials.delete(saved.credentialId).shouldBeRight()
                        tester
                            .testConnection(
                                ServerAccountDraft(
                                    id = saved.id,
                                    displayName = "Orphaned Secret",
                                    baseUrl = "https://music.example.com",
                                    username = "alice",
                                    password = null,
                                ),
                            )
                            .shouldBeLeft()
                            .shouldBeInstanceOf<AppError.Source.ProviderFailure>()
                            .isAuthorizationRequired shouldBe true

                        // Subsonic code 40 maps to auth required failure.
                        val authFailure =
                            tester
                                .testConnection(
                                    ServerAccountDraft(
                                        displayName = "Home",
                                        baseUrl = "https://music.example.com",
                                        username = "alice",
                                        password = "wrong",
                                    ),
                                )
                                .shouldBeLeft()
                                .shouldBeInstanceOf<AppError.Source.ProviderFailure>()
                        authFailure.isAuthorizationRequired shouldBe true
                        authFailure.message shouldBe "Wrong username or password"
                    }
            }
        }
    })

private fun TestScope.accountRepository() =
    DefaultServerAccountRepository(
        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
        credentialStore = InMemorySecureCredentialStore(),
        dispatchers = testDispatchers(),
    )
