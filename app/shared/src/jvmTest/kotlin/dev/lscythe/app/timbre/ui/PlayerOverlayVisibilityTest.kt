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

package dev.lscythe.app.timbre.ui

import dev.lscythe.app.timbre.core.navigation.HomeRoute
import dev.lscythe.app.timbre.core.navigation.LibraryRoute
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import dev.lscythe.app.timbre.core.navigation.SettingsAboutDestination
import dev.lscythe.app.timbre.core.navigation.SettingsAppearanceDestination
import dev.lscythe.app.timbre.core.navigation.SettingsExtensionsDestination
import dev.lscythe.app.timbre.core.navigation.SettingsQualityDestination
import dev.lscythe.app.timbre.core.navigation.SettingsRoute
import dev.lscythe.app.timbre.core.navigation.SettingsServerDetailDestination
import dev.lscythe.app.timbre.core.navigation.SettingsSourcesDestination
import dev.lscythe.app.timbre.feature.player.NowPlayingRoute
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PlayerOverlayVisibilityTest :
    FunSpec({
        test("the mini player is hidden on every settings detail screen") {
            val settingsDetailRoutes =
                listOf(
                    SettingsSourcesDestination,
                    SettingsServerDetailDestination(accountId = "account-1"),
                    SettingsExtensionsDestination,
                    SettingsAppearanceDestination,
                    SettingsQualityDestination,
                    SettingsAboutDestination,
                )

            settingsDetailRoutes.forEach { route -> hidesPlayerOverlay(route) shouldBe true }
        }

        test("the mini player is hidden on the full now playing screen") {
            hidesPlayerOverlay(NowPlayingRoute) shouldBe true
        }

        test("the mini player is hidden on the radio screen, which has its own controls") {
            hidesPlayerOverlay(RadioDestination) shouldBe true
        }

        test("the mini player stays on the top level tabs, including the settings home") {
            listOf(HomeRoute, LibraryRoute, SettingsRoute).forEach { route ->
                hidesPlayerOverlay(route) shouldBe false
            }
        }

        test("the mini player stays when there is no route yet") {
            hidesPlayerOverlay(null) shouldBe false
        }
    })
