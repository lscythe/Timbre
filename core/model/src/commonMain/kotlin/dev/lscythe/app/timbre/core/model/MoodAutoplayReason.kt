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

package dev.lscythe.app.timbre.core.model

enum class MoodAutoplayReason(val originReason: String) {
    WIND_DOWN("Wind-down set"),
    CALM("Calm drift"),
    FOCUS("Deep focus"),
    LATE_NIGHT("Late night"),
    ENERGY("Energy lift"),
    WARM("Warm groove"),
    MOVE("Move set");

    companion object {
        fun fromOriginReason(reason: String): MoodAutoplayReason? {
            val trimmed = reason.trim()
            return entries.firstOrNull { it.originReason.equals(trimmed, ignoreCase = true) }
        }
    }
}
