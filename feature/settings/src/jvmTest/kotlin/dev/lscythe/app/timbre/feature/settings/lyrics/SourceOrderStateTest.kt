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

package dev.lscythe.app.timbre.feature.settings.lyrics

import dev.lscythe.app.timbre.core.model.LyricsSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.toImmutableList

private const val STEP = 100

class SourceOrderStateTest :
    FunSpec({
        test("a row swaps with its neighbour once dragged past half of it") {
            val state = orderState()

            state.dragBy(LyricsSource.OWN, 49f)
            state.sources() shouldContainExactly
                listOf(LyricsSource.OWN, LyricsSource.UNISON, LyricsSource.LRCLIB)

            state.dragBy(LyricsSource.OWN, 11f)
            state.sources() shouldContainExactly
                listOf(LyricsSource.UNISON, LyricsSource.OWN, LyricsSource.LRCLIB)
            state.offset shouldBe -40f
        }

        test("one long drag passes several rows and stops at the end") {
            val state = orderState()

            state.dragBy(LyricsSource.OWN, 900f)

            state.drop() shouldBe 2
            state.offset shouldBe 0f
            state.sources().last() shouldBe LyricsSource.OWN
        }

        test("a row dragged up swaps with the one above") {
            val state = orderState()

            state.dragBy(LyricsSource.LRCLIB, -60f)

            state.drop() shouldBe 1
        }

        test("a row dropped where it started has nowhere new to go") {
            val state = orderState()

            state.dragBy(LyricsSource.OWN, 20f)

            state.drop() shouldBe null
            state.held shouldBe null
        }

        test("a cancelled drag puts the rows back") {
            val state = orderState()

            state.dragBy(LyricsSource.OWN, 120f)
            state.cancel()

            state.sources().first() shouldBe LyricsSource.OWN
            state.held shouldBe null
        }
    })

private fun SourceOrderState.sources(): List<LyricsSource> = rows.map(LyricsSourcePrefUi::source)

private fun orderState(): SourceOrderState {
    val rows =
        listOf(LyricsSource.OWN, LyricsSource.UNISON, LyricsSource.LRCLIB).map { source ->
            LyricsSourcePrefUi(source, isEnabled = true, isDefault = false, isLookupOff = false)
        }
    return SourceOrderState(rows.toImmutableList()).apply {
        rows.forEach { row -> setStep(row.source, STEP) }
    }
}
