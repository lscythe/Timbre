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

package dev.lscythe.app.timbre.core.designsystem.navigation

import androidx.compose.ui.graphics.Color
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class RadialWaveNavIconTest :
    FunSpec({
        val palette =
            NavIconWaveColors(
                active = Color.White,
                inactive = Color.Gray,
                waveAccent = Color.Red,
            )

        test("settled phases render solid active or inactive colors across all radii") {
            evaluateNavIconWaveColor(0.5f, NavIconWavePhase.SETTLED_ACTIVE, 1f, palette) shouldBe
                palette.active
            evaluateNavIconWaveColor(0.5f, NavIconWavePhase.SETTLED_INACTIVE, 1f, palette) shouldBe
                palette.inactive
        }

        test("entering wave sweeps accent ring outward and settles cleanly to active") {
            evaluateNavIconWaveColor(0.1f, NavIconWavePhase.ENTERING, 0.5f, palette) shouldBe
                palette.active
            evaluateNavIconWaveColor(0.55f, NavIconWavePhase.ENTERING, 0.5f, palette) shouldBe
                palette.waveAccent
            evaluateNavIconWaveColor(0.95f, NavIconWavePhase.ENTERING, 0.5f, palette).alpha shouldBe
                (palette.inactive.alpha * 0.24f).plusOrMinus(0.01f)

            evaluateNavIconWaveColor(1f, NavIconWavePhase.ENTERING, 1f, palette) shouldBe
                palette.active
        }

        test("exiting wave collapses inward from outer edge without accent flash") {
            evaluateNavIconWaveColor(0.1f, NavIconWavePhase.EXITING, 0.5f, palette) shouldBe
                palette.active
            evaluateNavIconWaveColor(0.9f, NavIconWavePhase.EXITING, 0.5f, palette) shouldBe
                palette.inactive
            evaluateNavIconWaveColor(0f, NavIconWavePhase.EXITING, 1f, palette) shouldBe
                palette.inactive
        }

        test("gradient stops are strictly increasing from 0f to 1f") {
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
                val enteringStops =
                    buildNavIconWaveStops(NavIconWavePhase.ENTERING, progress, palette)
                enteringStops.first().first shouldBe 0f
                enteringStops.last().first shouldBe 1f
                enteringStops.map { it.first }.zipWithNext().all { [a, b] -> a < b } shouldBe true

                val exitingStops =
                    buildNavIconWaveStops(NavIconWavePhase.EXITING, progress, palette)
                exitingStops.first().first shouldBe 0f
                exitingStops.last().first shouldBe 1f
                exitingStops.map { it.first }.zipWithNext().all { [a, b] -> a < b } shouldBe true
            }
        }
    })
