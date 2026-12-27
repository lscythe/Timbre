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

private const val MILLIS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

fun localTimeLabel(timeZoneId: String, epochMs: Long): String {
    val localMinutes = epochMs / MILLIS_PER_MINUTE + utcOffsetMinutes(timeZoneId, epochMs)
    val minuteOfDay = localMinutes.mod(MINUTES_PER_DAY)
    val hours = (minuteOfDay / MINUTES_PER_HOUR).toString().padStart(2, '0')
    val minutes = (minuteOfDay % MINUTES_PER_HOUR).toString().padStart(2, '0')
    return "$hours:$minutes"
}

internal expect fun utcOffsetMinutes(timeZoneId: String, epochMs: Long): Int
