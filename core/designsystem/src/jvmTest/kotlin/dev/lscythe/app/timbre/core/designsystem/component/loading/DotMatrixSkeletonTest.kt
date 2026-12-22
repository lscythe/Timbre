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

class DotMatrixSkeletonTest :
    FunSpec({
        test("grid count fits finer dots evenly and clamps to bounds") {
            skeletonGridCount(sizePx = 152f, pitchPx = 8f, minCount = 1, maxCount = 24) shouldBe 19
            skeletonGridCount(sizePx = 4f, pitchPx = 8f, minCount = 1, maxCount = 24) shouldBe 1
            skeletonGridCount(sizePx = 400f, pitchPx = 8f, minCount = 1, maxCount = 24) shouldBe 24
        }

        test("horizontal wave peaks near the active column and fades to zero away from it") {
            val wave = SkeletonWave(progress = 0.432f, staggerColumns = 0f)
            val center = skeletonDotIntensity(col = 9, cols = 19, wave = wave)
            val farRight = skeletonDotIntensity(col = 18, cols = 19, wave = wave)

            center.shouldBeBetween(0.95f, 1f, 0.001f)
            farRight shouldBe 0f
        }

        test("quiet pause tail clears every dot") {
            val wave = SkeletonWave(progress = 0.95f, staggerColumns = 0f)
            val left = skeletonDotIntensity(col = 0, cols = 19, wave = wave)
            val middle = skeletonDotIntensity(col = 9, cols = 19, wave = wave)
            val right = skeletonDotIntensity(col = 18, cols = 19, wave = wave)

            left shouldBe 0f
            middle shouldBe 0f
            right shouldBe 0f
        }

        test("positive stagger delays the horizontal wave for subsequent cards") {
            val firstCard =
                skeletonDotIntensity(
                    col = 4,
                    cols = 19,
                    wave = SkeletonWave(progress = 0.28f, staggerColumns = 0f),
                )
            val delayedCard =
                skeletonDotIntensity(
                    col = 4,
                    cols = 19,
                    wave = SkeletonWave(progress = 0.28f, staggerColumns = 0.35f),
                )

            (firstCard > delayedCard) shouldBe true
        }

        test("circle check excludes corner dots and keeps inner dots") {
            val size = 156f
            val inset = 6f
            val step = (size - 2f * inset) / 18f
            val dotRadius = 1.7f
            val bounds = CircleBounds(width = size, height = size, edgeMargin = 2f)

            fun inside(row: Int, col: Int): Boolean =
                isDotInsideCircle(
                    cx = inset + col * step,
                    cy = inset + row * step,
                    dotRadius = dotRadius,
                    bounds = bounds,
                )

            inside(0, 0) shouldBe false
            inside(0, 18) shouldBe false
            inside(18, 0) shouldBe false
            inside(18, 18) shouldBe false
            inside(9, 9) shouldBe true
            inside(1, 9) shouldBe true
        }
    })
