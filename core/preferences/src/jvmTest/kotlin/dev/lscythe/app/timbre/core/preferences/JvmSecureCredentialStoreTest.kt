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

package dev.lscythe.app.timbre.core.preferences

import dev.lscythe.app.timbre.core.model.CredentialId
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class JvmSecureCredentialStoreTest :
    FunSpec({
        test("saves encrypted secret on disk, reads it back, overwrites, and deletes") {
            val dispatcher = StandardTestDispatcher()
            runTest(dispatcher) {
                val storeDir = Files.createTempDirectory("timbre-cred-test").toFile()
                val store = JvmSecureCredentialStore(storeDir = storeDir, ioDispatcher = dispatcher)
                val id = CredentialId("opensubsonic://nas.local")
                val secret = "super-secret-subsonic-token-123"

                store.read(id).shouldBeRight() shouldBe null
                store.save(id, secret).shouldBeRight()

                val encryptedFiles =
                    storeDir.listFiles().orEmpty().filter { it.name.endsWith(".bin") }
                encryptedFiles.size shouldBe 1
                encryptedFiles.single().readBytes().decodeToString() shouldNotContain secret

                store.read(id).shouldBeRight() shouldBe secret

                store.save(id, "rotated-token-456").shouldBeRight()
                store.read(id).shouldBeRight() shouldBe "rotated-token-456"

                store.delete(id).shouldBeRight()
                store.read(id).shouldBeRight() shouldBe null
            }
        }

        test("master key file is readable and writable by the owner only") {
            val dispatcher = StandardTestDispatcher()
            runTest(dispatcher) {
                val storeDir = Files.createTempDirectory("timbre-cred-perm-test").toFile()
                val store = JvmSecureCredentialStore(storeDir = storeDir, ioDispatcher = dispatcher)

                store.save(CredentialId("opensubsonic://nas.local"), "secret").shouldBeRight()

                val permissions =
                    Files.getPosixFilePermissions(File(storeDir, ".master.key").toPath())
                permissions shouldBe
                    setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
            }
        }
    })
