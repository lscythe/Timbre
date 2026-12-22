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

package dev.lscythe.app.timbre.core.designsystem.component.loading

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.shouldBeBetween
import io.kotest.matchers.shouldBe

class DotProgressIndicatorTest :
    FunSpec({
        test("the dot under the head is fully lit") {
            dotIntensity(index = 4, dotCount = 20, head = 4f, tailLength = 5) shouldBe 1f
        }

        test("dots ahead of the head stay unlit") {
            dotIntensity(index = 5, dotCount = 20, head = 4f, tailLength = 5) shouldBe 0f
        }

        test("dots fade out along the tail behind the head") {
            val behindOne = dotIntensity(index = 3, dotCount = 20, head = 4f, tailLength = 5)
            val behindFour = dotIntensity(index = 0, dotCount = 20, head = 4f, tailLength = 5)

            behindOne.shouldBeBetween(0.7f, 0.9f, 0.001f)
            behindFour.shouldBeBetween(0.1f, 0.3f, 0.001f)
        }

        test("dots beyond the tail are unlit") {
            dotIntensity(index = 18, dotCount = 20, head = 4f, tailLength = 5) shouldBe 0f
        }

        test("the tail wraps around the end of the row") {
            val wrapped = dotIntensity(index = 19, dotCount = 20, head = 1f, tailLength = 5)

            wrapped.shouldBeBetween(0.4f, 0.6f, 0.001f)
        }

        test("a head between two dots lights the dot it just passed most") {
            val passed = dotIntensity(index = 4, dotCount = 20, head = 4.5f, tailLength = 5)
            val before = dotIntensity(index = 3, dotCount = 20, head = 4.5f, tailLength = 5)

            (passed > before) shouldBe true
        }

        test("fits as many dots as the width allows at a given pitch") {
            dotCountForWidth(widthPx = 100f, pitchPx = 10f) shouldBe 10
            dotCountForWidth(widthPx = 99f, pitchPx = 10f) shouldBe 9
        }

        test("always keeps at least one dot") {
            dotCountForWidth(widthPx = 3f, pitchPx = 10f) shouldBe 1
        }
    })
