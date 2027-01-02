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

package dev.lscythe.app.timbre.feature.settings.about

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AboutModelsTest :
    FunSpec({
        test("upgrades cleartext library websites to https") {
            websiteFor("http://example.com/lib") shouldBe "https://example.com/lib"
            websiteFor("https://example.com/?from=http://a") shouldBe
                "https://example.com/?from=http://a"
        }

        test("credits every music source and map data provider") {
            activeDataSources(isFoss = false).map(AboutDataSourceItem::id) shouldBe
                listOf(
                    "local",
                    "opensubsonic",
                    "jellyfin",
                    "plex",
                    "radio-browser",
                    "geonames",
                    "natural-earth",
                    "unison",
                    "lrclib",
                )
        }

        test("credits Better Lyrics only on FOSS builds") {
            activeDataSources(isFoss = true).map(AboutDataSourceItem::id).last() shouldBe
                "better-lyrics"
        }
    })

private fun websiteFor(website: String): String? =
    parseAboutLibrariesJson(
            """{"libraries":[{"uniqueId":"a:b","name":"B","website":"$website",""" +
                """"developers":[],"licenses":[],"funding":[]}],"licenses":{}}""",
        )
        .single()
        .websiteUrl
