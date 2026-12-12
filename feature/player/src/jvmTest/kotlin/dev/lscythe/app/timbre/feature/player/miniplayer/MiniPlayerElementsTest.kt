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

package dev.lscythe.app.timbre.feature.player.miniplayer

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class MiniPlayerElementsTest :
    FunSpec({
        test("extractStationInitials formats multi-word, single-word, and blank radio titles") {
            extractStationInitials("Rádio Maré") shouldBe "RM"
            extractStationInitials("Senja FM") shouldBe "SF"
            extractStationInitials("KEXP") shouldBe "KE"
            extractStationInitials("   ") shouldBe "FM"
        }

        test("computeMiniProgressActiveIndex maps progress bounds across dot counts") {
            computeMiniProgressActiveIndex(0f, dotCount = 24) shouldBe 0
            computeMiniProgressActiveIndex(0.5f, dotCount = 25) shouldBe 12
            computeMiniProgressActiveIndex(1f, dotCount = 24) shouldBe 23
            computeMiniProgressActiveIndex(-0.5f, dotCount = 24) shouldBe 0
            computeMiniProgressActiveIndex(1.5f, dotCount = 24) shouldBe 23
            computeMiniProgressActiveIndex(0.5f, dotCount = 1) shouldBe 0
        }
    })
