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

package dev.lscythe.app.timbre.feature.settings.sources

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_sources_link_config_unsupported
import dev.lscythe.app.timbre.core.model.ServerAccountId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class UpcomingSourceFeaturesTest :
    FunSpec({
        val a = ServerAccountId("a")
        val b = ServerAccountId("b")
        val c = ServerAccountId("c")

        test("moves a source up or down within the current list and stops at the ends") {
            val features = UpcomingSourceFeatures()

            features.moveSource(c, offset = -1, currentOrder = listOf(a, b, c))
            features.state.value.sourceOrder.shouldContainExactly(a, c, b)

            features.moveSource(a, offset = -1, currentOrder = listOf(a, c, b))
            features.state.value.sourceOrder.shouldContainExactly(a, c, b)
        }

        test("remembers the song preference, plain http policy and per-server http choice") {
            val features = UpcomingSourceFeatures()

            features.selectSongPreference(SongPreference.ON_PHONE)
            features.selectPlainHttpPolicy(PlainHttpPolicy.ANY_SERVER)
            features.setPlainHttpAllowed(a, isAllowed = false)

            features.state.value.songPreference shouldBe SongPreference.ON_PHONE
            features.state.value.plainHttpPolicy shouldBe PlainHttpPolicy.ANY_SERVER
            features.state.value.isPlainHttpAllowed(a) shouldBe false
            features.state.value.isPlainHttpAllowed(b) shouldBe true
        }

        test("says a config link can't be checked yet") {
            val features = UpcomingSourceFeatures()

            features.checkConfigLink("https://example.com/mopidy.json")

            features.state.value.linkCheckError shouldBe
                UiText.Resource(I18nRes.string.settings_sources_link_config_unsupported)
            features.state.value.linkedConfig shouldBe null
        }
    })
