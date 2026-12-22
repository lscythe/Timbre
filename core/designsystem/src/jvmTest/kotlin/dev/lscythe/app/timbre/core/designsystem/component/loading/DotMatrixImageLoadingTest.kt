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
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe

class DotMatrixImageLoadingTest :
    FunSpec({
        test("diagonal wave dot radius stays inside the configured bounds") {
            for (step in 0..10) {
                val progress = step / 10f
                val factor =
                    imageLoadingDotRadiusFactor(
                        row = 3,
                        col = 4,
                        rows = 8,
                        cols = 8,
                        progress = progress,
                    )
                factor.shouldBeBetween(0.25f, 1.0f, 0.001f)
            }
        }

        test("diagonal wave produces different sizes across opposite corners") {
            val topLeft =
                imageLoadingDotRadiusFactor(row = 0, col = 0, rows = 8, cols = 8, progress = 0f)
            val center =
                imageLoadingDotRadiusFactor(row = 3, col = 4, rows = 8, cols = 8, progress = 0f)

            (topLeft != center) shouldBe true
        }

        test("only the bottom-left dot is marked as the accent anchor") {
            isAccentAnchorDot(row = 7, col = 0, rows = 8) shouldBe true
            isAccentAnchorDot(row = 0, col = 0, rows = 8) shouldBe false
            isAccentAnchorDot(row = 7, col = 7, rows = 8) shouldBe false
            isAccentAnchorDot(row = 6, col = 0, rows = 8) shouldBe false
        }

        test("reveal aperture starts closed and covers the entire cell at completion") {
            revealApertureRadius(cellStep = 20f, revealProgress = 0f) shouldBe 0f
            revealApertureRadius(cellStep = 20f, revealProgress = 1f)
                .shouldBeGreaterThanOrEqual(
                    20f * 0.72f,
                )
        }
    })
