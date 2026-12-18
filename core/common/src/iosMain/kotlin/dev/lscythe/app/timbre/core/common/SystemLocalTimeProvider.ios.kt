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

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarMatchNextTime
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970

private const val MILLIS_PER_SECOND = 1_000.0
private const val MILLIS_PER_HOUR = 3_600_000L
private const val YEAR_MULTIPLIER = 10_000L
private const val MONTH_MULTIPLIER = 100L
private const val MIN_NEXT_HOUR_DELAY_MS = 1_000L

actual fun createSystemLocalTimeProvider(): LocalTimeProvider =
    object : LocalTimeProvider {
        override fun nowEpochMs(): Long =
            (NSDate().timeIntervalSince1970 * MILLIS_PER_SECOND).toLong()

        override fun localHourAt(epochMs: Long): Int =
            NSCalendar.currentCalendar
                .component(NSCalendarUnitHour, fromDate = dateAt(epochMs))
                .toInt()

        override fun localDayKey(epochMs: Long): Long {
            val calendar = NSCalendar.currentCalendar
            val date = dateAt(epochMs)
            val year = calendar.component(NSCalendarUnitYear, fromDate = date)
            val month = calendar.component(NSCalendarUnitMonth, fromDate = date)
            val day = calendar.component(NSCalendarUnitDay, fromDate = date)
            return year * YEAR_MULTIPLIER + month * MONTH_MULTIPLIER + day
        }

        override fun startOfLocalDayEpochMs(epochMs: Long): Long {
            val startOfDay = NSCalendar.currentCalendar.startOfDayForDate(dateAt(epochMs))
            return (startOfDay.timeIntervalSince1970 * MILLIS_PER_SECOND).toLong()
        }

        override fun millisUntilNextHour(epochMs: Long): Long =
            millisUntilNextLocalHour(NSCalendar.currentCalendar, epochMs)

        private fun dateAt(epochMs: Long): NSDate = dateAtEpochMs(epochMs)
    }

internal fun millisUntilNextLocalHour(calendar: NSCalendar, epochMs: Long): Long {
    val hourStart = NSDateComponents().also { it.minute = 0 }
    val nextHour =
        calendar.nextDateAfterDate(
            dateAtEpochMs(epochMs),
            matchingComponents = hourStart,
            options = NSCalendarMatchNextTime,
        )
    val delay =
        nextHour?.let { (it.timeIntervalSince1970 * MILLIS_PER_SECOND).toLong() - epochMs }
            ?: MILLIS_PER_HOUR
    return delay.coerceAtLeast(MIN_NEXT_HOUR_DELAY_MS)
}

private fun dateAtEpochMs(epochMs: Long): NSDate =
    NSDate.dateWithTimeIntervalSince1970(epochMs / MILLIS_PER_SECOND)
