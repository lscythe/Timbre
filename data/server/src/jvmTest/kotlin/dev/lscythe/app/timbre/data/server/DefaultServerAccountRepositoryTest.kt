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
import dev.lscythe.app.timbre.core.database.DatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerType
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty as shouldMapBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class DefaultServerAccountRepositoryTest :
    FunSpec({
        test("creates account, normalizes URL, and stores password in SecureCredentialStore") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 10_000L },
                        idGenerator = { "acct-1" },
                    )

                val saved =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "  Home Navidrome  ",
                                baseUrl = "  https://music.example.com/sub/rest/  ",
                                username = "  alice  ",
                                password = "s3cr3t-password",
                                isLegacyAuthEnabled = false,
                                isEnabled = true,
                            ),
                        )
                        .shouldBeRight()

                saved.id shouldBe ServerAccountId("acct-1")
                saved.sourceId shouldBe SourceId("builtin.opensubsonic.acct-1")
                saved.credentialId shouldBe CredentialId("server:acct-1")
                saved.serverType shouldBe ServerType.OPENSUBSONIC
                saved.displayName shouldBe "Home Navidrome"
                saved.baseUrl shouldBe "https://music.example.com/sub"
                saved.username shouldBe "alice"
                saved.isEnabled shouldBe true
                saved.isLegacyAuthEnabled shouldBe false
                saved.createdAtEpochMs shouldBe 10_000L
                saved.lastSyncedAtEpochMs shouldBe null
                saved.lastSyncError shouldBe null
                saved.trackCount shouldBe 0

                repo.readPassword(saved.credentialId).shouldBeRight() shouldBe "s3cr3t-password"
                repo.observeAccounts().first().shouldContainExactly(saved)
                repo.listAccounts().shouldBeRight().shouldContainExactly(saved)
                repo.getAccount(saved.id).shouldBeRight() shouldBe saved
            }
        }

        test("rejects invalid drafts and non-existent edit IDs") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        idGenerator = { "acct-1" },
                    )

                repo
                    .saveAccount(
                        ServerAccountDraft(
                            displayName = "   ",
                            baseUrl = "https://music.example.com",
                            username = "alice",
                            password = "secret",
                        ),
                    )
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.ProviderFailure>()

                repo
                    .saveAccount(
                        ServerAccountDraft(
                            displayName = "Navidrome",
                            baseUrl = "https://music.example.com",
                            username = "  ",
                            password = "secret",
                        ),
                    )
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.ProviderFailure>()

                repo
                    .saveAccount(
                        ServerAccountDraft(
                            displayName = "Navidrome",
                            baseUrl = "ftp://invalid.example.com",
                            username = "alice",
                            password = "secret",
                        ),
                    )
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.ProviderFailure>()

                repo
                    .saveAccount(
                        ServerAccountDraft(
                            displayName = "Navidrome",
                            baseUrl = "https://music.example.com",
                            username = "alice",
                            password = "   ",
                        ),
                    )
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.ProviderFailure>()

                repo
                    .saveAccount(
                        ServerAccountDraft(
                            id = ServerAccountId("missing-id"),
                            displayName = "Navidrome",
                            baseUrl = "https://music.example.com",
                            username = "alice",
                            password = "secret",
                        ),
                    )
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.NotFound>()

                repo.listAccounts().shouldBeRight().shouldBeEmpty()
                credentials.snapshot().shouldMapBeEmpty()
            }
        }

        test("editing keeps stored password when blank and updates password when non-blank") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 5_000L },
                        idGenerator = { "acct-edit" },
                    )

                val created =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Home",
                                baseUrl = "https://music.example.com",
                                username = "alice",
                                password = "initial-password",
                            ),
                        )
                        .shouldBeRight()
                repo
                    .recordSyncSuccess(created.id, trackCount = 42, syncedAtEpochMs = 8_000L)
                    .shouldBeRight()

                val editedKeepingPassword =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                id = created.id,
                                displayName = "Home Studio",
                                baseUrl = "https://studio.example.com/rest",
                                username = "alice2",
                                password = "   ",
                                isLegacyAuthEnabled = true,
                                isEnabled = true,
                            ),
                        )
                        .shouldBeRight()

                editedKeepingPassword.displayName shouldBe "Home Studio"
                editedKeepingPassword.baseUrl shouldBe "https://studio.example.com"
                editedKeepingPassword.username shouldBe "alice2"
                editedKeepingPassword.isLegacyAuthEnabled shouldBe true
                editedKeepingPassword.createdAtEpochMs shouldBe 5_000L
                editedKeepingPassword.lastSyncedAtEpochMs shouldBe 8_000L
                editedKeepingPassword.trackCount shouldBe 42
                repo.readPassword(created.credentialId).shouldBeRight() shouldBe "initial-password"

                repo
                    .saveAccount(
                        ServerAccountDraft(
                            id = created.id,
                            displayName = "Home Studio",
                            baseUrl = "https://studio.example.com",
                            username = "alice2",
                            password = "rotated-password",
                            isLegacyAuthEnabled = false,
                        ),
                    )
                    .shouldBeRight()
                repo.readPassword(created.credentialId).shouldBeRight() shouldBe "rotated-password"
            }
        }

        test("toggles enabled, records sync success and failure, and deletes row with credential") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 1_000L },
                        idGenerator = { "acct-life" },
                    )

                val saved =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "NAS",
                                baseUrl = "https://nas.example.com",
                                username = "user",
                                password = "pass",
                            ),
                        )
                        .shouldBeRight()

                repo.setEnabled(saved.id, isEnabled = false).shouldBeRight()
                repo.getAccount(saved.id).shouldBeRight()?.isEnabled shouldBe false

                repo
                    .recordSyncSuccess(saved.id, trackCount = 128, syncedAtEpochMs = 4_000L)
                    .shouldBeRight()
                val afterSuccess = repo.getAccount(saved.id).shouldBeRight().shouldNotBeNull()
                afterSuccess.trackCount shouldBe 128
                afterSuccess.lastSyncedAtEpochMs shouldBe 4_000L
                afterSuccess.lastSyncError shouldBe null

                repo
                    .recordSyncFailure(saved.id, errorMessage = "503 Service Unavailable")
                    .shouldBeRight()
                val afterFailure = repo.getAccount(saved.id).shouldBeRight().shouldNotBeNull()
                afterFailure.lastSyncError shouldBe "503 Service Unavailable"
                afterFailure.trackCount shouldBe 128
                afterFailure.lastSyncedAtEpochMs shouldBe 4_000L

                repo.deleteAccount(saved.id).shouldBeRight()
                repo.getAccount(saved.id).shouldBeRight() shouldBe null
                repo.observeAccounts().first().shouldBeEmpty()
                repo.readPassword(saved.credentialId).shouldBeRight() shouldBe null
                credentials.snapshot().shouldMapBeEmpty()
            }
        }

        test("preserves DB row when credential delete fails so retry avoids orphan secrets") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val credentials = InMemorySecureCredentialStore()
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = credentials,
                        dispatchers = testDispatchers(),
                        idGenerator = { "acct-retry" },
                    )

                val saved =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Retry NAS",
                                baseUrl = "https://nas.example.com",
                                username = "user",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()

                credentials.isDeleteFailing = true
                repo
                    .deleteAccount(saved.id)
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Storage.CredentialStoreFailure>()
                repo.getAccount(saved.id).shouldBeRight() shouldBe saved
                repo.readPassword(saved.credentialId).shouldBeRight() shouldBe "secret"

                credentials.isDeleteFailing = false
                repo.deleteAccount(saved.id).shouldBeRight()
                repo.getAccount(saved.id).shouldBeRight() shouldBe null
                credentials.snapshot().shouldMapBeEmpty()
            }
        }

        test("rolls back credential on DB write failure for both create and password rotation") {
            runTest {
                JvmDatabaseDriverFactory.inMemory().createDriver().use { driver ->
                    val database =
                        createTimbreDatabase(
                            object : DatabaseDriverFactory {
                                override fun createDriver() = driver
                            },
                        )
                    val credentials = InMemorySecureCredentialStore()
                    var nextId = 1
                    val repo =
                        DefaultServerAccountRepository(
                            database = database,
                            credentialStore = credentials,
                            dispatchers = testDispatchers(),
                            idGenerator = { "acct-${nextId++}" },
                        )

                    val existing =
                        repo
                            .saveAccount(
                                ServerAccountDraft(
                                    displayName = "Existing",
                                    baseUrl = "https://nas.example.com",
                                    username = "alice",
                                    password = "original-password",
                                ),
                            )
                            .shouldBeRight()

                    // Abort all subsequent writes to server_account via SQLite trigger.
                    driver.execute(
                        identifier = null,
                        sql =
                            "CREATE TRIGGER block_server_writes BEFORE INSERT ON server_account " +
                                "BEGIN SELECT RAISE(ABORT, 'simulated disk full'); END;",
                        parameters = 0,
                    )

                    // New account create fails DB write -> newly saved credential is deleted.
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "New Failing",
                                baseUrl = "https://new.example.com",
                                username = "bob",
                                password = "bob-password",
                            ),
                        )
                        .shouldBeLeft()
                        .shouldBeInstanceOf<AppError.Storage.DatabaseFailure>()
                    repo.readPassword(CredentialId("server:acct-2")).shouldBeRight() shouldBe null

                    // Editing existing account with new password fails DB write -> old password
                    // restored.
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                id = existing.id,
                                displayName = "Existing Updated",
                                baseUrl = "https://nas.example.com",
                                username = "alice",
                                password = "rotated-but-failed",
                            ),
                        )
                        .shouldBeLeft()
                        .shouldBeInstanceOf<AppError.Storage.DatabaseFailure>()
                    repo.readPassword(existing.credentialId).shouldBeRight() shouldBe
                        "original-password"
                }
            }
        }
    })
