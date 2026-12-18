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

package dev.lscythe.app.timbre.domain.library

import dev.lscythe.app.timbre.core.model.SourceId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private val local = SourceId("builtin.local")
private val server = SourceId("builtin.opensubsonic.a")
private val other = SourceId("builtin.opensubsonic.b")

class SourceScopeTest :
    FunSpec({
        test("All includes any source set, including an empty one") {
            SourceScope.All.includesAny(setOf(local, server)) shouldBe true
            SourceScope.All.includesAny(emptySet()) shouldBe true
        }

        test("Only includes a set containing its source") {
            SourceScope.Only(server).includesAny(setOf(local, server)) shouldBe true
            SourceScope.Only(server).includesAny(setOf(local)) shouldBe false
        }

        test("Subset includes a set sharing at least one source") {
            SourceScope.Subset(setOf(server, other)).includesAny(setOf(other)) shouldBe true
            SourceScope.Subset(setOf(server, other)).includesAny(setOf(local)) shouldBe false
        }

        test("an empty Subset includes nothing") {
            SourceScope.Subset(emptySet()).includesAny(setOf(local)) shouldBe false
        }
    })
