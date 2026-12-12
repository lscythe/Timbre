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

package dev.lscythe.app.timbre.feature.detail.common

import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe

class CompactCountTest :
    FunSpec({
        withData(
            0 to "0",
            999 to "999",
            1_000 to "1K",
            1_500 to "1.5K",
            1_999 to "1.9K",
            999_999 to "999.9K",
            1_000_000 to "1M",
            1_250_000 to "1.2M",
            Int.MAX_VALUE to "2147.4M",
        ) { (count, expected) ->
            formatCompactCount(count) shouldBe expected
        }
    })
