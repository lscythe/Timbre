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
import io.kotest.matchers.shouldBe

class TimbreLoadingIndicatorTest :
    FunSpec({
        test("indeterminate ring marks head, fading tail behind it, and unlit remaining dots") {
            indeterminateRingDotRole(index = 0, dotCount = 12, headIndex = 0) shouldBe
                LoadingDotRole.Head
            val tail1 = indeterminateRingDotRole(index = 11, dotCount = 12, headIndex = 0)
            val tail2 = indeterminateRingDotRole(index = 10, dotCount = 12, headIndex = 0)
            val tail3 = indeterminateRingDotRole(index = 9, dotCount = 12, headIndex = 0)
            val unlit = indeterminateRingDotRole(index = 5, dotCount = 12, headIndex = 0)

            (tail1 is LoadingDotRole.Tail) shouldBe true
            (tail2 is LoadingDotRole.Tail) shouldBe true
            (tail3 is LoadingDotRole.Tail) shouldBe true
            val i1 = (tail1 as LoadingDotRole.Tail).intensity
            val i2 = (tail2 as LoadingDotRole.Tail).intensity
            val i3 = (tail3 as LoadingDotRole.Tail).intensity
            (i1 > i2) shouldBe true
            (i2 > i3) shouldBe true
            (i3 > 0f) shouldBe true
            unlit shouldBe LoadingDotRole.Unlit
        }

        test("determinate ring at forty percent fills four dots, highlights fifth as head") {
            val roles =
                (0 until 12).map { index ->
                    determinateRingDotRole(index = index, dotCount = 12, progress = 0.40f)
                }

            roles.take(4).all { it == LoadingDotRole.Filled } shouldBe true
            roles[4] shouldBe LoadingDotRole.Head
            roles.drop(5).all { it == LoadingDotRole.Unlit } shouldBe true
        }

        test("determinate ring handles zero and full completion") {
            val zeroRoles =
                (0 until 12).map { index ->
                    determinateRingDotRole(index = index, dotCount = 12, progress = 0f)
                }
            val fullRoles =
                (0 until 12).map { index ->
                    determinateRingDotRole(index = index, dotCount = 12, progress = 1f)
                }

            zeroRoles.all { it == LoadingDotRole.Unlit } shouldBe true
            fullRoles.take(11).all { it == LoadingDotRole.Filled } shouldBe true
            fullRoles[11] shouldBe LoadingDotRole.Head
        }

        test("format progress percent clamps to zero through hundred") {
            formatProgressPercent(-0.2f) shouldBe "0%"
            formatProgressPercent(0f) shouldBe "0%"
            formatProgressPercent(0.40f) shouldBe "40%"
            formatProgressPercent(1f) shouldBe "100%"
            formatProgressPercent(1.5f) shouldBe "100%"
        }
    })
