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

package dev.lscythe.app.timbre.domain.server

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AppReleaseVersionTest :
    FunSpec({
        test("detects newer semantic versions with or without v prefix") {
            isNewerReleaseVersion("v1.0.1", "1.0.0") shouldBe true
            isNewerReleaseVersion("V2.0", "1.9.9") shouldBe true
            isNewerReleaseVersion("1.2.0", "1.1.9") shouldBe true
            isNewerReleaseVersion("v1.0.1-rc1", "1.0.0") shouldBe true
        }

        test("returns false for equal, older, or invalid versions") {
            isNewerReleaseVersion("v1.0.0", "1.0.0") shouldBe false
            isNewerReleaseVersion("1.0", "1.0.0") shouldBe false
            isNewerReleaseVersion("v0.9.9", "1.0.0") shouldBe false
            isNewerReleaseVersion("nightly", "1.0.0") shouldBe false
            isNewerReleaseVersion("v1.2.0", "") shouldBe false
        }
    })
