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

import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.preferences.LocalScanRecord

private const val DAY_KEY_YEAR_DIVISOR = 10_000L
private const val DAY_KEY_MONTH_DIVISOR = 100L
private const val DAY_KEY_FIELD_DIVISOR = 100L
private const val DATE_FIELD_WIDTH = 2
private const val YEAR_FIELD_WIDTH = 4

internal fun formatLocalScanDate(epochMs: Long, localTime: LocalTimeProvider): String {
    val dayKey = localTime.localDayKey(epochMs)
    val year = dayKey / DAY_KEY_YEAR_DIVISOR
    val month = dayKey / DAY_KEY_MONTH_DIVISOR % DAY_KEY_FIELD_DIVISOR
    val day = dayKey % DAY_KEY_FIELD_DIVISOR
    return "${year.toString().padStart(YEAR_FIELD_WIDTH, '0')}-" +
        "${month.toString().padStart(DATE_FIELD_WIDTH, '0')}-" +
        day.toString().padStart(DATE_FIELD_WIDTH, '0')
}

internal fun LocalScanRecord.toUi(localTime: LocalTimeProvider): LastLocalScanUi =
    LastLocalScanUi(
        trackCount = trackCount,
        date = formatLocalScanDate(completedAtEpochMs, localTime),
    )
