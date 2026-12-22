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

package dev.lscythe.app.timbre.core.designsystem.component.topbar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CollapsibleTopBarStateTest :
    FunSpec({
        fun stateWithHeight(height: Float) = CollapsibleTopBarState().apply { updateHeight(height) }

        fun CollapsibleTopBarState.scroll(consumed: Float, available: Float = 0f) {
            connection.onPostScroll(
                consumed = Offset(0f, consumed),
                available = Offset(0f, available),
                source = NestedScrollSource.UserInput,
            )
        }

        test("hides only by the distance the list actually scrolled") {
            val state = stateWithHeight(300f)

            state.scroll(consumed = -120f, available = -280f)

            state.offsetPx shouldBe -120f
        }

        test("never hides past its own height") {
            val state = stateWithHeight(300f)

            state.scroll(consumed = -500f)

            state.offsetPx shouldBe -300f
        }

        test("comes back when scrolling up after scrolling down") {
            val state = stateWithHeight(300f)
            state.scroll(consumed = -300f)

            state.scroll(consumed = 140f)

            state.offsetPx shouldBe -160f
        }

        test("reveal resets offset to zero") {
            val state = stateWithHeight(300f)
            state.scroll(consumed = -250f)

            state.reveal()

            state.offsetPx shouldBe 0f
        }

        test("updateHeight clamps existing offset within the new bounds") {
            val state = stateWithHeight(300f)
            state.scroll(consumed = -280f)

            state.updateHeight(200f)

            state.heightPx shouldBe 200f
            state.offsetPx shouldBe -200f
        }
    })
