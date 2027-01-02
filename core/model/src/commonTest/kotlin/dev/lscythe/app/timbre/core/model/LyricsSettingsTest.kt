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

package dev.lscythe.app.timbre.core.model

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class LyricsSettingsTest :
    FunSpec({
        test("sources missing from the saved order go last and unavailable ones are dropped") {
            val settings =
                LyricsSettings(sourceOrder = listOf(LyricsSource.LRCLIB, LyricsSource.OWN))

            settings
                .orderedSources(
                    setOf(LyricsSource.OWN, LyricsSource.UNISON, LyricsSource.LRCLIB),
                )
                .shouldContainExactly(LyricsSource.LRCLIB, LyricsSource.OWN, LyricsSource.UNISON)
        }

        test("online sources stay unusable until online lookup is turned on") {
            listOf(null, false).forEach { consent ->
                val settings = LyricsSettings(isOnlineLookupEnabled = consent)

                settings.isUsable(LyricsSource.OWN) shouldBe true
                settings.isUsable(LyricsSource.LRCLIB) shouldBe false
                settings.isUsable(LyricsSource.UNISON) shouldBe false
            }

            val enabled = LyricsSettings(isOnlineLookupEnabled = true)

            enabled.isUsable(LyricsSource.LRCLIB) shouldBe true
            enabled.isUsable(LyricsSource.BETTER_LYRICS) shouldBe false
        }
    })
