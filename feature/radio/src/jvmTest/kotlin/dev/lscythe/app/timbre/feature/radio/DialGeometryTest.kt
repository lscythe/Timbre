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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.ui.geometry.Offset
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class DialGeometryTest :
    FunSpec({
        test("every station is found again at its own place on the dial") {
            (1..20).forEach { count ->
                (0 until count).forEach { index ->
                    stationAtTurn(stationTurn(index, count), count) shouldBe index
                }
            }
        }

        test("the top of the dial is half a sweep from its start") {
            turnTowards(Offset(0f, -10f)) shouldBe (135f plusOrMinus 0.01f)
        }

        test("a finger in the gap at the bottom stays at the nearest end") {
            turnTowards(Offset(-1f, 10f)) shouldBe 0f
            turnTowards(Offset(1f, 10f)) shouldBe 270f
        }

        test("both ends of the dial stay on a real station") {
            stationAtTurn(0f, 5) shouldBe 0
            stationAtTurn(270f, 5) shouldBe 4
        }
    })
