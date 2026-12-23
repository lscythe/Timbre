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

import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private val Server = ServerAccountId("srv-1")

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsServerConnectionPolicyTest :
    FunSpec({
        test("allows plain HTTP at home and refuses it elsewhere even when confirmed") {
            runTest {
                val policy = testConnectionPolicy()

                policy.check(Server, "http://192.168.1.40").shouldBeRight()
                policy.check(Server, "https://music.example.com").shouldBeRight()
                val refused =
                    policy
                        .check(
                            serverId = Server,
                            baseUrl = "http://alice:sesame@music.example.com",
                            isPlainHttpConfirmed = true,
                        )
                        .shouldBeLeft()

                refused.message shouldBe
                    "Plain HTTP is not allowed for this address. " +
                        "Change it in Settings, Sources, or use https."
                refused.message shouldNotContain "sesame"
            }
        }

        test("refuses a blocked server unless the connection is confirmed") {
            runTest {
                val settings =
                    TimbreSettings(
                        plainHttpPolicy = PlainHttpPolicy.ANY_SERVER,
                        plainHttpBlockedServerIds = setOf(Server),
                    )
                val policy = testConnectionPolicy(InMemorySettingsDataStore(settings))
                val url = "http://music.example.com"

                policy.check(Server, url).shouldBeLeft().message shouldBe
                    "Plain HTTP is not allowed for this server. " +
                        "Change it in Settings, Sources, or use https."
                policy.check(Server, url, isPlainHttpConfirmed = true).shouldBeRight()
                policy.check(ServerAccountId("srv-2"), url).shouldBeRight()
                policy.check(null, url).shouldBeRight()
                policy.check(Server, "https://music.example.com").shouldBeRight()
            }
        }

        test("refuses plain HTTP but allows https when settings cannot be read") {
            runTest {
                val store = InMemorySettingsDataStore()
                store.isReadFailing = true
                val policy = testConnectionPolicy(store)

                policy.check(Server, "http://192.168.1.40").shouldBeLeft()
                policy.check(Server, "https://music.example.com").shouldBeRight()
            }
        }

        test("reports only plain HTTP setting changes and recovers from read errors") {
            runTest {
                val store = InMemorySettingsDataStore()
                store.readFailuresLeft = 1
                val policy = testConnectionPolicy(store)
                var changeCount = 0
                backgroundScope.launch { policy.changes.collect { changeCount += 1 } }
                runCurrent()
                changeCount shouldBe 1

                advanceTimeBy(2_000L)
                runCurrent()
                changeCount shouldBe 2

                store.updateData { it.copy(themeMode = ThemeMode.DARK) }
                runCurrent()
                changeCount shouldBe 2

                store.updateData { it.copy(plainHttpPolicy = PlainHttpPolicy.NEVER) }
                runCurrent()
                changeCount shouldBe 3

                store.updateData { it.copy(plainHttpBlockedServerIds = setOf(Server)) }
                runCurrent()
                changeCount shouldBe 4
            }
        }
    })
