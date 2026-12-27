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

package dev.lscythe.app.timbre.core.common

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val JANUARY_NOON_UTC_MS = 1_768_478_400_000L
private const val JULY_NOON_UTC_MS = 1_784_116_800_000L

class LocalTimeLabelTest :
    FunSpec({
        test("follows daylight saving time") {
            localTimeLabel("Europe/London", JANUARY_NOON_UTC_MS) shouldBe "12:00"
            localTimeLabel("Europe/London", JULY_NOON_UTC_MS) shouldBe "13:00"
        }

        test("supports half hour offsets and wraps past midnight") {
            localTimeLabel("Asia/Kolkata", JANUARY_NOON_UTC_MS) shouldBe "17:30"
            localTimeLabel("Pacific/Auckland", JANUARY_NOON_UTC_MS) shouldBe "01:00"
        }
    })
