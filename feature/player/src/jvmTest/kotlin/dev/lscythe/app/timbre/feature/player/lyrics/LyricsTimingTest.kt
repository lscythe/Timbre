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

package dev.lscythe.app.timbre.feature.player.lyrics

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.lyrics_timing_earlier
import dev.lscythe.app.timbre.core.i18n.lyrics_timing_later
import dev.lscythe.app.timbre.core.i18n.lyrics_timing_on_time
import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.model.LyricsWord
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private val Lines =
    listOf(
        LyricsLine(text = "one", startMs = 1_000, endMs = 2_000),
        LyricsLine(text = "two", startMs = 3_000, endMs = 6_000),
        LyricsLine(text = "(echo)", startMs = 4_000, endMs = 5_000, isBackground = true),
        LyricsLine(text = "three", startMs = 8_000, endMs = 9_000),
    )

private val Words =
    listOf(
        LyricsWord("Harbour", 1_000, 2_000),
        LyricsWord("lights", 2_500, 3_500),
    )

class LyricsTimingTest :
    FunSpec({
        test("no line is active before the first one") {
            activeLineIndex(Lines, 999) shouldBe -1
            activeLineIndex(emptyList(), 999) shouldBe -1
        }

        test("a gap keeps the last line") {
            activeLineIndex(Lines, 1_000) shouldBe 0
            activeLineIndex(Lines, 2_500) shouldBe 0
            activeLineIndex(Lines, 7_000) shouldBe 1
            activeLineIndex(Lines, 60_000) shouldBe 3
        }

        test("a background line does not take over from the line it overlaps") {
            activeLineIndex(Lines, 4_500) shouldBe 1
            isLineLit(Lines, index = 2, activeIndex = 1, timeMs = 4_500) shouldBe true
            isLineLit(Lines, index = 2, activeIndex = 1, timeMs = 5_500) shouldBe false
            isLineLit(Lines, index = 1, activeIndex = 1, timeMs = 5_500) shouldBe true
            isLineLit(Lines, index = 0, activeIndex = 1, timeMs = 4_500) shouldBe false
        }

        test("counts sung words with the progress of the current one") {
            sungWords(Words, 0) shouldBe 0f
            sungWords(Words, 1_500) shouldBe 0.5f
            sungWords(Words, 2_200) shouldBe 1f
            sungWords(Words, 3_000) shouldBe 1.5f
            sungWords(Words, 9_000) shouldBe 2f
        }

        test("finds each word inside the line, including syllables") {
            wordRanges("Harbour lights", Words) shouldBe listOf(0..6, 8..13)
            wordRanges(
                "harbour",
                listOf(LyricsWord("har", 0, 1), LyricsWord("bour ", 1, 2)),
            ) shouldBe listOf(0..2, 3..6)
        }

        test("counts sung characters across the gaps between words") {
            val ranges = listOf(0..6, 8..13)
            sungCharacters(ranges, sung = 0f) shouldBe 0f
            sungCharacters(ranges, sung = 0.5f) shouldBe 3.5f
            sungCharacters(ranges, sung = 1f) shouldBe 7f
            sungCharacters(ranges, sung = 1.5f) shouldBe 11f
            sungCharacters(ranges, sung = 2f) shouldBe 14f
        }

        test("a word missing from the text adds no sung characters") {
            val ranges = listOf(0..6, IntRange.EMPTY, 8..13)
            sungCharacters(ranges, sung = 1.5f) shouldBe 7f
            sungCharacters(ranges, sung = 2f) shouldBe 7f
            sungCharacters(ranges, sung = 2.5f) shouldBe 11f
            sungCharacters(emptyList(), sung = 0f) shouldBe 0f
        }

        test("a blank line becomes a break until the next words") {
            val lines =
                listOf(
                    LyricsLine(text = "one", startMs = 1_000, endMs = 3_000),
                    LyricsLine(text = "", startMs = 3_000, endMs = 4_000),
                    LyricsLine(text = " ", startMs = 4_000, endMs = 9_000),
                    LyricsLine(text = "two", startMs = 9_000, endMs = 11_000),
                    LyricsLine(text = "", startMs = 11_000, endMs = 12_000),
                    LyricsLine(text = "three", startMs = 12_000),
                    LyricsLine(text = "", startMs = 20_000),
                )

            withBreaks(lines) shouldBe
                listOf(
                    lines[0],
                    LyricsLine(text = "", startMs = 3_000, endMs = 9_000),
                    lines[3],
                    lines[5],
                )
        }

        test("a long silence becomes a break even when no line marks it") {
            val intro = LyricsLine(text = "one", startMs = 6_000, endMs = 20_000)
            val echo =
                LyricsLine(text = "(one)", startMs = 8_000, endMs = 9_000, isBackground = true)
            val late = LyricsLine(text = "two", startMs = 28_000, endMs = 29_000)
            val soon = LyricsLine(text = "three", startMs = 33_000, endMs = 34_000)

            withBreaks(listOf(intro, echo, late, soon)) shouldBe
                listOf(
                    LyricsLine(text = "", startMs = 0, endMs = 6_000),
                    intro,
                    echo,
                    LyricsLine(text = "", startMs = 20_000, endMs = 28_000),
                    late,
                    soon,
                )
        }

        test("no break is invented when the end of a line is unknown") {
            val lines =
                listOf(
                    LyricsLine(text = "one", startMs = 1_000),
                    LyricsLine(text = "two", startMs = 60_000),
                )

            withBreaks(lines) shouldBe lines
        }

        test("builds the text from the words when the line has none") {
            LyricsLine(text = "", words = Words).displayText() shouldBe "Harbour lights"
        }

        test("labels the offset") {
            offsetLabel(0) shouldBe UiText.Resource(I18nRes.string.lyrics_timing_on_time)
            offsetLabel(300) shouldBe UiText.Resource(I18nRes.string.lyrics_timing_later, "0.3")
            offsetLabel(-1_200) shouldBe
                UiText.Resource(I18nRes.string.lyrics_timing_earlier, "1.2")
        }

        test("steps the offset by 100 ms within ten seconds") {
            stepOffset(0, 1) shouldBe 100
            stepOffset(0, -1) shouldBe -100
            stepOffset(10_000, 1) shouldBe 10_000
            stepOffset(-10_000, -1) shouldBe -10_000
        }

        test("applies the offset to the clock and to seeking") {
            lyricsTimeMs(positionMs = 5_000, offsetMs = 300) shouldBe 4_700
            seekPositionMs(Lines[1], offsetMs = 300) shouldBe 3_300
            seekPositionMs(Lines[0], offsetMs = -5_000) shouldBe 0
        }
    })
