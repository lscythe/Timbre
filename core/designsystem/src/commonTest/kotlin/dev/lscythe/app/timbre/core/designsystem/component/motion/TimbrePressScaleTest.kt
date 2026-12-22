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

package dev.lscythe.app.timbre.core.designsystem.component.motion

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class TimbrePressScaleTest :
    FunSpec({
        test("returns full scale when not pressed") {
            resolvePressScale(isPressed = false) shouldBe (1f plusOrMinus 0.0001f)
            resolvePressScale(isPressed = false, pressedScale = 0.92f) shouldBe
                (1f plusOrMinus 0.0001f)
        }

        test("returns default pressed scale when pressed") {
            resolvePressScale(isPressed = true) shouldBe (0.97f plusOrMinus 0.0001f)
        }

        test("respects custom pressed scale inside bounds") {
            resolvePressScale(isPressed = true, pressedScale = 0.92f) shouldBe
                (0.92f plusOrMinus 0.0001f)
        }

        test("clamps out-of-range pressed scales") {
            resolvePressScale(isPressed = true, pressedScale = 0.5f) shouldBe
                (0.85f plusOrMinus 0.0001f)
            resolvePressScale(isPressed = true, pressedScale = 1.2f) shouldBe
                (1f plusOrMinus 0.0001f)
        }
    })
