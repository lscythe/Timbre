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
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SystemBarAppearanceTest :
    FunSpec({
        test("the cream radio screen asks for light system bars even in the dark theme") {
            isSystemBarDark(RadioDestination, isRadioDark = false, isDarkElsewhere = true) shouldBe
                false
        }

        test("the fullscreen radio map asks for dark system bars even in the light theme") {
            isSystemBarDark(RadioDestination, isRadioDark = true, isDarkElsewhere = false) shouldBe
                true
        }

        test("other screens ignore the radio surface") {
            isSystemBarDark(HomeRoute, isRadioDark = false, isDarkElsewhere = true) shouldBe true
            isSystemBarDark(HomeRoute, isRadioDark = true, isDarkElsewhere = false) shouldBe false
        }
    })
