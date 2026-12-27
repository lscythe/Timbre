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

package dev.lscythe.app.timbre.feature.search.sections

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue

class SearchQuerySyncTest :
    FunSpec({
        test("a late echo of earlier typing does not replace the text") {
            val sync = SearchQuerySync(initialText = "")

            listOf("k", "kn", "kni").forEach { text -> sync.shouldSend(text).shouldBeTrue() }

            sync.shouldReplaceText("k").shouldBeFalse()
            sync.shouldReplaceText("kni").shouldBeFalse()
        }

        test("a query picked elsewhere replaces the text and is not sent back") {
            val sync = SearchQuerySync(initialText = "")
            sync.shouldSend("kni")
            sync.shouldReplaceText("kni")

            sync.shouldReplaceText("knife party").shouldBeTrue()
            sync.shouldSend("knife party").shouldBeFalse()
        }

        test("clearing the query replaces typed text") {
            val sync = SearchQuerySync(initialText = "")
            sync.shouldSend("kni")
            sync.shouldReplaceText("kni")

            sync.shouldReplaceText("").shouldBeTrue()
        }

        test("text deleted before its echo arrives is still sent") {
            val sync = SearchQuerySync(initialText = "")
            sync.shouldSend("k")

            sync.shouldSend("").shouldBeTrue()
        }

        test("restored text that already matches the query changes nothing") {
            val sync = SearchQuerySync(initialText = "knife")

            sync.shouldSend("knife").shouldBeFalse()
            sync.shouldReplaceText("knife").shouldBeFalse()
        }
    })
