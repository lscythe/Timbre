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

package dev.lscythe.app.timbre.feature.settings.common

import dev.lscythe.app.timbre.core.common.LocalTimeProvider

internal class FakeLocalTimeProvider(private val dayKey: Long = DEFAULT_DAY_KEY) :
    LocalTimeProvider {
    override fun nowEpochMs(): Long = 0L

    override fun localHourAt(epochMs: Long): Int = 0

    override fun localDayKey(epochMs: Long): Long = dayKey

    override fun startOfLocalDayEpochMs(epochMs: Long): Long = 0L

    override fun millisUntilNextHour(epochMs: Long): Long = 0L

    companion object {
        const val DEFAULT_DAY_KEY = 20_231_114L
    }
}
