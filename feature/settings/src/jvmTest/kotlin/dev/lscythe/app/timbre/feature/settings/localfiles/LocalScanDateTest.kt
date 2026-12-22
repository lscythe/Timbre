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

package dev.lscythe.app.timbre.feature.settings.localfiles

import dev.lscythe.app.timbre.feature.settings.common.FakeLocalTimeProvider
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LocalScanDateTest :
    FunSpec({
        test("formats the local day key as a dashed date") {
            formatLocalScanDate(0L, FakeLocalTimeProvider(20_261_220L)) shouldBe "2026-12-20"
        }

        test("zero pads the month and day") {
            formatLocalScanDate(0L, FakeLocalTimeProvider(20_240_305L)) shouldBe "2024-03-05"
        }

        test("zero pads a short year") {
            formatLocalScanDate(0L, FakeLocalTimeProvider(19_700_101L)) shouldBe "1970-01-01"
        }
    })
