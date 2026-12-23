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

package dev.lscythe.app.timbre.feature.settings.hub

import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class SourcePreferenceActionTest :
    FunSpec({
        val a = SourceId("a")
        val b = SourceId("b")
        val c = SourceId("c")

        fun saved(order: List<SourceId>): TimbreSettings {
            val settings = TimbreSettings()
            return settings.copy(
                audioQuality = settings.audioQuality.copy(providerOrder = order),
            )
        }

        fun TimbreSettings.move(
            sourceId: SourceId,
            offset: Int,
            servers: List<SourceId>,
        ): TimbreSettings =
            applyPreferenceAction(
                this,
                SettingsPreferenceAction.MoveSource(sourceId, offset, servers),
            )

        test("two quick moves both count even when the screen has not redrawn") {
            val drawn = listOf(a, b, c)

            val moved = saved(drawn).move(a, 1, drawn).move(a, 1, drawn)

            moved.audioQuality.providerOrder.shouldContainExactly(b, c, a)
        }

        test("a newly added server moves from the place the screen shows it in") {
            val moved = saved(listOf(b, a)).move(c, -1, listOf(a, b, c))

            moved.audioQuality.providerOrder.shouldContainExactly(b, c, a)
        }

        test("a removed server left in the saved order does not break moving") {
            val moved = saved(listOf(a, SourceId("gone"), b)).move(a, 1, listOf(a, b))

            moved.audioQuality.providerOrder.shouldContainExactly(b, a)
        }

        test("a move past either end or of an unknown server changes nothing") {
            val settings = saved(listOf(b, a))

            settings.move(b, -1, listOf(a, b)) shouldBe settings
            settings.move(a, 1, listOf(a, b)) shouldBe settings
            settings.move(c, 1, listOf(a, b)) shouldBe settings
        }

        test("selects the song preference") {
            val updated =
                applyPreferenceAction(
                    TimbreSettings(),
                    SettingsPreferenceAction.SelectSongPreference(SongPreference.BEST_QUALITY),
                )

            updated.audioQuality.songPreference shouldBe SongPreference.BEST_QUALITY
        }

        test("selects the plain http policy") {
            val updated =
                applyPreferenceAction(
                    TimbreSettings(),
                    SettingsPreferenceAction.SelectPlainHttpPolicy(PlainHttpPolicy.ANY_SERVER),
                )

            updated.plainHttpPolicy shouldBe PlainHttpPolicy.ANY_SERVER
        }

        test("refusing plain http blocks the server and allowing it unblocks only that one") {
            val first = ServerAccountId("first")
            val second = ServerAccountId("second")
            val settings = TimbreSettings(plainHttpBlockedServerIds = setOf(first))

            val refused =
                applyPreferenceAction(
                    settings,
                    SettingsPreferenceAction.SetPlainHttpAllowed(second, isAllowed = false),
                )
            val allowed =
                applyPreferenceAction(
                    refused,
                    SettingsPreferenceAction.SetPlainHttpAllowed(first, isAllowed = true),
                )

            refused.plainHttpBlockedServerIds shouldBe setOf(first, second)
            allowed.plainHttpBlockedServerIds shouldBe setOf(second)
        }
    })
