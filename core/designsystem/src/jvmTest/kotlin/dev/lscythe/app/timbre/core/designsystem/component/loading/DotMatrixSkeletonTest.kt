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

        test("every card gets a full sweep however late its stagger starts it") {
            val frames = (0 until 200).map { frame -> frame / 200f }

            (0..24).forEach { staggerIndex ->
                listOf(0, 9, 18).forEach { col ->
                    val brightest = frames.maxOf { progress ->
                        skeletonDotIntensity(
                            col = col,
                            cols = 19,
                            wave =
                                SkeletonWave(
                                    progress = progress,
                                    staggerColumns = staggerIndex * 0.14f,
                                ),
                        )
                    }
                    brightest.shouldBeBetween(0.95f, 1f, 0.001f)
                }
            }
        }

        test("wave leans so the top row leads the bottom row") {
            val wave = SkeletonWave(progress = 0.4f)
            val aheadOfWave = 13
            val top = skeletonDotIntensity(col = aheadOfWave, cols = 19, wave = wave, y = 0f)
            val bottom = skeletonDotIntensity(col = aheadOfWave, cols = 19, wave = wave, y = 1f)

            (top > bottom) shouldBe true
        }

        test("horizontal wave peaks near the active column and fades to zero away from it") {
            val wave = SkeletonWave(progress = 0.467f, staggerColumns = 0f)
            val center = skeletonDotIntensity(col = 9, cols = 19, wave = wave)
            val farRight = skeletonDotIntensity(col = 18, cols = 19, wave = wave)

            center.shouldBeBetween(0.95f, 1f, 0.001f)
            farRight shouldBe 0f
        }

        test("some dots stay clearly lit at every moment of the loop") {
            (0 until 200).forEach { frame ->
                val wave = SkeletonWave(progress = frame / 200f)
                val brightest = (0 until 19).maxOf { col -> skeletonDotIntensity(col, 19, wave) }

                brightest.shouldBeBetween(0.5f, 1f, 0.001f)
            }
        }

        test("loop restarts exactly where it ended") {
            (0 until 19).forEach { col ->
                val start = skeletonDotIntensity(col, 19, SkeletonWave(progress = 0f))
                val end = skeletonDotIntensity(col, 19, SkeletonWave(progress = 0.9999f))

                end.shouldBeBetween(start - 0.01f, start + 0.01f, 0.001f)
            }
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
