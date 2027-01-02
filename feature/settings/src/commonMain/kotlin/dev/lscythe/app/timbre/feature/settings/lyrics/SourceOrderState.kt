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

package dev.lscythe.app.timbre.feature.settings.lyrics

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.lscythe.app.timbre.core.model.LyricsSource
import kotlinx.collections.immutable.ImmutableList

@Stable
internal class SourceOrderState(private val savedRows: ImmutableList<LyricsSourcePrefUi>) {
    private val steps = mutableMapOf<LyricsSource, Int>()

    var rows by mutableStateOf<List<LyricsSourcePrefUi>>(savedRows)
        private set

    var held by mutableStateOf<LyricsSource?>(null)
        private set

    var offset by mutableFloatStateOf(0f)
        private set

    fun setStep(source: LyricsSource, step: Int) {
        steps[source] = step
    }

    fun dragBy(source: LyricsSource, amount: Float) {
        held = source
        offset += amount
        settle(source)
    }

    private tailrec fun settle(source: LyricsSource) {
        if (swapWithNeighbour(source, direction = if (offset > 0f) 1 else -1)) settle(source)
    }

    fun drop(): Int? {
        val index = rows.indexOfFirst { row -> row.source == held }
        release()
        return index.takeIf { rows.getOrNull(it)?.source != savedRows.getOrNull(it)?.source }
    }

    fun cancel() {
        rows = savedRows
        release()
    }

    private fun release() {
        held = null
        offset = 0f
    }

    private fun swapWithNeighbour(source: LyricsSource, direction: Int): Boolean {
        val index = rows.indexOfFirst { row -> row.source == source }
        val neighbour = rows.getOrNull(index + direction) ?: return false
        val step = steps[neighbour.source] ?: return false
        if (offset * direction <= step / 2f) return false
        rows =
            rows.toMutableList().apply {
                this[index] = neighbour
                this[index + direction] = savedRows.first { row -> row.source == source }
            }
        offset -= direction * step
        return true
    }
}
