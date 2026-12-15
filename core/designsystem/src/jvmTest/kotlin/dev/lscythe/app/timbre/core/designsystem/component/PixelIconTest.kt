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

package dev.lscythe.app.timbre.core.designsystem.component

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PixelIconTest :
    FunSpec({
        test("rounds a size to the nearest whole number of screen pixels per art pixel") {
            snapToPixelGrid(sizePx = 55, cells = 24) shouldBe 48
            snapToPixelGrid(sizePx = 66, cells = 24) shouldBe 72
            snapToPixelGrid(sizePx = 72, cells = 24) shouldBe 72
        }

        test("never shrinks an icon below one screen pixel per art pixel") {
            snapToPixelGrid(sizePx = 10, cells = 24) shouldBe 24
        }

        test("leaves detailed artwork untouched") {
            snapToPixelGrid(sizePx = 55, cells = 1024) shouldBe 55
        }
    })
