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

/**
 * Supplies wall-clock epoch milliseconds and local calendar projections (hour-of-day, local date
 * key, local midnight boundary, and next-hour interval) without requiring external date libraries.
 */
interface LocalTimeProvider {
    fun nowEpochMs(): Long

    fun localHour(): Int = localHourAt(nowEpochMs())

    fun localHourAt(epochMs: Long): Int

    /** Returns a local calendar date key (`YYYYMMDD`) for [epochMs]. */
    fun localDayKey(epochMs: Long): Long

    /** Returns epoch milliseconds of local midnight (`00:00:00.000`) for [epochMs]. */
    fun startOfLocalDayEpochMs(epochMs: Long): Long

    /** Returns milliseconds remaining from [epochMs] until the next local hour boundary. */
    fun millisUntilNextHour(epochMs: Long): Long
}

expect fun createSystemLocalTimeProvider(): LocalTimeProvider
