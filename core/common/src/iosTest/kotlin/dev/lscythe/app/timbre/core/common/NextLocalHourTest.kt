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
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneWithName

private const val MINUTE_MS = 60_000L

private fun calendarIn(zoneId: String): NSCalendar =
    NSCalendar.calendarWithIdentifier(NSCalendarIdentifierGregorian)!!.apply {
        timeZone = NSTimeZone.timeZoneWithName(zoneId)!!
    }

private fun NSCalendar.epochMsAt(
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
): Long {
    val components =
        NSDateComponents().also {
            it.year = year.toLong()
            it.month = month.toLong()
            it.day = day.toLong()
            it.hour = hour.toLong()
            it.minute = minute.toLong()
        }
    return (dateFromComponents(components)!!.timeIntervalSince1970 * 1_000.0).toLong()
}

class NextLocalHourTest :
    FunSpec({
        test("a half-hour offset zone reaches the next local hour boundary") {
            val calendar = calendarIn("Asia/Kolkata")
            val now = calendar.epochMsAt(2026, 6, 1, 10, 15)

            millisUntilNextLocalHour(calendar, now) shouldBe 45 * MINUTE_MS
        }

        test("a spring forward day skips the missing hour") {
            val calendar = calendarIn("America/New_York")
            val now = calendar.epochMsAt(2026, 3, 8, 1, 30)

            millisUntilNextLocalHour(calendar, now) shouldBe 30 * MINUTE_MS
        }

        test("after a spring forward the next boundary is a full hour away from the hour mark") {
            val calendar = calendarIn("America/New_York")
            val now = calendar.epochMsAt(2026, 3, 8, 3, 0)

            millisUntilNextLocalHour(calendar, now) shouldBe 60 * MINUTE_MS
        }

        test("a thirty minute daylight shift keeps boundaries on local hours") {
            val calendar = calendarIn("Australia/Lord_Howe")
            val now = calendar.epochMsAt(2026, 10, 4, 3, 10)

            millisUntilNextLocalHour(calendar, now) shouldBe 50 * MINUTE_MS
        }
    })
