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

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneWithName

private const val MILLIS_PER_SECOND = 1_000.0
private const val SECONDS_PER_MINUTE = 60

internal actual fun utcOffsetMinutes(timeZoneId: String, epochMs: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(epochMs / MILLIS_PER_SECOND)
    val offsetSeconds = NSTimeZone.timeZoneWithName(timeZoneId)?.secondsFromGMTForDate(date) ?: 0
    return offsetSeconds.toInt() / SECONDS_PER_MINUTE
}
