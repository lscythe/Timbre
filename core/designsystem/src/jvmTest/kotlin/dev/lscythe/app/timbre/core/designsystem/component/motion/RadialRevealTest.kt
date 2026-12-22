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

import androidx.compose.ui.graphics.Color
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class RadialRevealTest :
    FunSpec({
        val radii = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)

        test("settled progress shows only one layer at every radius") {
            radii.forEach { radius ->
                radialRevealMaskAlpha(radius, progress = 0f) shouldBe 0f
                radialRevealMaskAlpha(radius, progress = 1f) shouldBe 1f
            }
        }

        test("mid reveal uncovers the center first and keeps the outer edge hidden") {
            radialRevealMaskAlpha(0.1f, progress = 0.5f) shouldBe 1f
            radialRevealMaskAlpha(0.95f, progress = 0.5f) shouldBe 0f
            radii
                .map { radius -> radialRevealMaskAlpha(radius, progress = 0.5f) }
                .zipWithNext()
                .all { (inner, outer) -> inner >= outer } shouldBe true
        }

        test("accent ring rides the wavefront and disappears once settled") {
            radii.forEach { radius ->
                radialRevealAccentAlpha(radius, progress = 0f) shouldBe 0f
                radialRevealAccentAlpha(radius, progress = 1f) shouldBe 0f
            }
            radialRevealAccentAlpha(0.5f, progress = 0.5f) shouldBeGreaterThan 0f
            radialRevealAccentAlpha(0.1f, progress = 0.5f) shouldBe 0f
        }

        test("gradient stops are strictly increasing from 0f to 1f") {
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
                val maskStops = buildRadialRevealMaskStops(progress).map { it.first }
                maskStops.first() shouldBe 0f
                maskStops.last() shouldBe 1f
                maskStops.zipWithNext().all { (a, b) -> a < b } shouldBe true

                val accentStops = buildRadialRevealAccentStops(progress, Color.Red).map { it.first }
                accentStops.first() shouldBe 0f
                accentStops.last() shouldBe 1f
                accentStops.zipWithNext().all { (a, b) -> a < b } shouldBe true
            }
        }
    })
