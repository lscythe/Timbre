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

package dev.lscythe.app.timbre.feature.library.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LibraryTopBarStateTest :
    FunSpec({
        fun stateWithHeight(height: Float) = LibraryTopBarState().apply { updateHeight(height) }

        fun LibraryTopBarState.scroll(consumed: Float, available: Float) {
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

            state.scroll(consumed = -500f, available = 0f)

            state.offsetPx shouldBe -300f
        }

        test("comes back as the list scrolls up") {
            val state = stateWithHeight(300f)
            state.scroll(consumed = -300f, available = 0f)

            state.scroll(consumed = 100f, available = 0f)

            state.offsetPx shouldBe -200f
        }

        test("reveal shows the whole block") {
            val state = stateWithHeight(300f)
            state.scroll(consumed = -300f, available = 0f)

            state.reveal()

            state.offsetPx shouldBe 0f
        }
    })
