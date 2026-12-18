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

import java.util.Calendar

private const val YEAR_MULTIPLIER = 10_000L
private const val MONTH_MULTIPLIER = 100L
private const val MIN_NEXT_HOUR_DELAY_MS = 1_000L

actual fun createSystemLocalTimeProvider(): LocalTimeProvider =
    object : LocalTimeProvider {
        override fun nowEpochMs(): Long = System.currentTimeMillis()

        override fun localHourAt(epochMs: Long): Int =
            calendarAt(epochMs).get(Calendar.HOUR_OF_DAY)

        override fun localDayKey(epochMs: Long): Long {
            val calendar = calendarAt(epochMs)
            val year = calendar.get(Calendar.YEAR).toLong()
            val month = (calendar.get(Calendar.MONTH) + 1).toLong()
            val day = calendar.get(Calendar.DAY_OF_MONTH).toLong()
            return year * YEAR_MULTIPLIER + month * MONTH_MULTIPLIER + day
        }

        override fun startOfLocalDayEpochMs(epochMs: Long): Long =
            calendarAt(epochMs)
                .apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                .timeInMillis

        override fun millisUntilNextHour(epochMs: Long): Long {
            val nextHour =
                calendarAt(epochMs)
                    .apply {
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.HOUR_OF_DAY, 1)
                    }
                    .timeInMillis
            return (nextHour - epochMs).coerceAtLeast(MIN_NEXT_HOUR_DELAY_MS)
        }

        private fun calendarAt(epochMs: Long): Calendar =
            Calendar.getInstance().apply { timeInMillis = epochMs }
    }
