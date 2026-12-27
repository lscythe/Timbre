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

package dev.lscythe.app.timbre.domain.library.search

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class SearchQueryParserTest :
    FunSpec({
        test("parses year filter and bare format keyword") {
            val parsed = SearchQueryParser.parse("year:2024 flac")
            parsed.yearRange shouldBe 2024..2024
            parsed.formatFilter shouldBe "flac"
            parsed.freeTerms shouldBe emptyList()
            parsed.hasActiveFilters shouldBe true
        }

        test("parses quoted artist filter") {
            val parsed = SearchQueryParser.parse("""artist:"marlowe fen" harbour""")
            parsed.artistFilter shouldBe "marlowe fen"
            parsed.freeTerms.shouldContainExactly("harbour")
            parsed.highlightTerms.shouldContainExactly("harbour", "marlowe fen")
        }

        test("parses year range, format prefix, liked flag, and mood") {
            val parsed = SearchQueryParser.parse("year:2020-2024 format:opus liked mood:late-night")
            parsed.yearRange shouldBe 2020..2024
            parsed.formatFilter shouldBe "opus"
            parsed.isLikedOnly shouldBe true
            parsed.moodFilter shouldBe SearchMood.LATE_NIGHT
        }

        test("keeps plain text as free terms without active filters") {
            val parsed = SearchQueryParser.parse("marlowe")
            parsed.freeTerms.shouldContainExactly("marlowe")
            parsed.hasActiveFilters shouldBe false
        }
    })
