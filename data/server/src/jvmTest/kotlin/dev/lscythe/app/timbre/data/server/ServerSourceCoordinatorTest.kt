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

import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicEndpoints
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicMusicSource
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ServerSourceCoordinatorTest :
    FunSpec({
        test(
            "emits OpenSubsonicMusicSource for enabled accounts and removes on disable or delete",
        ) {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        idGenerator = { "srv-42" },
                    )
                val handler: MockRequestHandler = {
                    respond(content = "", status = HttpStatusCode.OK)
                }

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        val coordinator =
                            ServerSourceCoordinator(
                                serverAccountRepository = repo,
                                httpClient = httpClient,
                                scope = backgroundScope,
                                connectionPolicy = testConnectionPolicy(),
                                saltGenerator = { "c19b2d" },
                            )

                        coordinator.sources.value.shouldBeEmpty()

                        val saved =
                            repo
                                .saveAccount(
                                    ServerAccountDraft(
                                        displayName = "Home Navidrome",
                                        baseUrl = "https://music.example.com/sub/",
                                        username = "alice",
                                        password = "sesame",
                                    ),
                                )
                                .shouldBeRight()
                        coordinator.syncNow()

                        val activeSources = coordinator.sources.value
                        activeSources.shouldHaveSize(1)
                        val musicSource = activeSources.single()
                        musicSource.shouldBeInstanceOf<OpenSubsonicMusicSource>()
                        musicSource.manifest.id shouldBe "builtin.opensubsonic.srv-42"
                        musicSource.manifest.name shouldBe "Home Navidrome"

                        val coverUrl =
                            coordinator
                                .resolveCoverArtUrl(
                                    accountId = saved.id.value,
                                    coverArtId = "al-99",
                                    sizePx = 512,
                                )
                                .shouldNotBeNull()
                        val parsed = Url(coverUrl)
                        parsed.encodedPath shouldBe
                            "/sub${OpenSubsonicEndpoints.GET_COVER_ART_PATH}"
                        parsed.parameters["id"] shouldBe "al-99"
                        parsed.parameters["size"] shouldBe "512"
                        parsed.parameters["u"] shouldBe "alice"
                        parsed.parameters["s"] shouldBe "c19b2d"
                        parsed.parameters["t"] shouldBe "26719a1196d2a940705a59634eb18eab"

                        val unsizedCoverUrl =
                            coordinator
                                .resolveCoverArtUrl(
                                    accountId = saved.id.value,
                                    coverArtId = "al-99",
                                    sizePx = 0,
                                )
                                .shouldNotBeNull()
                        unsizedCoverUrl shouldNotContain "size="

                        repo.setEnabled(saved.id, isEnabled = false).shouldBeRight()
                        coordinator.syncNow()
                        coordinator.sources.value.shouldBeEmpty()
                        coordinator.resolveCoverArtUrl(saved.id.value, "al-99", 512) shouldBe null

                        repo.setEnabled(saved.id, isEnabled = true).shouldBeRight()
                        coordinator.syncNow()
                        coordinator.sources.value.shouldHaveSize(1)

                        repo.deleteAccount(saved.id).shouldBeRight()
                        coordinator.syncNow()
                        coordinator.sources.value.shouldBeEmpty()
                        coordinator.resolveCoverArtUrl(saved.id.value, "al-99", 512) shouldBe null
                    }
            }
        }

        test("reactively observes accounts, reuses unchanged instances, and recreates on edit") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = InMemorySecureCredentialStore(),
                        dispatchers = testDispatchers(),
                        idGenerator = { "srv-react" },
                    )
                val handler: MockRequestHandler = {
                    respond(content = "", status = HttpStatusCode.OK)
                }

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        val coordinator =
                            ServerSourceCoordinator(
                                serverAccountRepository = repo,
                                httpClient = httpClient,
                                scope = backgroundScope,
                                connectionPolicy = testConnectionPolicy(),
                                saltGenerator = { "c19b2d" },
                            )

                        val saved =
                            repo
                                .saveAccount(
                                    ServerAccountDraft(
                                        displayName = "Reactive NAS",
                                        baseUrl = "https://nas.example.com",
                                        username = "alice",
                                        password = "sesame",
                                    ),
                                )
                                .shouldBeRight()

                        val initialSource = coordinator.sources.first { it.isNotEmpty() }.single()
                        initialSource.manifest.id shouldBe "builtin.opensubsonic.srv-react"

                        // Updating sync metadata alone reuses the existing OpenSubsonicMusicSource.
                        repo
                            .recordSyncSuccess(saved.id, trackCount = 50, syncedAtEpochMs = 9_000L)
                            .shouldBeRight()
                        runCurrent()
                        coordinator.syncNow()
                        coordinator.sources.value.single() shouldBeSameInstanceAs initialSource

                        // Changing connection config reactively recreates the source instance.
                        repo
                            .saveAccount(
                                ServerAccountDraft(
                                    id = saved.id,
                                    displayName = "Reactive NAS v2",
                                    baseUrl = "https://nas2.example.com",
                                    username = "alice",
                                    password = null,
                                ),
                            )
                            .shouldBeRight()
                        val recreatedSource =
                            coordinator.sources
                                .first { sources ->
                                    sources.singleOrNull()?.manifest?.name == "Reactive NAS v2"
                                }
                                .single()
                        recreatedSource shouldNotBeSameInstanceAs initialSource
                        recreatedSource.manifest.name shouldBe "Reactive NAS v2"
                    }
            }
        }

        test("publishes a plain HTTP source only while the connection policy allows it") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                var nextId = 1
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = InMemorySecureCredentialStore(),
                        dispatchers = testDispatchers(),
                        idGenerator = { "srv-${nextId++}" },
                    )
                val plain =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Plain",
                                baseUrl = "http://music.example.com",
                                username = "alice",
                                password = "sesame",
                            ),
                        )
                        .shouldBeRight()
                repo
                    .saveAccount(
                        ServerAccountDraft(
                            displayName = "Secure",
                            baseUrl = "https://music.example.com",
                            username = "alice",
                            password = "sesame",
                        ),
                    )
                    .shouldBeRight()
                val settings = InMemorySettingsDataStore()

                createTimbreHttpClient(MockEngine) {
                        addHandler { respond(content = "", status = HttpStatusCode.OK) }
                    }
                    .use { httpClient ->
                        val coordinator =
                            ServerSourceCoordinator(
                                serverAccountRepository = repo,
                                httpClient = httpClient,
                                scope = backgroundScope,
                                connectionPolicy = testConnectionPolicy(settings),
                            )
                        fun names() = coordinator.sources.value.map { it.manifest.name }.toSet()

                        coordinator.resolveCoverArtUrl(plain.id.value, "al-1", 0) shouldBe null
                        runCurrent()
                        names() shouldBe setOf("Secure")

                        settings.updateData {
                            it.copy(plainHttpPolicy = PlainHttpPolicy.ANY_SERVER)
                        }
                        runCurrent()
                        names() shouldBe setOf("Plain", "Secure")
                        coordinator.resolveCoverArtUrl(plain.id.value, "al-1", 0).shouldNotBeNull()

                        settings.updateData { it.copy(plainHttpBlockedServerIds = setOf(plain.id)) }
                        runCurrent()
                        names() shouldBe setOf("Secure")
                        coordinator.resolveCoverArtUrl(plain.id.value, "al-1", 0) shouldBe null
                    }
            }
        }

        test("keeps observing accounts after the account stream fails") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = InMemorySecureCredentialStore(),
                        dispatchers = testDispatchers(),
                        idGenerator = { "srv-retry" },
                    )
                val handler: MockRequestHandler = {
                    respond(content = "", status = HttpStatusCode.OK)
                }

                createTimbreHttpClient(MockEngine) { addHandler(handler) }
                    .use { httpClient ->
                        val coordinator =
                            ServerSourceCoordinator(
                                serverAccountRepository = FailingOnceAccountRepository(repo),
                                connectionPolicy = testConnectionPolicy(),
                                httpClient = httpClient,
                                scope = backgroundScope,
                            )
                        runCurrent()
                        repo
                            .saveAccount(
                                ServerAccountDraft(
                                    displayName = "Late NAS",
                                    baseUrl = "https://nas.example.com",
                                    username = "alice",
                                    password = "sesame",
                                ),
                            )
                            .shouldBeRight()

                        coordinator.sources
                            .first { sources -> sources.isNotEmpty() }
                            .single()
                            .manifest
                            .name shouldBe "Late NAS"
                    }
            }
        }
    })

private class FailingOnceAccountRepository(private val delegate: ServerAccountRepository) :
    ServerAccountRepository by delegate {
    private var hasFailed = false

    override fun observeAccounts(): Flow<List<ServerAccount>> = flow {
        if (!hasFailed) {
            hasFailed = true
            error("database closed")
        }
        emitAll(delegate.observeAccounts())
    }
}
